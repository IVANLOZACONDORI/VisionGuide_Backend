# VisionGuide / Lulu Eye - PRO Voz, Cámara y Grabación

Esta versión corrige el uso del botón físico del bastón ESP32 y mejora el modo asistente visual.

## Mejoras incluidas

- Botón del bastón por Bluetooth: al presionar envía `VOICE`.
- Al recibir `VOICE`, la app detiene cualquier voz que esté hablando y activa el micrófono.
- La app escucha la orden completa del usuario y luego responde o ejecuta la acción.
- No se solapan frases del asistente: la voz se detiene antes de escuchar.
- Respuestas antiguas de IA se descartan si el usuario vuelve a presionar el botón.
- Interfaz más compacta: cámara más grande y botones más pequeños.
- Botones visibles para apoyo de otra persona: Hablar, Escanear, Guardar, Bastón y Ayuda.
- Guardado de escena: se guarda una imagen JPG de lo que ve la cámara en la carpeta `Pictures/LuluEye`.
- Comandos por voz para guardar: `guarda la escena`, `graba la escena`, `toma una foto`, `captura`.
- Si falla la IA de internet, la app responde con modo local usando los objetos detectados.

## Bastón ESP32

Nombre Bluetooth esperado:

```text
ESP32_BASTON
```

Botón recomendado:

```text
GPIO 4  <---- botón ----> GND
```

El código del ESP32 usa `INPUT_PULLUP`, por eso el botón presionado es LOW.

Al presionar debe aparecer en Monitor Serial:

```text
Enviado a Android: VOICE
```

## Backend de IA

En Android Studio, en `local.properties`, usa tu backend de internet:

```properties
VISION_BACKEND_URL=https\://TU-BACKEND.onrender.com/
```

No pongas la API KEY en Android. La clave va solo en el servidor cloud:

```env
OPENAI_API_KEY=sk-proj-tu_clave
OPENAI_MODEL=gpt-4o-mini
NODE_ENV=production
```

Pruebas obligatorias del servidor:

```text
https://TU-BACKEND.onrender.com/health
https://TU-BACKEND.onrender.com/debug/openai
```

## Llamadas directas

Configura los números en `local.properties`:

```properties
EMERGENCY_MOM_PHONE=...
EMERGENCY_DAD_PHONE=...
EMERGENCY_BROTHER_PHONE=...
EMERGENCY_DEFAULT_PHONE=...
EMERGENCY_HOSPITAL_PHONE=...
EMERGENCY_POLICE_PHONE=110
```

Acepta el permiso de teléfono en el celular para que la llamada sea directa.
