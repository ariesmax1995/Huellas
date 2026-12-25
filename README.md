[README.md](https://github.com/user-attachments/files/36828097/README.md)
# Huellas 👣

App Android para guardar recuerdos de los lugares que visitas en Ecuador. Cada lugar se convierte en una estampilla sobre tu propio mapa.

## Funciones
- Guardar lugares con GPS o tocando el mapa
- Fotos desde la cámara o la galería, con nota y categoría
- Mapa de Ecuador (continente y Galápagos) con estilo propio
- "Mi historia": sendero cronológico y calendario
- Colecciones propias y lista de lugares por visitar
- Buscador

Los recuerdos y las fotos se guardan en el teléfono.

## Tecnologías
- Kotlin y Jetpack Compose (Material 3)
- Room, con migraciones de base de datos
- Google Maps Compose
- Fused Location Provider
- FileProvider y selector de fotos de Android

## Cómo ejecutarlo
1. Clona el repositorio y ábrelo en Android Studio.
2. Crea una clave de "Maps SDK for Android" en Google Cloud.
3. Agrega en `local.properties`: `MAPS_API_KEY=tu_clave`
4. Ejecuta la app.
