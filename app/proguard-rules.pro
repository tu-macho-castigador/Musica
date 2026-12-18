# Prisma — reglas ProGuard mínimas y seguras.
# Media3, Compose y AndroidX traen sus propias reglas de consumidor;
# aquí solo protegemos lo que puede accederse por reflexión.

# Servicio de reproducción (registrado en el manifiesto por acción de Media3).
-keep class com.prisma.music.playback.PlaybackService { *; }

# No advertir por clases de Media3/Compose (ya vienen con reglas).
-dontwarn androidx.media3.**
-dontwarn androidx.compose.**
-dontwarn androidx.palette.**
-dontwarn com.google.common.**