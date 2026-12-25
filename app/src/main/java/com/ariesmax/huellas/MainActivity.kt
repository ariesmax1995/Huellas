package com.ariesmax.huellas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import android.graphics.Color as ColorAndroid

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barraClara = SystemBarStyle.light(ColorAndroid.TRANSPARENT, ColorAndroid.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barraClara, navigationBarStyle = barraClara)
        setContent {
            HuellasTema { Raiz() }
        }
    }
}

@Composable
fun AppHuellas() {
    val contexto = LocalContext.current
    val dao = remember { BaseHuellas.obtener(contexto).recuerdos() }
    val albumes = remember { BaseHuellas.obtener(contexto).colecciones() }
    val flujoPendientes = remember { albumes.observarPendientes() }
    val pendientes by flujoPendientes.collectAsState(initial = emptyList())
    // Si se está sellando un "lugar por visitar", se quita de la lista al guardar
    var pendienteEnCurso by rememberSaveable { mutableStateOf(0L) }
    val flujo = remember { dao.observarTodos() }
    val recuerdos by flujo.collectAsState(initial = emptyList())

    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var buscando by remember { mutableStateOf(false) }
    // Coordenadas del sello que se está creando (null = formulario cerrado)
    var punto by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    var nombreSugerido by rememberSaveable { mutableStateOf("") }
    var hayPermiso by remember { mutableStateOf(tienePermiso(contexto)) }
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    fun avisar(mensaje: String) {
        alcance.launch { avisos.showSnackbar(mensaje) }
    }

    // Huellas funciona en todo el Ecuador
    fun abrirFormulario(latitud: Double, longitud: Double, nombre: String, pendienteId: Long = 0L) {
        if (enEcuador(latitud, longitud)) {
            pendienteEnCurso = pendienteId
            nombreSugerido = nombre
            punto = doubleArrayOf(latitud, longitud)
        } else {
            avisar("Huellas solo guarda lugares dentro del Ecuador.")
        }
    }

    fun quererIr(nombre: String, latitud: Double, longitud: Double) {
        if (!enEcuador(latitud, longitud)) {
            avisar("Huellas solo guarda lugares dentro del Ecuador.")
            return
        }
        alcance.launch {
            albumes.agregarPendiente(Pendiente(nombre = nombre, latitud = latitud, longitud = longitud))
            avisos.showSnackbar("Añadido a «Lugares por visitar»")
        }
    }

    fun quitarPendiente(pendiente: Pendiente) {
        alcance.launch { albumes.quitarPendiente(pendiente.id) }
    }

    fun ubicar() {
        buscando = true
        obtenerUbicacion(
            contexto,
            alObtener = { latitud, longitud ->
                buscando = false
                abrirFormulario(latitud, longitud, "")
            },
            alFallar = {
                buscando = false
                avisar("No pude ubicarte. Activa el GPS e inténtalo otra vez.")
            }
        )
    }

    val pedirPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { respuestas ->
        hayPermiso = respuestas.values.any { it }
        if (hayPermiso) ubicar()
        else avisar("Sin permiso de ubicación no puedo sellar lugares.")
    }

    punto?.let { coordenadas ->
        FormularioSello(
            latitud = coordenadas[0],
            longitud = coordenadas[1],
            nombreInicial = nombreSugerido,
            alCancelar = { punto = null },
            alGuardar = { nuevo ->
                punto = null
                alcance.launch {
                    dao.insertar(nuevo)
                    if (pendienteEnCurso != 0L) albumes.quitarPendiente(pendienteEnCurso)
                    avisos.showSnackbar("¡Sello guardado!")
                }
            }
        )
    }

    val pestanas = listOf(
        "🗺️" to "Mapa",
        "👣" to "Mi historia",
        "📚" to "Colecciones",
        "🔎" to "Buscar"
    )

    Scaffold(
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = {
            NavigationBar {
                pestanas.forEachIndexed { indice, (emoji, nombre) ->
                    NavigationBarItem(
                        selected = pestana == indice,
                        onClick = { pestana = indice },
                        icon = { Text(emoji, fontSize = 22.sp) },
                        label = { Text(nombre) }
                    )
                }
            }
        },
        floatingActionButton = {
            // El botón solo aparece en la pestaña Mapa
            if (pestana == 0) ExtendedFloatingActionButton(
                containerColor = Coral,
                contentColor = PapelClaro,
                onClick = {
                    if (!buscando) {
                        if (tienePermiso(contexto)) ubicar()
                        else pedirPermiso.launch(permisosUbicacion)
                    }
                }
            ) {
                Text(if (buscando) "Buscando…" else "📍 Sellar este lugar")
            }
        }
    ) { margenes ->
        Box(Modifier.padding(margenes)) {
            when (pestana) {
                0 -> PantallaMapa(
                    recuerdos, pendientes, hayPermiso,
                    alQuererIr = { nombre, latitud, longitud -> quererIr(nombre, latitud, longitud) },
                    alQuitarPendiente = { quitarPendiente(it) }
                ) { latitud, longitud, nombre, pendienteId ->
                    abrirFormulario(latitud, longitud, nombre, pendienteId)
                }
                1 -> PantallaHistoria(recuerdos) { alcance.launch {
                    dao.borrar(it)
                    borrarFoto(contexto, it.foto)
                } }
                2 -> PantallaColecciones(
                    recuerdos, pendientes, albumes,
                    alQuitarPendiente = { quitarPendiente(it) }
                ) { abrirFormulario(it.latitud, it.longitud, it.nombre, it.id) }
                else -> PantallaBuscar(recuerdos)
            }
        }
    }
}
