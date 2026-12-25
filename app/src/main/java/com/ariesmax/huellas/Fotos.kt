package com.ariesmax.huellas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Las fotos se guardan dentro de la app; en la base de datos solo va el nombre
fun carpetaFotos(contexto: Context): File = File(contexto.filesDir, "fotos").apply { mkdirs() }

fun uriParaCamara(contexto: Context, archivo: File): Uri =
    FileProvider.getUriForFile(contexto, "${contexto.packageName}.fotos", archivo)

fun borrarFoto(contexto: Context, nombre: String?) {
    if (nombre != null) File(carpetaFotos(contexto), nombre).delete()
}

// Calcula cuánto reducir una imagen para no llenar la memoria
private fun opcionesReducidas(ancho: Int, alto: Int, ladoMaximo: Int): BitmapFactory.Options {
    var muestra = 1
    while (maxOf(ancho, alto) / muestra > ladoMaximo) muestra *= 2
    return BitmapFactory.Options().apply { inSampleSize = muestra }
}

// Copia la foto a la app: más liviana y con la orientación corregida
suspend fun guardarFoto(contexto: Context, origen: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        fun abrir() = contexto.contentResolver.openInputStream(origen) ?: error("No se pudo abrir")

        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        abrir().use { BitmapFactory.decodeStream(it, null, medidas) }
        val opciones = opcionesReducidas(medidas.outWidth, medidas.outHeight, 1600)
        val original = abrir().use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: error("No es una imagen")

        val orientacion = abrir().use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
        val grados = when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val derecha = Bitmap.createBitmap(
            original, 0, 0, original.width, original.height,
            Matrix().apply { postRotate(grados) }, true
        )

        val destino = File(carpetaFotos(contexto), "foto_${System.currentTimeMillis()}.jpg")
        destino.outputStream().use { derecha.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        destino.name
    }.getOrNull()
}

@Composable
fun rememberFoto(nombre: String?, ladoMaximo: Int): ImageBitmap? {
    val contexto = LocalContext.current
    return remember(nombre, ladoMaximo) {
        nombre?.let {
            val ruta = File(carpetaFotos(contexto), it).path
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(ruta, medidas)
            val opciones = opcionesReducidas(medidas.outWidth, medidas.outHeight, ladoMaximo)
            BitmapFactory.decodeFile(ruta, opciones)?.asImageBitmap()
        }
    }
}
