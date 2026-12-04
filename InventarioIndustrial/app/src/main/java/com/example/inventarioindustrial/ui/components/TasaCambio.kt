package com.example.inventarioindustrial.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.inventarioindustrial.viewmodel.EstadoTasa

// Valor del dólar (segunda API) con sus estados de carga, error y sin datos
@Composable
fun TarjetaTasaCambio(
    estado: EstadoTasa,
    alActualizar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Dólar hoy (USD a COP)", style = MaterialTheme.typography.titleMedium)

            val tasa = estado.tasa
            if (tasa != null) {
                Text(
                    text = "US$ 1 = ${formatearPesos(tasa.pesosPorDolar)}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val origen = if (estado.error != null) "Última consulta guardada, publicada el " else "Publicada el "
                Text(
                    text = origen + formatearFecha(tasa.actualizado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (!estado.cargando) {
                Text("No hay datos de la tasa de cambio.")
            }

            if (estado.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text("Consultando la tasa...", style = MaterialTheme.typography.bodySmall)
            }

            estado.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Text(
                text = "Para cotizar con proveedores en dólares. Fuente: ExchangeRate-API (open.er-api.com)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(onClick = alActualizar, enabled = !estado.cargando) {
                Text(if (estado.error != null) "Reintentar" else "Actualizar tasa")
            }
        }
    }
}
