package com.example.test_ugv_controller

import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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





var setting1: String = "rtsp://127.0.0.1:8554/test"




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
                    Text("Go to Screen A")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("screenB") }) {
                    Text("Go to Screen B")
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

    var joyX by remember { mutableStateOf(0f) }
    var joyY by remember { mutableStateOf(0f) }

    val configuration = LocalConfiguration.current

    configuration.orientation = Configuration.ORIENTATION_LANDSCAPE



    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Row (
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalArrangement = Arrangement.Center
        ) {
            LiveVideoPlayer(
                videoUrl = setting1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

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


fun sendCoords(x: Float,y: Float){

    /*if connection send info*/
}
@OptIn(UnstableApi::class)
@Composable
fun LiveVideoPlayer(videoUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Iniciar o ExoPlayer
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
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
        factory = { PlayerView(it).apply { player = exoPlayer; useController = false /*apenas para não aparecer o pause do video*/; controllerAutoShow = false } },
        modifier = modifier.background(Color.Black)
    )

}

@Composable
fun ScreenB(navController: NavHostController) {

    val context = LocalContext.current
    var textState by remember { mutableStateOf(setting1) }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)

            Spacer(modifier = Modifier.height(16.dp))

            TextField(
                value = textState,
                onValueChange = { textState = it },
                label = { Text("Video URL / Setting1") },
                modifier = Modifier.fillMaxWidth(0.8f)
            )

            Spacer(modifier = Modifier.height(5.dp))

            //só pra debug
            Text(text = "Url: $textState", style = MaterialTheme.typography.headlineMedium)

            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = {
                setting1 = textState
                Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()

            }) {
                Text("Save")

            }



            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = { navController.popBackStack() }) {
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