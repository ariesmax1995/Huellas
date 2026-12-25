package com.ariesmax.huellas

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

val permisosUbicacion = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

fun tienePermiso(contexto: Context): Boolean = permisosUbicacion.any {
    ContextCompat.checkSelfPermission(contexto, it) == PackageManager.PERMISSION_GRANTED
}

// Solo se llama después de comprobar el permiso
@SuppressLint("MissingPermission")
fun obtenerUbicacion(
    contexto: Context,
    alObtener: (latitud: Double, longitud: Double) -> Unit,
    alFallar: () -> Unit
) {
    LocationServices.getFusedLocationProviderClient(contexto)
        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        .addOnSuccessListener { ubicacion ->
            if (ubicacion != null) alObtener(ubicacion.latitude, ubicacion.longitude) else alFallar()
        }
        .addOnFailureListener { alFallar() }
}
