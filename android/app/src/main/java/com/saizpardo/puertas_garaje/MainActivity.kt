package com.saizpardo.puertas_garaje

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CompletableFuture

class MainActivity : ComponentActivity() {

    companion object {
        // --- COORDENADAS DE TU COCHERA ---
        const val GARAGE_LAT = 37.905675
        const val GARAGE_LON = -4.804879
        const val RADIO_PERMITIDO_METROS = 35f

        // --- FLESPI Y TOPICS (del ESP-01) ---
        const val MQTT_HOST = "mqtt.flespi.io"
        const val MQTT_PORT = 1883
        const val FLESPI_TOKEN = "zAlVCmj4ZTHaTxkuqpPqcJPl4Oc7Hy7J6UQlxahtwnyBOxZg5L0w31nXbpo1rBC2"
        const val TOPIC_ARRIBA = "puerta_garaje/arriba/comando"
        const val TOPIC_ABAJO = "puerta_garaje/abajo/comando"
    }

    private lateinit var mqttClient: Mqtt3AsyncClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mqttClient = MqttClient.builder()
            .useMqttVersion3()
            .identifier("Android_Garaje_${UUID.randomUUID().toString().take(8)}")
            .serverHost(MQTT_HOST)
            .serverPort(MQTT_PORT)
            .buildAsync()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GarajeScreen(
                        onEnviarComando = { topic -> publicarMqtt(topic) }
                    )
                }
            }
        }
    }

    private fun publicarMqtt(topic: String) {
        val futuroConexion = if (!mqttClient.state.isConnected) {
            mqttClient.connectWith()
                .simpleAuth()
                .username(FLESPI_TOKEN)
                .password(ByteArray(0))
                .applySimpleAuth()
                .send()
        } else {
            CompletableFuture.completedFuture(null)
        }

        futuroConexion.whenComplete { _, throwable ->
            if (throwable != null) {
                runOnUiThread {
                    Toast.makeText(this, "Error MQTT: ${throwable.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                mqttClient.publishWith()
                    .topic(topic)
                    .payload("1".toByteArray(StandardCharsets.UTF_8))
                    .qos(MqttQos.AT_MOST_ONCE)
                    .send()
                    .whenComplete { _, pubError ->
                        runOnUiThread {
                            if (pubError == null) {
                                Toast.makeText(this, "Pulso enviado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this, "Error al enviar: ${pubError.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::mqttClient.isInitialized && mqttClient.state.isConnected) {
            mqttClient.disconnect()
        }
    }
}

@Composable
fun GarajeScreen(onEnviarComando: (String) -> Unit) {
    val context = LocalContext.current

    var tienePermisoUbicacion by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    var distanciaMetros by remember { mutableStateOf<Float?>(null) }

    val letrasPermitidas = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val codigoSeguridad by remember {
        mutableStateOf((1..4).map { letrasPermitidas.random() }.joinToString(""))
    }
    var textoUsuario by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        tienePermisoUbicacion = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!tienePermisoUbicacion) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(tienePermisoUbicacion) {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    val dist = FloatArray(1)
                    Location.distanceBetween(
                        loc.latitude, loc.longitude,
                        MainActivity.GARAGE_LAT, MainActivity.GARAGE_LON,
                        dist
                    )
                    distanciaMetros = dist[0]
                }
            }
        }

        if (tienePermisoUbicacion) {
            @SuppressLint("MissingPermission")
            fun iniciarGps() {
                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                    .setMinUpdateIntervalMillis(1000L)
                    .build()
                fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            }
            iniciarGps()
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    val enLaPuerta = distanciaMetros != null && distanciaMetros!! <= MainActivity.RADIO_PERMITIDO_METROS
    val codigoCorrecto = textoUsuario.uppercase().trim() == codigoSeguridad
    val botonesHabilitados = enLaPuerta || codigoCorrecto

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (enLaPuerta) Color(0xFF1B4332) else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (enLaPuerta) Icons.Default.LocationOn else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (enLaPuerta) Color(0xFF74C69D) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = when {
                            !tienePermisoUbicacion -> "Sin permiso de ubicación"
                            distanciaMetros == null -> "Buscando señal GPS..."
                            enLaPuerta -> "Estás en la puerta (${distanciaMetros!!.toInt()} m)"
                            else -> "Fuera de rango (${distanciaMetros!!.toInt()} m)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (enLaPuerta) "Botones desbloqueados automáticamente"
                        else "Introduce el código para evitar pulsaciones en el bolsillo",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!enLaPuerta) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Escribe estas 4 letras para habilitar:",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = codigoSeguridad,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 8.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = textoUsuario,
                    onValueChange = { if (it.length <= 4) textoUsuario = it.uppercase() },
                    label = { Text("Código de seguridad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 24.sp,
                        letterSpacing = 6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.width(220.dp)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { onEnviarComando(MainActivity.TOPIC_ARRIBA) },
                enabled = botonesHabilitados,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(85.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("PULSAR ARRIBA", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { onEnviarComando(MainActivity.TOPIC_ABAJO) },
                enabled = botonesHabilitados,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(85.dp)
            ) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("PULSAR ABAJO", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}