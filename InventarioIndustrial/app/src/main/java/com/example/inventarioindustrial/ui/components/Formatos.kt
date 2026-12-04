package com.example.inventarioindustrial.ui.components

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val colombia = Locale.forLanguageTag("es-CO")

// 45522 -> $45.522
fun formatearPrecio(valor: Int): String {
    return "$" + NumberFormat.getIntegerInstance(colombia).format(valor)
}

// Fecha en milisegundos -> 15/11/2026 13:28
fun formatearFecha(fecha: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", colombia).format(Date(fecha))
}

// 4012.5 -> $4.012,50
fun formatearPesos(valor: Double): String {
    val formato = NumberFormat.getNumberInstance(colombia)
    formato.minimumFractionDigits = 2
    formato.maximumFractionDigits = 2
    return "$" + formato.format(valor)
}

// Precio en pesos convertido a dólares -> US$ 11,35
fun formatearDolares(pesos: Int, pesosPorDolar: Double): String {
    return "US$ " + formatearPesos(pesos / pesosPorDolar).removePrefix("$")
}
