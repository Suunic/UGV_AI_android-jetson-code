package com.example.test_ugv_controller

import android.R.id.message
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
import androidx.media3.exoplayer.rtsp.RtspMediaSource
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
import java.nio.charset.Charset
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import android.util.Log
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ButtonDefaults


var setting1: String = "rtsp://10.178.131.10:8554/test"

//var link: String = "android.resource://src/main/res/raw/kickback"

var setting2: Boolean = true


var b_time by mutableStateOf(true)
var b_battery by mutableStateOf(true)
var b_gps by mutableStateOf(true)
var b_map by mutableStateOf(true)
var b_fps by mutableStateOf(true)

private var server_ip = "192.168.1.106"
private var porta = 5005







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
        composable("screenA") { ScreenA(navController) }
        composable("screenB") { ScreenB(navController) }
    }
}

private val WS_SERVER = "ws://10.178.131.10:8765"
private var webSocket: WebSocket? = null



private val TAG = "WebSocket"

fun connectWebSocket() {
    try {
        Log.d(TAG, "Tentando ligar a $WS_SERVER")
        val client = OkHttpClient()
        val request = Request.Builder().url(WS_SERVER).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "WebSocket conectado com sucesso!")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "Falha na ligação: ${t.message}", t)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d(TAG, "Mensagem recebida: $text")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket fechado: $code - $reason")
            }
        })
    } catch (e: Exception) {
        Log.e(TAG, "Erro ao criar WebSocket: ${e.message}", e)
    }
}

fun sendCoordsWS(x: Float, y: Float) {
    webSocket?.send("{\"x\":$x,\"y\":$y}")
}
@Composable
fun MainScreen(navController: NavHostController) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    var tempButton by remember {mutableStateOf(false)}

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
                    Text("Go to Screen A")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("screenB") }) {
                    Text("Go to Screen B")
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {  tempButton = true}) {
                    Text("Hotspot")
                }

                if(tempButton){
                    Button(onClick = {tempButton = false; startLocalHotspot(context) }, modifier = Modifier.padding(16.dp) ) {
                        Text("Hotspot")
                    }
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
                        Text("Go to Screen A")
                    }

                    Button(onClick = { navController.navigate("screenB") }) {
                        Text("Go to Screen B")
                    }

                    Button(onClick = {  }) {
                        Text("Hotspot")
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

fun startLocalHotspot(context: Context) {

    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    // O callback é necessário para saber quando o hotspot está pronto
    val callback = object : WifiManager.LocalOnlyHotspotCallback() {
        override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
            super.onStarted(reservation)
            Log.d("Hotspot", "Hotspot apenas local iniciado com sucesso!")
        }

        override fun onStopped() {
            super.onStopped()
            Log.d("Hotspot", "Hotspot apenas local parado.")
        }

        override fun onFailed(reason: Int) {
            super.onFailed(reason)
            Log.e("Hotspot", "Falha ao iniciar o hotspot. Razão: $reason")
        }
    }

    val handler = Handler(Looper.getMainLooper())

    try {
        wifiManager.startLocalOnlyHotspot(callback, handler)
    } catch (e: SecurityException) {
        Log.e("Hotspot", "Permissão em falta para iniciar o hotspot.", e)
    }
}

@Composable
fun ScreenA(navController: NavHostController) {

    //A primeira vez que o screenA for aberto faz a ligação com o websocket
    LaunchedEffect(Unit) {
        connectWebSocket()
    }
    //Quando sai da função apaga a a ligação com ela
    DisposableEffect(Unit) {
        onDispose {
            webSocket?.close(1000, "Screen closed")
            webSocket = null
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


                        sendCoords(x,y)
                        sendCoordsWS(x,y)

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


@RequiresApi(Build.VERSION_CODES.KITKAT)
fun sendCoords(x: Float, y: Float) {
    Thread {
        try {
            val message = "$x,$y"
            val buffer = message.toByteArray(Charsets.UTF_8)
            val address = InetAddress.getByName(server_ip)
            val packet = DatagramPacket(buffer, buffer.size, address, porta)
            DatagramSocket().use { socket ->
                socket.send(packet)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }.start()
}

fun sendHudWS() {
    val msg = """{"type":"hud","time":$b_time,"battery":$b_battery,"gps":$b_gps,"map":$b_map,"fps":$b_fps}"""
    webSocket?.send(msg)
}






    /*if connection send info*/

@OptIn(UnstableApi::class)
@Composable
fun LiveVideoPlayerLive(videoUrl: String, modifier: Modifier = Modifier) {

    val context = LocalContext.current


    val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)

    // Iniciar o ExoPlayer
    val exoPlayer = remember {
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            val mediaSource = RtspMediaSource.Factory()
                .createMediaSource(MediaItem.fromUri(videoUrl))
            setMediaSource(mediaSource)
            prepare()
            playWhenReady = true

            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    super.onPlayerError(error)
                    android.util.Log.e("ExoPlayer", "Video Error: ${error.message}", error)
                }
            })
        }
    }

    // Libertar o visualizador quando for mudado de ecra
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    // Mostrar o video
    AndroidView(
        factory = { PlayerView(it).apply {
                    player = exoPlayer;
                    useController = false /*apenas para não aparecer o pause do video*/;
                    controllerAutoShow = false
                    keepScreenOn = true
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


@Composable
fun ScreenB(navController: NavHostController) {

    val context = LocalContext.current
    var textState by remember { mutableStateOf(setting1) }
    var textState2 by remember { mutableStateOf(server_ip) }
    var textState3: String by remember { mutableStateOf(porta.toString()) }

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

                Button(onClick = {
                    b_time = !b_time;
                    Toast.makeText(context, "Changed state to $b_time", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_time) Color.Blue else Color.Red
                )) {
                    Text("Time")
                }
                Button(onClick = {
                    b_battery = !b_battery;
                    Toast.makeText(context, "Changed state to $b_battery", Toast.LENGTH_SHORT)
                        .show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_battery) Color.Blue else Color.Red
                )) {
                    Text("Battery")
                }
                Button(onClick = {
                    b_gps = !b_gps;
                    Toast.makeText(context, "Changed state to $b_gps", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_gps) Color.Blue else Color.Red
                )) {
                    Text("GPS")
                }
                Button(onClick = {
                    b_map = !b_map;
                    Toast.makeText(context, "Changed state to $b_map", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_map) Color.Blue else Color.Red
                )) {
                    Text("Map")
                }
                Button(onClick = {
                    b_fps = !b_fps;
                    Toast.makeText(context, "Changed state to $b_fps", Toast.LENGTH_SHORT).show()
                }, colors = ButtonDefaults.buttonColors(
                    containerColor = if (b_fps) Color.Blue else Color.Red
                )) {
                    Text("Fps")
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

            Spacer(modifier = Modifier.height(5.dp))


            /*DIFF*/
            TextField(
                value = textState2,
                onValueChange = { textState2 = it },
                label = { Text("Ip") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(5.dp))

            /*DIFF*/
            TextField(
                value = textState3.toString(),
                onValueChange = { textState3 = it },
                label = { Text("Porta") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(5.dp))

            Row() {
                Button(onClick = {
                    setting1 = textState
                    server_ip = textState2
                    porta = textState3.toInt()
                    Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()

                }) {
                    Text("Save")

                }

                Button(onClick = {
                    setting2 = !setting2;
                    Toast.makeText(context, "Changed state to $setting2", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Thing")
                }
            }
            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = {
                sendHudWS();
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