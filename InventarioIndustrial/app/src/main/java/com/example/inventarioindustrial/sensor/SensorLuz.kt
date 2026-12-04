package com.example.inventarioindustrial.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// Por debajo de este valor hay poca luz para fotografiar
const val LUX_POCA_LUZ = 40f

// Para quitar el aviso la luz debe superar este valor (así no parpadea)
const val LUX_LUZ_SUFICIENTE = 80f

data class LecturaLuz(
    // false si el equipo no tiene sensor de luz
    val disponible: Boolean,
    // null mientras no llega la primera medición
    val lux: Float?
)

// Lee el sensor de luz solo mientras la pantalla está visible
@Composable
fun recordarSensorLuz(): LecturaLuz {
    val contexto = LocalContext.current
    val cicloDeVida = LocalLifecycleOwner.current

    val administrador = remember {
        contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val sensor = remember { administrador.getDefaultSensor(Sensor.TYPE_LIGHT) }
    var lux by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(cicloDeVida, sensor) {
        val oyente = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                lux = event.values.firstOrNull()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        // Se registra al entrar o volver a la pantalla y se libera al salir
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME && sensor != null) {
                administrador.registerListener(oyente, sensor, SensorManager.SENSOR_DELAY_UI)
            } else if (evento == Lifecycle.Event.ON_PAUSE) {
                administrador.unregisterListener(oyente)
            }
        }
        cicloDeVida.lifecycle.addObserver(observador)

        onDispose {
            cicloDeVida.lifecycle.removeObserver(observador)
            administrador.unregisterListener(oyente)
        }
    }

    return LecturaLuz(disponible = sensor != null, lux = lux)
}
