package com.ariesmax.huellas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idioma = Locale.forLanguageTag("es-EC")

fun Recuerdo.dia(): LocalDate =
    Instant.ofEpochMilli(fecha).atZone(ZoneId.systemDefault()).toLocalDate()

fun Recuerdo.fechaBonita(): String =
    dia().format(DateTimeFormatter.ofPattern("d MMM yyyy", idioma))

fun Recuerdo.color(): Color = when (categoria) {
    "Cafeterías" -> Coral
    "Parques" -> Hoja
    "Paseos" -> Mostaza
    else -> Tinta
}

val categorias = listOf("Todos", "Cafeterías", "Restaurantes", "Parques", "Paseos")

@Composable
fun Titulo(texto: String, subtitulo: String) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(texto, fontSize = 30.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(subtitulo, fontSize = 14.sp)
    }
}

@Composable
fun Filtros(opciones: List<String>, elegida: String, alElegir: (String) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opciones.forEach { opcion ->
            FilterChip(
                selected = opcion == elegida,
                onClick = { alElegir(opcion) },
                label = { Text(opcion) }
            )
        }
    }
}

// La firma visual de Huellas: cada foto es una estampilla con borde dentado
@Composable
fun Estampilla(
    recuerdo: Recuerdo,
    tamano: Dp,
    modifier: Modifier = Modifier,
    fondo: Color = Papel
) {
    Box(
        modifier
            .size(tamano)
            .background(PapelClaro)
            .drawWithContent {
                drawContent()
                val radio = 3.dp.toPx()
                val paso = size.width / 6
                for (i in 0..6) {
                    val p = i * paso
                    drawCircle(fondo, radio, Offset(p, 0f))
                    drawCircle(fondo, radio, Offset(p, size.height))
                    drawCircle(fondo, radio, Offset(0f, p))
                    drawCircle(fondo, radio, Offset(size.width, p))
                }
            }
            .padding(6.dp)
            .background(recuerdo.color().copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        val foto = rememberFoto(recuerdo.foto, 200)
        if (foto != null) {
            Image(foto, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(recuerdo.emoji, fontSize = (tamano.value * 0.4f).sp)
        }
    }
}

// Varias visitas al mismo lugar se apilan como un abanico
@Composable
fun Abanico(recuerdos: List<Recuerdo>, modifier: Modifier = Modifier, fondo: Color = Papel) {
    Box(modifier.size(76.dp)) {
        recuerdos.take(3).reversed().forEachIndexed { indice, recuerdo ->
            val atras = minOf(recuerdos.size, 3) - 1 - indice
            Estampilla(recuerdo, 64.dp, Modifier.offset(6.dp, 6.dp).rotate(atras * 11f), fondo)
        }
        if (recuerdos.size > 1) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .background(Coral, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("${recuerdos.size}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Tarjeta tipo postal con la fecha como matasellos
@Composable
fun Postal(recuerdo: Recuerdo, alBorrar: (() -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(PapelClaro, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        val foto = rememberFoto(recuerdo.foto, 1000)
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (foto != null) 200.dp else 120.dp)
                .background(recuerdo.color().copy(alpha = 0.22f), RoundedCornerShape(8.dp))
        ) {
            if (foto != null) {
                Image(
                    foto, "Foto de ${recuerdo.lugar}",
                    Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(recuerdo.emoji, fontSize = 56.sp, modifier = Modifier.align(Alignment.Center))
            }
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .rotate(-12f)
                    .size(58.dp)
                    .background(PapelClaro.copy(alpha = 0.85f), CircleShape)
                    .border(2.dp, recuerdo.color(), CircleShape),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("${recuerdo.dia().dayOfMonth}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    recuerdo.dia().format(DateTimeFormatter.ofPattern("MMM yy", idioma)).uppercase(),
                    fontSize = 9.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(recuerdo.lugar, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        Text(recuerdo.nota, fontSize = 14.sp)
        Text(recuerdo.categoria, fontSize = 12.sp, color = recuerdo.color())
        if (alBorrar != null) {
            TextButton(onClick = alBorrar, modifier = Modifier.align(Alignment.End)) { Text("Borrar") }
        }
    }
}

// ---------- MI HISTORIA ----------

@Composable
fun PantallaHistoria(recuerdos: List<Recuerdo>, alBorrar: (Recuerdo) -> Unit) {
    var vista by rememberSaveable { mutableStateOf("Sendero") }
    var diaElegido by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var porBorrar by remember { mutableStateOf<Recuerdo?>(null) }

    porBorrar?.let { recuerdo ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            title = { Text("¿Borrar este recuerdo?") },
            text = { Text(recuerdo.lugar) },
            confirmButton = {
                TextButton(onClick = {
                    alBorrar(recuerdo)
                    porBorrar = null
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { porBorrar = null }) { Text("Cancelar") } }
        )
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 90.dp)
    ) {
        item {
            Titulo("Mi historia", "El camino que has ido dejando")
            Filtros(listOf("Sendero", "Calendario"), vista) { vista = it }
            Spacer(Modifier.height(12.dp))
        }
        if (vista == "Sendero") {
            if (recuerdos.isEmpty()) {
                item { Text("Tu historia empieza con el primer sello.") }
            }
            items(recuerdos, key = { it.id }) { recuerdo ->
                Postal(recuerdo) { porBorrar = recuerdo }
                // Sendero punteado hacia el recuerdo anterior
                Canvas(Modifier.fillMaxWidth().height(34.dp)) {
                    drawLine(
                        Tinta,
                        Offset(size.width / 2, 0f),
                        Offset(size.width / 2, size.height),
                        strokeWidth = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                    )
                }
            }
        } else {
            item { Calendario(recuerdos, diaElegido) { diaElegido = it } }
            items(recuerdos.filter { it.dia().toEpochDay() == diaElegido }, key = { it.id }) { recuerdo ->
                Postal(recuerdo) { porBorrar = recuerdo }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun Calendario(recuerdos: List<Recuerdo>, diaElegido: Long, alElegir: (Long) -> Unit) {
    var salto by rememberSaveable { mutableStateOf(0) }
    val mes = YearMonth.now().plusMonths(salto.toLong())

    // La semana empieza en lunes: casillas vacías antes del día 1
    val inicio = List<Int?>(mes.atDay(1).dayOfWeek.value - 1) { null } + (1..mes.lengthOfMonth()).toList()
    val celdas = inicio + List<Int?>((7 - inicio.size % 7) % 7) { null }

    Column(Modifier.padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { salto-- }) { Text("‹", fontSize = 24.sp) }
            Text(
                mes.format(DateTimeFormatter.ofPattern("MMMM yyyy", idioma)),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 20.sp,
                fontFamily = FontFamily.Serif
            )
            TextButton(onClick = { salto++ }) { Text("›", fontSize = 24.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, fontSize = 12.sp) }
            }
        }
        celdas.chunked(7).forEach { semana ->
            Row(Modifier.fillMaxWidth()) {
                semana.forEach { numero ->
                    val fecha = numero?.let { mes.atDay(it).toEpochDay() }
                    val recuerdo = recuerdos.firstOrNull { it.dia().toEpochDay() == fecha }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(recuerdo?.color()?.copy(alpha = 0.25f) ?: Color.Transparent)
                            .border(
                                2.dp,
                                if (fecha == diaElegido) Tinta else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = fecha != null) { if (fecha != null) alElegir(fecha) },
                        contentAlignment = Alignment.Center
                    ) {
                        val foto = rememberFoto(recuerdo?.foto, 150)
                        if (numero != null && foto != null) {
                            Image(foto, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Text(
                                "$numero",
                                Modifier.background(PapelClaro.copy(alpha = 0.85f), CircleShape).padding(horizontal = 5.dp),
                                fontSize = 12.sp
                            )
                        } else if (numero != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$numero", fontSize = 12.sp)
                                if (recuerdo != null) Text(recuerdo.emoji, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- BUSCAR ----------

@Composable
fun PantallaBuscar(recuerdos: List<Recuerdo>) {
    var texto by rememberSaveable { mutableStateOf("") }
    val resultados = recuerdos.filter {
        it.lugar.contains(texto, ignoreCase = true) ||
            it.nota.contains(texto, ignoreCase = true) ||
            it.categoria.contains(texto, ignoreCase = true)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Titulo("Buscar", "Por lugar, nota o categoría")
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("¿Qué quieres recordar?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (resultados.isEmpty()) {
            item { Text("No hay recuerdos que coincidan.") }
        }
        items(resultados) { recuerdo ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Estampilla(recuerdo, 60.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(recuerdo.lugar, fontWeight = FontWeight.Bold)
                    Text("${recuerdo.fechaBonita()} · ${recuerdo.categoria}", fontSize = 13.sp)
                }
            }
        }
    }
}
