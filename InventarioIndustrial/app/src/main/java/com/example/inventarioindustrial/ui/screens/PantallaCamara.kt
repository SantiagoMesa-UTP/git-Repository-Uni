package com.example.inventarioindustrial.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.inventarioindustrial.sensor.LUX_LUZ_SUFICIENTE
import com.example.inventarioindustrial.sensor.LUX_POCA_LUZ
import com.example.inventarioindustrial.sensor.recordarSensorLuz
import com.example.inventarioindustrial.ui.theme.FormaBoton
import java.io.File

// Cámara a pantalla completa. Pide el permiso y devuelve la ruta de la foto guardada
@Composable
fun PantallaCamara(
    alTomarFoto: (String) -> Unit,
    alCerrar: () -> Unit
) {
    val contexto = LocalContext.current

    fun hayPermiso() = ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

    var permitido by remember { mutableStateOf(hayPermiso()) }
    var denegado by rememberSaveable { mutableStateOf(false) }

    val solicitarPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permitido = concedido
        denegado = !concedido
    }

    // Al volver de los ajustes se revisa de nuevo
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permitido = hayPermiso()
    }

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (permitido) {
                VistaCamara(alTomarFoto = alTomarFoto, alCerrar = alCerrar)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Permiso de cámara", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (denegado) {
                            "El permiso fue denegado. Sin él no se puede fotografiar el material. " +
                                "Puedes intentarlo de nuevo o activarlo en los ajustes del teléfono."
                        } else {
                            "La app usa la cámara para fotografiar los materiales del almacén."
                        }
                    )
                    Button(
                        onClick = { solicitarPermiso.launch(Manifest.permission.CAMERA) },
                        shape = FormaBoton
                    ) {
                        Text("Permitir cámara")
                    }
                    if (denegado) {
                        OutlinedButton(
                            onClick = {
                                contexto.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", contexto.packageName, null)
                                    )
                                )
                            },
                            shape = FormaBoton
                        ) {
                            Text("Abrir ajustes")
                        }
                    }
                    OutlinedButton(onClick = alCerrar, shape = FormaBoton) {
                        Text("Volver")
                    }
                }
            }
        }
    }
}

// Vista previa, sensor de luz, linterna y captura
@Composable
private fun VistaCamara(
    alTomarFoto: (String) -> Unit,
    alCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    val cicloDeVida = LocalLifecycleOwner.current
    val ejecutor = remember { ContextCompat.getMainExecutor(contexto) }
    val controlador = remember { LifecycleCameraController(contexto) }
    val vistaPrevia = remember {
        PreviewView(contexto).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val alTomarFotoActual by rememberUpdatedState(alTomarFoto)

    var lista by remember { mutableStateOf(false) }
    var transmitiendo by remember { mutableStateOf(false) }
    var capturando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // La cámara se enciende al entrar y se libera al salir
    DisposableEffect(cicloDeVida) {
        var activa = true
        val observador = Observer<PreviewView.StreamState> {
            transmitiendo = it == PreviewView.StreamState.STREAMING
        }

        vistaPrevia.controller = controlador
        vistaPrevia.previewStreamState.observe(cicloDeVida, observador)
        controlador.bindToLifecycle(cicloDeVida)

        controlador.initializationFuture.addListener({
            if (activa) {
                try {
                    controlador.initializationFuture.get()
                    if (controlador.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        lista = true
                    } else if (controlador.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        controlador.cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        lista = true
                    } else {
                        error = "Este equipo no tiene una cámara disponible."
                    }
                } catch (fallo: Exception) {
                    error = "No se pudo iniciar la cámara."
                }
            }
        }, ejecutor)

        onDispose {
            activa = false
            vistaPrevia.previewStreamState.removeObserver(observador)
            controlador.enableTorch(false)
            controlador.unbind()
        }
    }

    // SENSOR DE LUZ: si hay poca luz se avisa y se enciende la linterna
    val luz = recordarSensorLuz()
    var pocaLuz by remember { mutableStateOf(false) }

    LaunchedEffect(luz.lux) {
        val lux = luz.lux ?: return@LaunchedEffect
        if (lux < LUX_POCA_LUZ) {
            pocaLuz = true
        } else if (lux > LUX_LUZ_SUFICIENTE) {
            pocaLuz = false
        }
    }

    // null = automática (según el sensor); true o false = elegida por el usuario
    var linternaManual by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val linterna = linternaManual ?: pocaLuz
    val tieneLinterna = transmitiendo && controlador.cameraInfo?.hasFlashUnit() == true

    // Al salir de la app la linterna se apaga y al volver recupera su estado
    var enPrimerPlano by remember { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { enPrimerPlano = false }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { enPrimerPlano = true }

    LaunchedEffect(linterna, tieneLinterna, enPrimerPlano) {
        if (tieneLinterna) {
            controlador.enableTorch(linterna && enPrimerPlano)
        }
    }

    fun capturar() {
        capturando = true
        error = null

        val carpeta = File(contexto.filesDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, "foto_${System.currentTimeMillis()}.jpg")

        try {
            controlador.takePicture(
                ImageCapture.OutputFileOptions.Builder(archivo).build(),
                ejecutor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        alTomarFotoActual(archivo.absolutePath)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        archivo.delete()
                        capturando = false
                        error = "No se pudo guardar la foto. Inténtalo de nuevo."
                    }
                }
            )
        } catch (fallo: IllegalStateException) {
            capturando = false
            error = "La cámara aún no está lista. Inténtalo de nuevo."
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { vistaPrevia }, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (pocaLuz) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(
                        text = "Poca luz: la foto puede salir oscura" +
                            if (linterna && tieneLinterna) ". Linterna encendida." else ".",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            error?.let {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(it, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val lux = luz.lux
                Text(
                    text = when {
                        !luz.disponible -> "Sensor de luz no disponible: usa la linterna manualmente."
                        lux == null -> "Midiendo la luz..."
                        else -> "Luz ambiente: ${lux.toInt()} lux"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                if (tieneLinterna) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Switch(checked = linterna, onCheckedChange = { linternaManual = it })
                        Text(if (linternaManual == null) "Linterna (automática)" else "Linterna (manual)")
                    }
                } else if (transmitiendo) {
                    Text("Este equipo no tiene linterna.", style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = alCerrar,
                        shape = FormaBoton,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { capturar() },
                        enabled = lista && !capturando,
                        shape = FormaBoton,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (capturando) "Guardando..." else "Tomar foto")
                    }
                }
            }
        }
    }
}
