CIFRA v2.0 — Comunicación Soberana

Mensajería de texto cifrada de extremo a extremo entre teléfonos cercanos, por Bluetooth y sin internet. Sin número telefónico, sin correo y sin servidor propio. Tu identidad es un par de llaves que solo tú controlas.

🔗 Versión web (solo pruebas): https://edheller33.github.io/CIFRA/

Dos modos de uso

• APK Android (modo completo): incluye el puente Bluetooth (BluetoothTransport.kt, MainActivity.kt). Es el único modo que envía y recibe sin internet. Ver GUIA.md.
• PWA en el navegador: identidad, contactos, QR y cola local funcionan, pero un navegador no puede usar Bluetooth entre teléfonos; los mensajes solo viajan por relays cuando hay internet.

Cómo funciona

• Llaves generadas en el teléfono; contactos agregados en persona con QR.
• Cada mensaje va cifrado (ECDH + AES-256-GCM) y firmado (Schnorr).
• Cola persistente: si el contacto no está en rango, el mensaje espera (🕓) y sale solo al encontrarse (✓), hasta recibir confirmación firmada (✓✓).
• Respaldo cifrado local en .json (PBKDF2 + AES-GCM).

¿Qué protege?

El contenido de los mensajes: solo el destinatario puede leerlo y cada paquete se verifica.

¿Qué no cubre?

• Un dispositivo ya comprometido o desbloqueado en manos ajenas.
• Los metadatos de proximidad: por Bluetooth se anuncia la llave pública, así que alguien cercano puede detectar que hay un dispositivo CIFRA.
• Alcance: unos 10–50 m por salto; no hay envío instantáneo a distancia.
• No incluye llamadas de voz ni notas de voz (v1.0 las tenía por WebRTC; v2.0 es solo texto).

Aviso técnico

La identidad y firma (secp256k1/Schnorr) usan una implementación propia verificada contra vectores BIP-340, sin auditoría de terceros. El cifrado del contenido usa primitivas nativas (AES-256-GCM). Es razonable para uso cotidiano; ante amenazas de alto riesgo, sustituir ese módulo por una librería auditada.
