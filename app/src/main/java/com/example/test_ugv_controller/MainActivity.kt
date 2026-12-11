package com.example.test_ugv_controller


import android.app.Activity
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

import androidx.media3.ui.PlayerView
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.test_ugv_controller.ui.theme.Test_UGV_controllerTheme
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.DefaultRenderersFactory
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

import android.util.Log
import android.content.Context
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.Media
import org.videolan.libvlc.util.VLCVideoLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject


var b_time by mutableStateOf(true)
var b_battery by mutableStateOf(true)
var b_gps by mutableStateOf(true)
var b_map by mutableStateOf(true)
var b_fps by mutableStateOf(true)

var b_distance by mutableStateOf(true)

var b_coords by mutableStateOf(true)
var b_speed by mutableStateOf(true)

var b_joy by mutableStateOf(true)



var b_model by mutableStateOf("yolov8n.pt")

private var server_ip = "192.168.1.106"
private var porta = 5005


var setting1: String = "rtsp://$server_ip:8554/stream"
var setting2: Boolean = true
private val WS_SERVER = "ws://$server_ip:8765"

var phoneLat = 0.0
var phoneLon = 0.0




// Variáveis globais para guardar o socket e não o recriar a cada envio
private var udpSocket: DatagramSocket? = null
private var udpAddress: InetAddress? = null
private var lastIp: String = ""
private var lastPorta: Int = -1





class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Test_UGV_controllerTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "main") {
        composable("main") { MainScreen(navController) }
        composable("screenA") { ScreenA(navController) } //Screen A é considerado o Controlo remoto/local para a teleoperação
        composable("screenB") { ScreenB(navController) } //Screen B é considerado o menu de opções
    }
}








@Composable
fun MainScreen(navController: NavHostController) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "UGV Controller Main", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = { navController.navigate("screenA") }) {
                    Text("Controlo Remoto")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("screenB") }) {
                    Text("Menu de opções")
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { (context as? Activity)?.finish() }) {
                    Text("Exit")
                }
            }
        }
    } else {
        Scaffold(modifier = Modifier.fillMaxSize()) {
                innerPadding ->
            Row(modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.padding(innerPadding).weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "UGV Controller Main",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {


                    Button(onClick = { navController.navigate("screenA") }) {
                        Text("Controlo Remoto")
                    }

                    Button(onClick = { navController.navigate("screenB") }) {
                        Text("Menu de opções")
                    }

                    Button(onClick = { (context as? Activity)?.finish() }) {
                        Text("Exit")
                    }

                }
            }


        }
    }
}

@Composable
fun JoystickControl(
    modifier: Modifier = Modifier,
    onJoystickMove: (x: Float, y: Float) -> Unit
) {
    val context = LocalContext.current

    val joystickView = remember {
        joystick(context, null).apply {
            // Deixar o joystick aberto a mudanças para o movimento
            setJoystickListener(object : joystick.JoystickListener {
                override fun onJoystickMove(x: Float, y: Float) {
                    onJoystickMove(x, y)

                }
            })
        }
    }

    AndroidView(
        factory = { ctx ->
            joystickView
        },
        modifier = modifier
            .size(200.dp) // adjust as needed
    )
}


@Composable
fun ScreenA(navController: NavHostController) {

    LaunchedEffect(Unit) {
        sendinfoUDP()
    }
    val context = LocalContext.current

    //Criar
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d("GPS", "Permissão de GPS obtida")
        } else {
            Log.e("GPS", "Permissão de GPS negada pelo utilizador")
        }
    }

    //Premissão para localização
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        sendinfoUDP()
    }

    //A primeira vez que o screenA for aberto faz a ligação
    LaunchedEffect(Unit) {
        while (true) {
            getLocation(context) { lat, lon ->
                phoneLat = lat
                phoneLon = lon
            }
            kotlinx.coroutines.delay(2000)
        }
    }


    var joyX by remember { mutableStateOf(0f) }
    var joyY by remember { mutableStateOf(0f) }

    val configuration = LocalConfiguration.current

    configuration.orientation = Configuration.ORIENTATION_LANDSCAPE



    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Row (
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalArrangement = Arrangement.Center
        ) { if (setting2 == true) {

            LiveVideoPlayerLive(
                videoUrl = setting1,
                modifier = Modifier
                    .fillMaxWidth()
            )
            }else{

            LiveVideoPlayerVid(
                linkVid = "",
                modifier = Modifier
                    .fillMaxWidth()
            )
        }


        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.End
        ){
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom

            ){
                JoystickControl(
                    modifier = Modifier.size(200.dp),
                    onJoystickMove = { x, y ->
                        joyX = x
                        joyY = y
                        sendCoords(x,y,phoneLat,phoneLon)


                        //lembrar de enviar os valores por para controlo do ugv via wifi/udp
                    }
                )
                Text("X: ${"%.2f".format(joyX)}  Y: ${"%.2f".format(joyY)}")
            }
        }

        Row (
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalArrangement = Arrangement.End)
        { Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.padding(bottom = 5.dp)
        ) {
            Text("Back")
        }}
    }
}
fun getLocation(context: Context, onLocationResult: (Double, Double) -> Unit) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    // Verificar permissão
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
        val location: Location? = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        if (location != null) {
            onLocationResult(location.latitude, location.longitude)
        }
    } else {
        Log.e("GPS", "Sem permissão para acessar o GPS")
    }
}

@RequiresApi(Build.VERSION_CODES.KITKAT)
fun sendCoords(x: Float, y: Float,phoneLat: Double, phoneLon: Double ){
    CoroutineScope(Dispatchers.IO).launch { //Coroutine
        try {
            // Se for a primeira vez ou se tiver sido mudado o  ip/porta, recria o socket
            if (udpSocket == null || lastIp != server_ip || lastPorta != porta) {
                udpSocket?.close() // Fecha o antigo se existir
                udpSocket = DatagramSocket()
                udpAddress = InetAddress.getByName(server_ip)
                lastIp = server_ip
                lastPorta = porta
            }
            val timest = System.currentTimeMillis()/1000.0

            val message = "$x,$y,$phoneLat,$phoneLon,$timest"
            val buffer = message.toByteArray(Charsets.UTF_8)

            // Cria o pacote com o endereço que já está guardado
            val packet = DatagramPacket(buffer, buffer.size, udpAddress, porta)
            udpSocket?.send(packet)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

fun sendinfoUDP() {
    val msg = "HUD:time:${if(b_time) 1 else 0},bat:${if(b_battery) 1 else 0},gps:${if(b_gps) 1 else 0},map:${if(b_map) 1 else 0},fps:${if(b_fps) 1 else 0},coords:${if (b_coords) 1 else 0},dist:${if(b_distance) 1 else 0},speed:${if (b_speed) 1 else 0},fps:${if (b_fps) 1 else 0},joy:${if (b_joy) 1 else 0},model:$b_model"
    CoroutineScope(Dispatchers.IO).launch {
        try {
            if (udpSocket == null || lastIp != server_ip || lastPorta != porta) {
                udpSocket?.close()
                udpSocket = DatagramSocket()
                udpAddress = InetAddress.getByName(server_ip)
                lastIp = server_ip
                lastPorta = porta
            }
            val buffer = msg.toByteArray(Charsets.UTF_8)
            val packet = DatagramPacket(buffer, buffer.size, udpAddress, porta)
            udpSocket?.send(packet)
        } catch (e: Exception) { e.printStackTrace() }
    }
}


    /*if connection send info*/

@OptIn(UnstableApi::class)
@Composable
fun LiveVideoPlayerLive(videoUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    //Forçar TCP e reduzir lag(buffer)
    val options = arrayListOf(
        "--network-caching=50",       // Reduz o buffer de rede ao mínimo (50ms)
        "--live-caching=50",          // Cache da stream
        "--clock-jitter=0",           // Desliga a compensação de variação de rede
        "--clock-synchro=0",          // Não tenta sincronizar o vídeo com o relógio do telemóvel
        "--drop-late-frames",
        //"--skip-frames" -- adicionar se continuar com lag
    )

    val libVLC = remember { LibVLC(context, options) }
    val mediaPlayer = remember { MediaPlayer(libVLC) }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer.stop()
            mediaPlayer.release()
            libVLC.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            VLCVideoLayout(ctx).apply {
                // Anexa as views ao player
                mediaPlayer.attachViews(this, null, false, false)
            }
        },
        update = { layout ->
            // Garante que o player só inicia depois da view estar montada no ecrã
            if (mediaPlayer.media == null) {
                val media = Media(libVLC, android.net.Uri.parse(videoUrl))
                media.setHWDecoderEnabled(true, false)
                mediaPlayer.media = media
                mediaPlayer.play()
            }
        },
        modifier = modifier.background(Color.Black)
    )
}


@OptIn(UnstableApi::class)
@Composable
fun LiveVideoPlayerVid(linkVid: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val linkVid = "android.resource://com.example.test_ugv_controller/raw/kickback"

    val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)

    // Iniciar o ExoPlayer
    val exoPlayer = remember {
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            val mediaItem = MediaItem.fromUri(linkVid)
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true

            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    super.onPlayerError(error)
                    android.util.Log.e("ExoPlayerVid", "ERRO: ${error.message}", error)
                }
            }
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    AndroidView(
        factory = { PlayerView(it).apply {
            player = exoPlayer
            useController = true
            controllerAutoShow = true
        } },
        modifier = modifier.background(Color.Black)
    )


    // Mostrar o video


}
fun ouvirAnuncioIP(onIpRecebido: (String) -> Unit) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            // Abrir o socket
            val socket = DatagramSocket(5007)
            val buffer = ByteArray(1024)
            val packet = DatagramPacket(buffer, buffer.size)

            Log.d("UDP_DISCOVERY", "À espera do ip do UGV na porta 5007...")

            while (true) {
                // Fica á espera até receber o pacote
                socket.receive(packet)
                val mensagem = String(packet.data, 0, packet.length)
                Log.d("UDP_DISCOVERY", "Mensagem recebida: $mensagem")
                // Verificar se é a nossa mensagem enviada
                if (mensagem.contains("IP")) {
                    val json = JSONObject(mensagem)
                    val ipDescoberto = json.getString("ip")

                    // Chama a função de callback para atualizar a variável
                    onIpRecebido(ipDescoberto)
                }
            }
        } catch (e: Exception) {
            Log.e("UDP_searcher", "Erro no socket de descoberta: ${e.message}")
        }
    }
}


@Composable
fun ScreenB(navController: NavHostController) {

    val context = LocalContext.current
    var textState by remember { mutableStateOf(setting1) }
    var textState2 by remember { mutableStateOf(server_ip) }
    var textState3: String by remember { mutableStateOf(porta.toString()) }

    LaunchedEffect(Unit) {
        ouvirAnuncioIP { ipDescoberto ->
            CoroutineScope(Dispatchers.Main).launch {
                // Atualizar as variáveis globais
                server_ip = ipDescoberto
                setting1 = "rtsp://$server_ip:8554/stream"
                // Atualizar os campos
                textState = setting1
                textState2 = ipDescoberto
                // Avisa o utilizador
                Toast.makeText(context, "IP UGV: $ipDescoberto", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(text = "HUD", style = MaterialTheme.typography.headlineMedium)

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween ) {

                Button(onClick = { //time----------------------------------------------------------------time
                    b_time = !b_time;
                    Toast.makeText(context, "Changed state to $b_time", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_time) Color.Blue else Color.Red
                )) {
                    Text("Time")
                }
                Button(onClick = {//batteru-------------------------------------------------------------battery
                    b_battery = !b_battery;
                    Toast.makeText(context, "Changed state to $b_battery", Toast.LENGTH_SHORT)
                        .show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_battery) Color.Blue else Color.Red
                )) {
                    Text("Battery")
                }
                Button(onClick = {//gps-----------------------------------------------------------------gps
                    b_gps = !b_gps;
                    Toast.makeText(context, "Changed state to $b_gps", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_gps) Color.Blue else Color.Red
                )) {
                    Text("GPS")
                }
                Button(onClick = {//map-----------------------------------------------------------------map
                    b_map = !b_map;
                    Toast.makeText(context, "Changed state to $b_map", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_map) Color.Blue else Color.Red
                )) {
                    Text("Map")
                }
                Button(onClick = {//fps-----------------------------------------------------------------fps
                    b_fps = !b_fps;
                    Toast.makeText(context, "Changed state to $b_fps", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_fps) Color.Blue else Color.Red
                )) {
                    Text("Fps")
                }
                Button(onClick = {//coords-----------------------------------------------------------------coords
                    b_coords = !b_coords;
                    Toast.makeText(context, "Changed state to $b_coords", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_coords) Color.Blue else Color.Red
                )) {
                    Text("Coords")
                }
                Button(onClick = {//speed-----------------------------------------------------------------speed
                    b_speed = !b_speed;
                    Toast.makeText(context, "Changed state to $b_speed", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_speed) Color.Blue else Color.Red
                )) {
                    Text("Speed")
                }
                Button(onClick = {//joystick-------------------------------------------------------------joystick
                    b_joy = !b_joy;
                    Toast.makeText(context, "Changed state to $b_joy", Toast.LENGTH_SHORT)
                        .show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_joy) Color.Blue else Color.Red
                )) {
                    Text("Joystick")
                }
                Button(onClick = {//joystick-------------------------------------------------------------joystick
                    b_distance = !b_distance;
                    Toast.makeText(context, "Changed state to $b_distance", Toast.LENGTH_SHORT)
                        .show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_distance) Color.Blue else Color.Red
                )) {
                    Text("Distance")
                }
            }


            Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)

            Spacer(modifier = Modifier.height(16.dp))

            TextField(
                value = textState,
                onValueChange = { textState = it },
                label = { Text("Video URL / Setting1") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(10.dp))


            /*DIFF*/
            TextField(
                value = textState2,
                onValueChange = { textState2 = it },
                label = { Text("Ip") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            /*DIFF*/
            TextField(
                value = textState3.toString(),
                onValueChange = { textState3 = it },
                label = { Text("Porta") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Button(onClick = {
                    setting1 = textState
                    server_ip = textState2
                    setting1 = "rtsp://$server_ip:8554/stream"
                    porta = textState3.toInt()
                    Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()

                }) {
                    Text("Save")

                }

                Button(onClick = {
                    setting2 = !setting2;
                    Toast.makeText(context, "Changed state to $setting2", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Test")
                }
            }

            Text(text = "Model", style = MaterialTheme.typography.headlineMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Button(onClick = {
                    b_model = "None";
                    Toast.makeText(context, "Changed state to $b_model", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_model == "None" ) Color.Blue else Color.Red
                )) {
                    Text("None")
                }
                Button(onClick = {
                    b_model = "yolov8n.engine";
                    Toast.makeText(context, "Changed state to $b_model", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_model == "yolov8n.engine") Color.Blue else Color.Red
                )) {
                    Text("yolov8n (.engine)")
                }
                Button(onClick = {
                    b_model = "yolov8n.pt";
                    Toast.makeText(context, "Changed state to $b_model", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_model == "yolov8n.pt") Color.Blue else Color.Red
                )) {
                    Text("yolov8n")
                }
                Button(onClick = {
                    b_model = "yolov8n-oiv7.pt";
                    Toast.makeText(context, "Changed state to $b_model", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_model == "yolov8n-oiv7.pt") Color.Blue else Color.Red
                )) {
                    Text("yolov8n-oiv7")
                }
            }


            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = {
                sendinfoUDP();
                navController.popBackStack()
                }) {
                    Text("Back")
                }
        }
    }

}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    Test_UGV_controllerTheme {
        MainScreen(rememberNavController())
    }
}