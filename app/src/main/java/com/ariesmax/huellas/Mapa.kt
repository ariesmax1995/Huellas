package com.ariesmax.huellas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.ComposeMapColorScheme
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState

// Ecuador continental y Galápagos
private val limitesEcuador = LatLngBounds(LatLng(-5.05, -92.05), LatLng(1.70, -75.15))

// Comprobación aproximada: cerca de las fronteras puede incluir algo de los países vecinos
fun enEcuador(latitud: Double, longitud: Double): Boolean =
    latitud in -5.05..1.70 && (longitud in -81.10..-75.15 || longitud in -92.05..-89.20)

// Colores de "diario de viaje" para el mapa. Los nombres de los locales siguen visibles.
private const val ESTILO_HUELLAS = """
[
  {"featureType":"landscape","elementType":"geometry","stylers":[{"color":"#F4ECD8"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#A9CBD6"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#C9D9B5"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#FFFFFF"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#F2C58B"}]}
]
"""

// Lo que el usuario acaba de tocar en el mapa
private data class PuntoMapa(
    val nombre: String,
    val latitud: Double,
    val longitud: Double,
    val pendiente: Pendiente? = null
)

@OptIn(MapsComposeExperimentalApi::class)
@Composable
fun PantallaMapa(
    recuerdos: List<Recuerdo>,
    pendientes: List<Pendiente>,
    hayPermiso: Boolean,
    alQuererIr: (nombre: String, latitud: Double, longitud: Double) -> Unit,
    alQuitarPendiente: (Pendiente) -> Unit,
    alSellar: (latitud: Double, longitud: Double, nombre: String, pendienteId: Long) -> Unit
) {
    var categoria by rememberSaveable { mutableStateOf("Todos") }
    var lugarElegido by rememberSaveable { mutableStateOf("") }
    var punto by remember { mutableStateOf<PuntoMapa?>(null) }

    val visibles = recuerdos.filter { categoria == "Todos" || it.categoria == categoria }
    val lugares = visibles.groupBy { it.lugar }

    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(-1.60, -78.60), 6.5f)
    }

    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Titulo("Mi Ecuador", "Lugares sellados: ${lugares.size} · mantén pulsado para marcar un punto")
            Filtros(categorias, categoria) {
                categoria = it
                lugarElegido = ""
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camara,
                mapColorScheme = ComposeMapColorScheme.LIGHT,
                properties = MapProperties(
                    isMyLocationEnabled = hayPermiso,
                    latLngBoundsForCameraTarget = limitesEcuador,
                    minZoomPreference = 5f,
                    mapStyleOptions = MapStyleOptions(ESTILO_HUELLAS)
                ),
                uiSettings = MapUiSettings(zoomControlsEnabled = false),
                onMapClick = {
                    punto = null
                    lugarElegido = ""
                },
                onPOIClick = {
                    lugarElegido = ""
                    punto = PuntoMapa(it.name.replace("\n", " "), it.latLng.latitude, it.latLng.longitude)
                },
                onMapLongClick = {
                    lugarElegido = ""
                    punto = PuntoMapa("", it.latitude, it.longitude)
                }
            ) {
                lugares.forEach { (nombre, lista) ->
                    key(nombre) {
                        val ultimo = lista.first()
                        MarkerComposable(
                            nombre, lista.size, ultimo.id,
                            state = rememberUpdatedMarkerState(LatLng(ultimo.latitud, ultimo.longitud)),
                            onClick = {
                                punto = null
                                lugarElegido = nombre
                                true
                            }
                        ) {
                            Abanico(lista)
                        }
                    }
                }
                if (categoria == "Todos") {
                    pendientes.forEach { pendiente ->
                        key(pendiente.id) {
                            MarkerComposable(
                                pendiente.id,
                                state = rememberUpdatedMarkerState(LatLng(pendiente.latitud, pendiente.longitud)),
                                onClick = {
                                    lugarElegido = ""
                                    punto = PuntoMapa(pendiente.nombre, pendiente.latitud, pendiente.longitud, pendiente)
                                    true
                                }
                            ) {
                                Text("📌", fontSize = 32.sp)
                            }
                        }
                    }
                }
            }

            val tarjeta = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .fillMaxWidth(0.82f)
                .background(PapelClaro, RoundedCornerShape(14.dp))
                .padding(14.dp)

            val tocado = punto
            val elegido = lugares[lugarElegido]
            if (tocado != null) {
                var nombre by remember(tocado) { mutableStateOf(tocado.nombre) }
                Column(tarjeta) {
                    if (tocado.nombre.isEmpty()) {
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text("Nombre del lugar") },
                            singleLine = true
                        )
                    } else {
                        Text(tocado.nombre, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        Button(onClick = {
                            punto = null
                            alSellar(tocado.latitud, tocado.longitud, nombre, tocado.pendiente?.id ?: 0L)
                        }) { Text("Sellar aquí") }
                        val pendiente = tocado.pendiente
                        if (pendiente != null) {
                            TextButton(onClick = {
                                punto = null
                                alQuitarPendiente(pendiente)
                            }) { Text("Quitar") }
                        } else {
                            TextButton(
                                enabled = nombre.isNotBlank(),
                                onClick = {
                                    punto = null
                                    alQuererIr(nombre.trim(), tocado.latitud, tocado.longitud)
                                }
                            ) { Text("📌 Quiero ir") }
                        }
                    }
                }
            } else if (elegido != null) {
                Column(tarjeta) {
                    Text(lugarElegido, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text("Última visita: ${elegido.first().fechaBonita()}")
                    Text(elegido.first().nota, fontSize = 14.sp)
                    TextButton(onClick = { lugarElegido = "" }) { Text("Cerrar") }
                }
            }
        }
    }
}
