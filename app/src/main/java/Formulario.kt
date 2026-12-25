package com.ariesmax.huellas

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun FormularioSello(
    latitud: Double,
    longitud: Double,
    nombreInicial: String,
    alCancelar: () -> Unit,
    alGuardar: (Recuerdo) -> Unit
) {
    var lugar by rememberSaveable { mutableStateOf(nombreInicial) }
    var nota by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("Cafeterías") }
    var emoji by rememberSaveable { mutableStateOf("☕") }

    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var foto by rememberSaveable { mutableStateOf<String?>(null) }
    var temporal by rememberSaveable { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    fun usarFoto(origen: Uri, alTerminar: () -> Unit = {}) {
        procesando = true
        alcance.launch {
            val nueva = guardarFoto(contexto, origen)
            if (nueva != null) {
                borrarFoto(contexto, foto) // si ya había una, se reemplaza
                foto = nueva
            }
            procesando = false
            alTerminar()
        }
    }

    // La cámara y la galería del celular no necesitan permisos extra
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val archivo = temporal?.let { File(carpetaFotos(contexto), it) }
        if (tomada && archivo != null) usarFoto(Uri.fromFile(archivo)) { archivo.delete() }
        else archivo?.delete()
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) usarFoto(uri)
    }

    fun cancelar() {
        borrarFoto(contexto, foto)
        alCancelar()
    }

    AlertDialog(
        onDismissRequest = { cancelar() },
        title = { Text("Sellar este lugar") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("📍 %.5f, %.5f".format(latitud, longitud), fontSize = 12.sp)
                val vista = rememberFoto(foto, 800)
                if (vista != null) {
                    Image(
                        vista, "Foto elegida",
                        Modifier.fillMaxWidth().height(160.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !procesando,
                        onClick = {
                            val nombre = "camara_${System.currentTimeMillis()}.jpg"
                            temporal = nombre
                            camara.launch(uriParaCamara(contexto, File(carpetaFotos(contexto), nombre)))
                        }
                    ) { Text("📷 Cámara") }
                    OutlinedButton(
                        enabled = !procesando,
                        onClick = {
                            galeria.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) { Text("🖼️ Galería") }
                }
                OutlinedTextField(
                    value = lugar,
                    onValueChange = { lugar = it },
                    label = { Text("Nombre del lugar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Filtros(categorias.drop(1), categoria) { categoria = it }
                Filtros(listOf("☕", "🍲", "🌳", "🚲", "🌅", "🎉", "❤️"), emoji) { emoji = it }
                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    label = { Text("Tu recuerdo") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = lugar.isNotBlank() && !procesando,
                onClick = {
                    alGuardar(
                        Recuerdo(
                            emoji = emoji,
                            lugar = lugar.trim(),
                            categoria = categoria,
                            fecha = System.currentTimeMillis(),
                            nota = nota.trim(),
                            latitud = latitud,
                            longitud = longitud,
                            foto = foto
                        )
                    )
                }
            ) { Text("Guardar sello") }
        },
        dismissButton = { TextButton(onClick = { cancelar() }) { Text("Cancelar") } }
    )
}
