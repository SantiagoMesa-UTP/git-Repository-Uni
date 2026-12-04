package com.example.inventarioindustrial.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.inventarioindustrial.ui.theme.FormaBoton

@Composable
fun PantallaLogin(
    ingresando: Boolean,
    error: String?,
    alCambiarDatos: () -> Unit,
    alIngresar: (String, String) -> Unit
) {
    var usuario by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "Inventario Industrial",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Inicia sesión para entrar al almacén",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = usuario,
            onValueChange = {
                usuario = it
                alCambiarDatos()
            },
            label = { Text("Usuario") },
            singleLine = true,
            isError = intento && usuario.isBlank(),
            supportingText = { if (intento && usuario.isBlank()) Text("Ingresa el usuario") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = clave,
            onValueChange = {
                clave = it
                alCambiarDatos()
            },
            label = { Text("Contraseña") },
            singleLine = true,
            isError = intento && clave.isBlank(),
            supportingText = { if (intento && clave.isBlank()) Text("Ingresa la contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        if (error != null) {
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                intento = true
                if (usuario.isNotBlank() && clave.isNotBlank()) {
                    alIngresar(usuario, clave)
                }
            },
            enabled = !ingresando,
            shape = FormaBoton,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (ingresando) "Ingresando..." else "Iniciar sesión")
        }
    }
}
