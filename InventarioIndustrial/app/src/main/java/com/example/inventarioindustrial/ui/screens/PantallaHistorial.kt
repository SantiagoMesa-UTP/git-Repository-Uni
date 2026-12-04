package com.example.inventarioindustrial.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.inventarioindustrial.model.Solicitud
import com.example.inventarioindustrial.ui.components.EstadoVacio
import com.example.inventarioindustrial.ui.components.formatearFecha

// Pedidos confirmados por el usuario que tiene la sesión abierta
@Composable
fun PantallaHistorial(
    nombreUsuario: String,
    solicitudes: List<Solicitud>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Mis solicitudes", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Usuario: $nombreUsuario",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (solicitudes.isEmpty()) {
            item {
                EstadoVacio("Aún no has confirmado ninguna solicitud")
            }
        }

        items(solicitudes, key = { it.id }) { solicitud ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(formatearFecha(solicitud.fecha), style = MaterialTheme.typography.titleMedium)
                    for (linea in solicitud.lineas) {
                        Text(
                            text = "${linea.cantidad} ${linea.unidad} · ${linea.codigo} - ${linea.descripcion}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
