package com.ariesmax.huellas

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta "diario de viaje": papel, tinta y sellos
val Papel = Color(0xFFF7F1E3)
val PapelClaro = Color(0xFFFFFBF2)
val Tinta = Color(0xFF173F4F)
val Coral = Color(0xFFD9593D)
val Hoja = Color(0xFF4F7A54)
val Mostaza = Color(0xFFC98F1B)

private val Colores = lightColorScheme(
    primary = Tinta,
    onPrimary = PapelClaro,
    secondary = Coral,
    secondaryContainer = Color(0xFFF4D6C8),
    onSecondaryContainer = Tinta,
    background = Papel,
    onBackground = Tinta,
    surface = Papel,
    onSurface = Tinta,
    onSurfaceVariant = Color(0xFF52666E),
    surfaceContainer = PapelClaro
)

@Composable
fun HuellasTema(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, content = contenido)
}
