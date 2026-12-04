package com.example.inventarioindustrial.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.inventarioindustrial.model.Material
import java.io.File

// Muestra la fotografía tomada con la cámara; si no hay, la imagen incluida en la app
@Composable
fun FotoMaterial(
    material: Material,
    modifier: Modifier = Modifier
) {
    val imagenIncluida = painterResource(id = imagenMaterial(material))
    val foto = material.fotoRuta?.let { File(it) }

    if (foto != null && foto.exists()) {
        AsyncImage(
            model = foto,
            contentDescription = "Fotografía de ${material.descripcion}",
            error = imagenIncluida,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Image(
            painter = imagenIncluida,
            contentDescription = material.descripcion,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    }
}
