package com.ariesmax.huellas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private const val VISITAR = "visitar"

// Una fila con estampillas a la izquierda que se puede tocar
@Composable
private fun Album(nombre: String, detalle: String, lista: List<Recuerdo>, icono: String, alAbrir: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(PapelClaro, RoundedCornerShape(14.dp))
            .clickable(onClick = alAbrir)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lista.isEmpty()) {
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) { Text(icono, fontSize = 32.sp) }
        } else {
            Abanico(lista, fondo = PapelClaro)
        }
        Spacer(Modifier.width(20.dp))
        Column {
            Text(nombre, fontSize = 18.sp, fontFamily = FontFamily.Serif)
            Text(detalle, fontSize = 13.sp)
        }
    }
}

@Composable
fun PantallaColecciones(
    recuerdos: List<Recuerdo>,
    pendientes: List<Pendiente>,
    dao: ColeccionDao,
    alQuitarPendiente: (Pendiente) -> Unit,
    alSellar: (Pendiente) -> Unit
) {
    val flujoColecciones = remember { dao.observarColecciones() }
    val flujoEnlaces = remember { dao.observarEnlaces() }
    val colecciones by flujoColecciones.collectAsState(initial = emptyList())
    val enlaces by flujoEnlaces.collectAsState(initial = emptyList())
    val alcance = rememberCoroutineScope()

    // "" = lista principal; "cat:…", "col:…" o VISITAR = álbum abierto
    var abierta by rememberSaveable { mutableStateOf("") }
    var creando by rememberSaveable { mutableStateOf(false) }
    var eligiendo by rememberSaveable { mutableStateOf(false) }
    var borrando by rememberSaveable { mutableStateOf(false) }

    fun lugaresDe(coleccion: String): List<Recuerdo> {
        val nombres = enlaces.filter { it.coleccion == coleccion }.map { it.lugar }.toSet()
        return recuerdos.filter { it.lugar in nombres }
    }

    BackHandler(enabled = abierta != "") { abierta = "" }

    val propia = if (abierta.startsWith("col:")) abierta.removePrefix("col:") else null

    if (creando) {
        var nombre by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creando = false },
            title = { Text("Nueva colección") },
            text = {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Ej.: Sitios con buena vista") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nombre.isNotBlank(),
                    onClick = {
                        val limpio = nombre.trim()
                        creando = false
                        alcance.launch { dao.crear(Coleccion(limpio)) }
                    }
                ) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { creando = false }) { Text("Cancelar") } }
        )
    }

    if (eligiendo && propia != null) {
        val marcados = enlaces.filter { it.coleccion == propia }.map { it.lugar }.toSet()
        AlertDialog(
            onDismissRequest = { eligiendo = false },
            title = { Text("Elige lugares") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (recuerdos.isEmpty()) Text("Primero sella algún lugar.")
                    recuerdos.map { it.lugar }.distinct().forEach { lugar ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = lugar in marcados,
                                onCheckedChange = { marcar ->
                                    alcance.launch {
                                        val enlace = ColeccionLugar(propia, lugar)
                                        if (marcar) dao.agregar(enlace) else dao.quitar(enlace)
                                    }
                                }
                            )
                            Text(lugar)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { eligiendo = false }) { Text("Listo") } }
        )
    }

    if (borrando && propia != null) {
        AlertDialog(
            onDismissRequest = { borrando = false },
            title = { Text("¿Borrar la colección?") },
            text = { Text("Tus recuerdos no se borran.") },
            confirmButton = {
                TextButton(onClick = {
                    borrando = false
                    abierta = ""
                    alcance.launch {
                        dao.vaciar(propia)
                        dao.borrar(Coleccion(propia))
                    }
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { borrando = false }) { Text("Cancelar") } }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (abierta == "") {
            item {
                Titulo("Colecciones", "Tus álbumes de estampillas")
                Button(onClick = { creando = true }) { Text("+ Nueva colección") }
            }
            item {
                Album("Lugares por visitar", "${pendientes.size} pendientes", emptyList(), "📌") {
                    abierta = VISITAR
                }
            }
            items(colecciones) { coleccion ->
                val lista = lugaresDe(coleccion.nombre)
                Album(coleccion.nombre, "${lista.map { it.lugar }.distinct().size} lugares", lista, "📚") {
                    abierta = "col:${coleccion.nombre}"
                }
            }
            items(categorias.drop(1)) { categoria ->
                val lista = recuerdos.filter { it.categoria == categoria }
                Album(categoria, "Recuerdos: ${lista.size}", lista, "🗂️") { abierta = "cat:$categoria" }
            }
        } else {
            item {
                TextButton(onClick = { abierta = "" }) { Text("‹ Volver") }
                val titulo = if (abierta == VISITAR) "Por visitar" else abierta.substring(4)
                Titulo(titulo, if (abierta == VISITAR) "Márcalos desde el mapa" else "Tus recuerdos")
                if (propia != null) {
                    Row {
                        Button(onClick = { eligiendo = true }) { Text("Añadir o quitar lugares") }
                        TextButton(onClick = { borrando = true }) { Text("Borrar") }
                    }
                }
            }
            if (abierta == VISITAR) {
                if (pendientes.isEmpty()) {
                    item { Text("Toca un sitio en el mapa y elige «Quiero ir».") }
                }
                items(pendientes) { pendiente ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(PapelClaro, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text("📌 ${pendiente.nombre}", fontSize = 18.sp, fontFamily = FontFamily.Serif)
                        Row {
                            TextButton(onClick = { alSellar(pendiente) }) { Text("Ya estuve aquí") }
                            TextButton(onClick = { alQuitarPendiente(pendiente) }) { Text("Quitar") }
                        }
                    }
                }
            } else {
                val lista = if (propia != null) lugaresDe(propia)
                else recuerdos.filter { it.categoria == abierta.removePrefix("cat:") }
                if (lista.isEmpty()) item { Text("Este álbum todavía está vacío.") }
                items(lista) { Postal(it) }
            }
        }
    }
}
