# CIFRA v2.0 — compilar y probar (marco PASEF v1.0 STABLE, sin modificar)

## Compilar el APK (Android Studio)
1. Nuevo proyecto "Empty Views Activity", Kotlin, paquete `mx.eamr.cifra`, minSdk 26.
2. `app/build.gradle(.kts)`: añade `implementation("com.google.android.gms:play-services-nearby:19.3.0")` y `implementation("androidx.webkit:webkit:1.12.1")`.
3. Copia `BluetoothTransport.kt` y `MainActivity.kt` a `app/src/main/java/mx/eamr/cifra/`.
4. Copia `index.html` a `app/src/main/assets/index.html`.
5. Pega `AndroidManifest-fragmento.xml` en `AndroidManifest.xml` y pon `android:allowBackup="false"`.
6. Build → Build APK(s); instala en dos teléfonos físicos (Nearby no funciona en emulador).

## Prueba mínima (auditoría AM)
1. En ambos: abrir CIFRA, aceptar permisos, generar identidad.
2. Intercambiar QR cara a cara (Radar → Escanear QR); cada uno agrega al otro.
3. Modo avión + solo Bluetooth encendido, Wi-Fi y datos apagados. Esperar hasta ~1 min a que aparezca "En rango".
4. Enviar mensaje: 🕓 → ✓ (transmitido) → ✓✓ (ACK firmado del otro teléfono).
5. Alejarse, enviar (queda 🕓), volver a acercarse: debe entregarse solo.
6. Verificar: ningún paquete en claro (el contenido es AES-256-GCM con llave ECDH), la llave privada solo existe en IndexedDB local y en el respaldo cifrado.

## Límites declarados
- Funciona con la app abierta (sin servicio en primer plano aún).
- Solo texto; no hay notas de voz ni llamadas.
- El anuncio Bluetooth incluye la llave pública: permite detectar que hay un dispositivo CIFRA y rastrearlo por proximidad.
- El módulo secp256k1 viene de v1.0 (propio, verificado con vectores BIP-340): sustituir por @noble/curves antes de uso de alto riesgo.
- La llave privada en IndexedDB no está cifrada en reposo (confía en el sandbox de Android).
- Sin compilar ni probar aquí en dispositivos reales: el QR sí se verificó con un decodificador independiente (jsQR).
