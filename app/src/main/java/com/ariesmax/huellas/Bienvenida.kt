package com.ariesmax.huellas

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// La bienvenida se muestra solo la primera vez
@Composable
fun Raiz() {
    val contexto = LocalContext.current
    val ajustes = remember { contexto.getSharedPreferences("huellas", Context.MODE_PRIVATE) }
    var vista by remember { mutableStateOf(ajustes.getBoolean("bienvenida_vista", false)) }

    if (vista) {
        AppHuellas()
    } else {
        Bienvenida {
            ajustes.edit().putBoolean("bienvenida_vista", true).apply()
            vista = true
        }
    }
}

@Composable
fun Bienvenida(alEmpezar: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Papel)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("👣", fontSize = 72.sp)
        Text("Huellas", color = Tinta, fontSize = 44.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text("Tu Ecuador, sello a sello", color = Coral, fontSize = 18.sp)
        Spacer(Modifier.height(32.dp))
        listOf(
            "📍  Sella los lugares que visitas",
            "📷  Guarda una foto y una nota",
            "📌  Anota a dónde quieres ir",
            "🔒  Tus recuerdos se guardan en tu celular"
        ).forEach {
            Text(it, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Tinta, textAlign = TextAlign.Start)
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = alEmpezar) { Text("Empezar mi historia") }
    }
}
