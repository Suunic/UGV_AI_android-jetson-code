#-*- coding: UTF-8 -*-


import math
import socket
import json
import cv2
import numpy as np
import time
import threading
import random
import gi
import datetime
import numpy as np
import websockets
import asyncio
from staticmap import StaticMap
from pymavlink import mavutil
from ultralytics import YOLO
gi.require_version('Gst', '1.0')
gi.require_version('GstRtspServer', '1.0')
gi.require_version('GstRtsp', '1.0')
from gi.repository import Gst, GstRtspServer, GObject , GstRtsp
import sys
sys.setswitchinterval(0.001)

coco_classes = {
    0: 'person', 1: 'bicycle', 2: 'car', 3: 'motorcycle', 4: 'airplane', 5: 'bus', 
    6: 'train', 7: 'truck', 8: 'boat', 9: 'traffic light', 10: 'fire hydrant', 
    11: 'stop sign', 12: 'parking meter', 13: 'bench', 14: 'bird', 15: 'cat', 
    16: 'dog', 17: 'horse', 18: 'sheep', 19: 'cow', 20: 'elephant', 21: 'bear', 
    22: 'zebra', 23: 'giraffe', 24: 'backpack', 25: 'umbrella', 26: 'handbag', 
    27: 'tie', 28: 'suitcase', 29: 'frisbee', 30: 'skis', 31: 'snowboard', 
    32: 'sports ball', 33: 'kite', 34: 'baseball bat', 35: 'baseball glove', 
    36: 'skateboard', 37: 'surfboard', 38: 'tennis racket', 39: 'bottle', 
    40: 'wine glass', 41: 'cup', 42: 'fork', 43: 'knife', 44: 'spoon', 45: 'bowl', 
    46: 'banana', 47: 'apple', 48: 'sandwich', 49: 'orange', 50: 'broccoli', 
    51: 'carrot', 52: 'hot dog', 53: 'pizza', 54: 'donut', 55: 'cake', 
    56: 'chair', 57: 'couch', 58: 'potted plant', 59: 'bed', 60: 'dining table', 
    61: 'toilet', 62: 'tv', 63: 'laptop', 64: 'mouse', 65: 'remote', 
    66: 'keyboard', 67: 'cell phone', 68: 'microwave', 69: 'oven', 70: 'toaster', 
    71: 'sink', 72: 'refrigerator', 73: 'book', 74: 'clock', 75: 'vase', 
    76: 'scissors', 77: 'teddy bear', 78: 'hair drier', 79: 'toothbrush'
}



#Stream configs
RTSP_PORT = 8554
UDP_PORT_R = 5005 # Receber as intruções do joystick
UDP_PORT_S = 5000 # Enviar o vídeo para o servidor
RTSP_PATH = "/stream"

#Mavlink configs
USE_MAVLINK = True                # True para ligar ao Pixhawk; False para testar sem ele
MAVLINK_PORT = "/dev/ttyACM0"     # Jetson TELEM2 → /dev/ttyTHS1 # Jetson USB   → /dev/ttyUSB0
                                   
MAVLINK_BAUD = 115200

#Mini-mapa configs
cached_map = None
last_map_update = 0.0

center_map_lat = None
center_map_lon = None

model_used = "yolov8n.engine" 
teste = True
reload_model = False

dist_metros = 0 #distância entre o UGV e o telemóvel em metros 


#Simulação de telemetria (para teste) ou telemetria real via UDP
class Telemetry:
    def __init__(self):
        self.battery = 0         # %
        self.speed = 0.0             # m/s
        self.heading = 0.0           # graus (0-360)
        self.joystick_x = 0.0        # -1 a 1
        self.joystick_y = 0.0        # -1 a 1
        self.gps_lat = 41.1579
        self.gps_lon = -8.6291
        self.detected_objects = 0
        self.fps = 0.0
        self.posY = 400
        self.ping = 0
        self.show_time = True
        self.show_battery = True
        self.show_gps = True
        self.show_map = True
        self.show_ping = True
        self.show_fps = True
        self.show_dist = False
        self.show_joystick = True
        self.show_objects = True
        self.last_update = time.time()

# Instância global (para ser atualizada por outras threads)
telemetry = Telemetry()

#Hud
def draw_hud(frame, telemetry, fps):

    h, w = frame.shape[:2]

    # FPS
    if telemetry.show_map:
        if telemetry.show_fps:
            cv2.putText(frame, f"FPS: {fps:.1f}", (10, 220),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 255), 2)

        # Velocidade
        cv2.putText(frame, f"Speed: {telemetry.speed:.2f} m/s", (120, 220),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 255), 2)
    else:
        if telemetry.show_fps:
            cv2.putText(frame, f"FPS: {fps:.1f}", (10, 20),#diff posição
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 255), 2)
        
                # Velocidade
            cv2.putText(frame, f"Speed: {telemetry.speed:.2f} m/s", (110, 20),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 255), 2)

    # Time
    if telemetry.show_time:
        cv2.putText(frame, f"{datetime.datetime.now().strftime('%Y-%m-%d %H:%M:%S')}", (int(w*0.6), 20),
                cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 255, 0), 2)

     #ping
        if telemetry.show_ping:
            cv2.putText(frame, f"Ping: {telemetry.ping} ms", (int(w*0.72), 40),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 255, 0), 2)
    # Bateria
    if telemetry.show_battery:
       # Barra de Bateria (cor dinâmica) 

       bar_x, bar_y = (w-40),10

       bar_w, bar_h = 15, 30
       cv2.rectangle(frame, (bar_x, bar_y), (bar_x + bar_w, bar_y + bar_h), (50, 50, 50), -1)
       cv2.putText(frame, f"BAT: {telemetry.battery:.1f}%", (bar_x + int(bar_w/2) - 40, bar_y + bar_h + 15),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 255, 0), 1)


       # Nível da bateria (cor verde -> amarelo -> vermelho)
       bat_percent = telemetry.battery / 100.0
       if bat_percent > 0.5:
           color_b = (0, 255, 0)  # verde
       elif bat_percent > 0.2 :
           color_b = (0, 255, 255)   # amarelo
       else:
           color_b = (0, 0, 255)   # vermelho

       cv2.rectangle(frame, (bar_x + 2 , bar_y  +  int((bar_h - bar_y) * (1 - bat_percent)) + 2),
                     (bar_x + bar_w - 2  , bar_y + bar_h - 2),
                     color_b, -1)

    
    # Joystick e GPS (canto inferior esquerdo)
    if telemetry.show_joystick:
       overlay2 = frame.copy()
       cv2.rectangle(overlay2, (10, h - 110), (260, h - 10), (0, 0, 0), -1)
       cv2.addWeighted(overlay2, 0.6, frame, 0.4, 0, frame)

       cv2.putText(frame, f"JOY X: {telemetry.joystick_x:.2f}", (20, h - 75),
                cv2.FONT_HERSHEY_SIMPLEX, 0.6, (200, 200, 200), 1)
       cv2.putText(frame, f"JOY Y: {telemetry.joystick_y:.2f}", (20, h - 50),
                cv2.FONT_HERSHEY_SIMPLEX, 0.6, (200, 200, 200), 1)

    # GPS
    if telemetry.show_gps:
        cv2.putText(frame, f"GPS: {telemetry.gps_lat:.4f}, {telemetry.gps_lon:.4f}", (20, h - 25),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (200, 200, 200), 1)


    # número de objetos detectados (canto inferior direito)
    if telemetry.show_objects:
       cv2.putText(frame, f"Objects: {telemetry.detected_objects}", (w - 190, h - 25),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 255, 0), 2)

    #Número de objetos detectados (canto inferior direito)
       overlay3 = frame.copy()
       cv2.rectangle(overlay3, (w - 210, h - 60), (w - 10, h - 10), (0, 0, 0), -1)
       cv2.addWeighted(overlay3, 0.6, frame, 0.4, 0, frame)


    #Linha vertical da distância entre o UGV e o telemóvel 
    
    if telemetry.show_dist:

        posMax, posMin = int(0.2 * h), int(0.8 * h) #min e max na vertical da linha
        posDistX = w - 30 #Posição horizontal da linha
        if telemetry.posY < int(0.4 * h):
            color_d = (255, 0, 0)  # azul
        elif telemetry.posY > 200 and telemetry.posY < (0.5 * h):
            color_d = (0, 255, 255) # amarelo
        else:
            color_d = (0, 0, 255)   # vermelho

        cv2.line(frame, (posDistX, posMax ), ( posDistX,posMin ), (255, 0, 0), 5) #line
        marker_y = int(posMin - ((telemetry.posY - 100)/500) * (posMin - posMax))
        marker_y = max(posMax,min(posMin,marker_y))
        cv2.line(frame, (posDistX - 10, marker_y), (posDistX + 10, marker_y), color_d, 10)#marker
        cv2.putText(frame, f"Distance: {dist_metros} m", (posDistX - 20, telemetry.posY - 15),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0,255,0), 1)

    return frame

def gerar_mini_mapa(lat, lon, tamanho=(200, 200)):

    # Cria um mapa estático centrado na posição do veículo
    mapa = StaticMap(tamanho[0], tamanho[1]) 
    # Renderiza a imagem do mapa
    imagem_mapa = mapa.render(zoom = 19, center=(lon, lat))  # StaticMap usa (lon, lat)

    imagem_np = np.array(imagem_mapa)
    return imagem_np



def get_cached_map(lat, lon):
    
    # Devolve o mini-mapa em cache
    # Só carrega um novo se sair das bordas do mini-mapa
    
    global cached_map, center_map_lat, center_map_lon

    if cached_map is None or abs(lat - center_map_lat) > 0.0002 or abs(lon - center_map_lon) > 0.0002 : #se sair fora das bordas do mini-mapa 
            try:
                cached_map = gerar_mini_mapa(lat, lon)
                center_map_lat = lat
                center_map_lon = lon

            except Exception as e:
                print(f"Erro ao gerar mapa: {e}")
                # Se falhar, mantém o mapa antigo
        
    return cached_map





# random telemetry simulation for testing
def simulate_telemetry():
    """Atualiza os dados de telemetria aleatoriamente (para testes)."""
    global telemetry
    while True:
        # Simula variações realistas
        telemetry.battery = random.randrange(0,100,5)
        telemetry.speed = max(0, telemetry.speed + random.uniform(-0.1, 0.2))
        telemetry.heading = (telemetry.heading + random.uniform(-1, 1)) % 360
        telemetry.joystick_x = max(-1, min(1, telemetry.joystick_x + random.uniform(-0.05, 0.05)))
        telemetry.joystick_y = max(-1, min(1, telemetry.joystick_y + random.uniform(-0.05, 0.05)))
        telemetry.gps_lat += random.uniform(-0.0001, 0.0001)
        telemetry.gps_lon += random.uniform(-0.0001, 0.0001)
        telemetry.posY = int(max(100, min(600, telemetry.posY + random.uniform(-10, 10)))) #valor da distância entre o UGV e o telemóvel em pixeis


        time.sleep(0.5)  # atualiza a cada 500ms

def udp_telemetry_server(): #receber
    global telemetry, reload_model, model_used
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.bind(("0.0.0.0", 5005))  # porta 5005
    
    while True:
        data, _ = sock.recvfrom(1024)
        msg = data.decode()
        
        try:
            # se a mensagem começar por HUD:
            if msg.startswith("HUD:"):
                parts = msg.replace("HUD:", "").split(',')
                for p in parts:
                    k, v = p.split(':')
                    val = (v == '1') # Transforma a string '1' ou '0' em True ou False
                    if k == 'time': telemetry.show_time = val
                    if k == 'bat': telemetry.show_battery = val
                    if k == 'gps': telemetry.show_gps = val
                    if k == 'map': telemetry.show_map = val
                    if k == 'fps': telemetry.show_fps = val
                    if k == 'dist': telemetry.show_dist = val
                    if k == 'coords': telemetry.show_objects = val
                    if k == 'speed': telemetry.show_speed = val
                    if k == 'joy' : telemetry.show_joystick = val
                    if k == 'model': 
                        model_used = v
                        reload_model = True  # Recarregar o modelo na thread principal

                    
            
            # se tem vírgulas:
            elif "," in msg:
                parts = msg.split(',')
                if len(parts) >= 2:
                    telemetry.joystick_x = float(parts[0])
                    telemetry.joystick_y = float(parts[1])
                    if len(parts) == 5:
                        global phone_lat, phone_lon, dist_metros
                        phone_lat = float(parts[2])
                        phone_lon = float(parts[3])
                        timestamp_telemovel = float(parts[4])
                        phone_ugv_dist = calcular_distancia(telemetry.gps_lat, telemetry.gps_lon, phone_lat, phone_lon) #metros
                        dist_metros = int(phone_ugv_dist)
                        telemetry.posY = int(max(100, min(600, phone_ugv_dist ))) #Limita a posição vertical da linha de distância entre o UGV e o telemóvel (em pixels)
                        telemetry.ping = abs(int((time.time() - timestamp_telemovel) * 1000))# Calcula a diferença entre a hora atual e a hora do telemóvel


        except Exception as e:
            print(f"Erro UDP: {e}")

def calcular_distancia(lat1, lon1, lat2, lon2):
    # fórmula de Haversine
    R = 6371000  # raio da Terra em metros
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)

    a = math.sin(delta_phi / 2.0)**2 + math.cos(phi1) * math.cos(phi2) * math.sin(delta_lambda / 2.0)**2
    c = 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))
    
    return R * c



# Thread que envia comandos e recebe telemetria do Pixhawk.
def mavlink_thread():
    
    global telemetry
    
    if not USE_MAVLINK:
        return
    
    try:
        master = mavutil.mavlink_connection(MAVLINK_PORT, baud=MAVLINK_BAUD)
        print(f"MAVLink: à espera de heartbeat. Porta:{MAVLINK_PORT}...")
        master.wait_heartbeat(timeout=10)
        print(f"MAVLink ligado! Sistema {master.target_system}")
        
        # Pedir streams de telemetria
        master.mav.request_data_stream_send(
            master.target_system, master.target_component,
            mavutil.mavlink.MAV_DATA_STREAM_ALL, 10, 1
        )
        
        while True:
            tempo_sem_update = (time.time() - master.last_update)*1000
            if telemetry.ping < 1000 and tempo_sem_update < 1000: #Se o ping for menor que 1000ms, envia comandos do joystick para o Pixhawk
                # Enviar comandos do joystick para o Pixhawk
                steer_pwm = int(1500 - (telemetry.joystick_x * 500))    # Canal 5 (Side) - 6 do Pixhawk
                throttle_pwm = int(1500 + (telemetry.joystick_y * 400)) # Canal 4 (Throttle) - 5 do Pixhawk

                print(f"Sterr:{steer_pwm}| Throttle {throttle_pwm}")
            else :
                steer_pwm = 1500
                throttle_pwm = 1500
                print(f"Ping alto ({telemetry.ping}ms) ou conexão perdida. Comandos não enviados para o Pixhawk.")
            
            
 
            master.mav.rc_channels_override_send(master.target_system,master.target_component, 65535,65535,65535,65535,steer_pwm,throttle_pwm,65535,65535)#0-7

            
            # Receber telemetria do Pixhawk
            msg = master.recv_match(
                type=['GLOBAL_POSITION_INT', 'SYS_STATUS', 'VFR_HUD','BATTERY_STATUS'],
                blocking=False
            )
            if msg:
                if msg.get_type() == 'GLOBAL_POSITION_INT':
                    telemetry.gps_lat = msg.lat / 1e7
                    telemetry.gps_lon = msg.lon / 1e7
                elif msg.get_type() == 'BATTERY_STATUS':
                    # Bateria (0-100%)
                    if msg.battery_remaining != -1 and msg.battery_remaining <=100:
                        telemetry.battery = float(msg.battery_remaining)
                    else:
                        telemetry.battery = 0
                elif msg.get_type() == 'VFR_HUD':
                    telemetry.speed = msg.groundspeed
                    telemetry.heading = msg.heading
            
            time.sleep(0.05)  # 20 Hz
    
    except Exception as e:
        print(f"Erro MAVLink: {e}")
# ___________________________________________________________

def start_rtsp_stream():
    # Iniciar o GStreamer
    Gst.init(None)

    # Cria o servidor RTSP
    server = GstRtspServer.RTSPServer.new()
    server.props.service = str(RTSP_PORT)
    server.attach(None)

    # Cria a fábrica de mídia
    factory = GstRtspServer.RTSPMediaFactory.new()
    launch_string = f'(udpsrc port={UDP_PORT_S} buffer-size=524288 caps="application/x-rtp, media=video, clock-rate=90000, encoding-name=(string)H264, payload=96" !rtpjitterbuffer latency=0 ! rtph264depay ! rtph264pay name=pay0 pt=96 )'
    factory.set_launch(launch_string)
    factory.set_protocols(GstRtsp.RTSPLowerTrans.TCP) #-----TCP
    factory.set_shared(True)

    # Adiciona a fábrica ao servidor
    server.get_mount_points().add_factory(RTSP_PATH, factory)

    print(f"RTSP stream disponível em rtsp://localhost:{RTSP_PORT}{RTSP_PATH}")
    
    # Inicia o loop principal do GStreamer
    loop = GObject.MainLoop()
    loop.run()


def ip_announce():
    while True:
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("8.8.8.8", 80)) 
            ip_local = s.getsockname()[0]
            s.close()

            sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
            ip = json.dumps({"tipo": "IP", "ip": ip_local}).encode('utf-8')
            
            sock.sendto(ip, ('255.255.255.255', 5007))
            sock.close()
        except Exception as e:
            print(f"Erro ao anunciar o IP: {e}")
        
        time.sleep(20)


# Main loop

def main():

    global reload_model, model_used

    # Thread para enviar o IP do jetson
    threading.Thread(target=ip_announce, daemon=True).start()

    use_real_telemetry = True #false - simulado; true - servidor UDP real

    model = YOLO(model_used) 

    #  Abrir o video da camera (se for 0, abre a camera que está ligada, caso contrário é um video local)
    cap = cv2.VideoCapture("nvarguscamerasrc ! video/x-raw(memory:NVMM), width=640, height=480, format=NV12, framerate=30/1 !" \
    " nvvidconv !" \
    " video/x-raw, format=BGRx ! " \
    "videoconvert ! " \
    "appsink max-buffers=1 drop=true", cv2.CAP_GSTREAMER) #Ligação á camera do jetson (comm limitação de 1 frame no buffer para não acumular frames antigos e atrasar a stream) **

    if not cap.isOpened():
        print("Erro: Não foi possível abrir a câmara/vídeo.")
        return


# Thread RTSP para a stream do vídeo (GStreamer)
    threading.Thread(target=start_rtsp_stream, daemon=True).start()

# Configuração do VideoWriter para enviar os frames para o servidor

    gst_out_pipeline = (
       f'appsrc is-live=true ! ' #Evitar acumular frames antigos e atrasar a stream **
       f'video/x-raw,format=BGR,width=640,height=480,framerate=30/1 ! '
       f'queue max-size-buffers=1 leaky=downstream ! '    # Adiciona uma fila para gerir o fluxo e descarta frames antigos
       f'videoconvert ! x264enc tune=zerolatency speed-preset=ultrafast bitrate=2000 ! '  
       f'rtph264pay pt=96 config-interval=1 ! '  # Empacota em RTP
       f'udpsink host=127.0.0.1 port={UDP_PORT_S} async=false'
    )
    out = cv2.VideoWriter(gst_out_pipeline, cv2.CAP_GSTREAMER, 0, 30, (640, 480), True) #640x480
    if not out.isOpened():
        print("ERRO: Não foi possível abrir o VideoWriter GStreamer.")
        return



    
# Thread para dividir a telemetria (simulada ou real) do loop principal
    if not use_real_telemetry:
        telemetry_thread = threading.Thread(target=simulate_telemetry, daemon=True)
    else: 
        telemetry_thread = threading.Thread(target=udp_telemetry_server, daemon=True)

    threading.Thread(target=mavlink_thread, daemon=True).start() #mavlink thread para receber telemetria real do veículo (se existir)

    telemetry_thread.start()


    # Loop para o video e HUD
    frame_count = 0
    fps_start = time.time()



    while True:
        ret, frame = cap.read()
        if not ret:
            break

        frame_count += 1

        # Calcula FPS real
        if frame_count % 30 == 0:
            telemetry.fps = 30 / (time.time() - fps_start)
            fps_start = time.time()

        if reload_model:
            if model_used != "None" and model_used != "none":
                print(f"A recarregar modelo: {model_used}")
                model = YOLO(model_used)
                reload_model = False
            else:
                print(f"Modelo desativado")
                model = None
            reload_model = False
            

        if model is not None and teste:
            # Deteção de objetos com YOLO:
            results = model(frame, stream=True, imgsz=320, verbose=False)
            telemetry.show_objects = True
            telemetry.detected_objects = 0
            for r in results:
                telemetry.detected_objects += len(r.boxes)
                conf = 0.5
                for box in r.boxes:
                    
                    x1, y1, x2, y2 = map(int, box.xyxy[0])
                    cv2.rectangle(frame, (x1, y1), (x2, y2), (200, 166, 20), 2)
                    conf = float(box.conf[0]) 
                    cls = int(box.cls[0])              
                    # Class ID
                    if model != "yolov8n.engine":
                        label = f"{model.names[cls]} {conf:.2f}"    # Class label     antigo

                    else:
                    # Usa o dicionário se o modelo não tiver os nomes guardados devido ao .engine
                        class_name = model.names[cls] if hasattr(model, 'names') and cls in model.names else coco_classes.get(cls, f"Class {cls}")
                        label = f"{class_name} {conf:.2f}"
                    cv2.putText(frame, label, (x1, y1 - 10), cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 0, 255), 3)
        else:
            telemetry.detected_objects = 0


        # Desenhar o HUD PRIMEIRO (para o mini-mapa ficar por cima)
        frame_with_hud = draw_hud(frame, telemetry, telemetry.fps)
        
        # Depois, sobrepõe o mini-mapa num canto do frame principal
        if telemetry.show_map:

            img_mapa = get_cached_map(telemetry.gps_lat, telemetry.gps_lon)

            #   print("x: ", telemetry.gps_lat, "y: ", telemetry.gps_lon)



            if img_mapa is not None:
   

            
                mapa_com_ponto = img_mapa.copy()

                lat_diff = telemetry.gps_lat - center_map_lat
                lon_diff = telemetry.gps_lon - center_map_lon

                

                pixel_x = int(100 + (lon_diff * 111320 * math.cos(math.radians(center_map_lat))) / 0.224)
                pixel_y = int(100 - (lat_diff * 111320) / 0.224)

                # Bola azul do mini-mapa
                cv2.circle(mapa_com_ponto, (pixel_x, pixel_y), 6, (255, 0, 0), -1) # (BGR)  

                #seta
                cv2.line(mapa_com_ponto, (pixel_x, pixel_y), (pixel_x, pixel_y - 20), (0, 255, 0), 2)

                y_offset, x_offset = 0, 0  # posição do frame (canto superior esquerdo do mini-mapa)
                h_mapa, w_mapa = mapa_com_ponto.shape[:2]

                roi = frame_with_hud[y_offset:y_offset + h_mapa, x_offset:x_offset + w_mapa]

                # filtro de transparência para o mini-mapa
                blended = cv2.addWeighted(roi, 0.2, mapa_com_ponto, 0.8, 0)
                frame_with_hud[y_offset:y_offset + h_mapa, x_offset:x_offset + w_mapa] = blended
      

        frame_with_hud = cv2.resize(frame_with_hud, (640, 480))
        out.write(frame_with_hud)


        # Mostra o frame final
        #cv2.imshow("UGV - Telemetry HUD", frame_with_hud)

        # Sai com a tecla 'q'
        #if cv2.waitKey(1) & 0xFF == ord('q'):
        #  break

    cap.release()
    out.release()
    cv2.destroyAllWindows()

if __name__ == "__main__":
    main()
