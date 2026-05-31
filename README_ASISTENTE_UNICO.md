# VisionGuide / Lulu Eye - Asistente visual único

Esta versión está pensada para una persona no vidente.

## Cómo funciona

- La app ya no depende de varios botones.
- Al iniciar, la cámara escanea automáticamente.
- Si detecta peligro, habla sola: "Alto. Obstáculo delante...".
- El botón grande de la pantalla o el botón del bastón sirven solo para hablar con el asistente.
- La respuesta combina detección local rápida + API de IA para conversación natural.

## Flujo correcto

1. El celular detecta objetos localmente cada segundo.
2. Si hay riesgo, responde rápido sin esperar internet.
3. Cuando el usuario presiona el botón y habla, la app envía la imagen al backend.
4. El backend consulta OpenAI y devuelve una respuesta natural.

## Comandos de voz de ejemplo

- ¿Qué hay delante?
- ¿Puedo avanzar?
- Describe la escena.
- Lee el cartel.
- Busca una puerta.
- ¿Hay una silla cerca?
- ¿Por dónde debo girar?

## Botón del bastón

El ESP32 puede enviar por Bluetooth cualquiera de estos textos:

- VOICE
- BTN
- BUTTON
- TALK
- HABLAR

Para pedir solo un escaneo rápido:

- SCAN

## Backend

En `vision-backend/.env` debe estar:

```env
OPENAI_API_KEY=sk-proj-tu_clave_real
OPENAI_MODEL=gpt-4.1-mini
PORT=3000
```

Ejecutar:

```powershell
cd vision-backend
npm install
npm start
```

## Android

En `android_app/local.properties` colocar:

```properties
VISION_BACKEND_URL=http://IP_DE_TU_PC:3000/
```

Ejemplo:

```properties
VISION_BACKEND_URL=http://192.168.1.5:3000/
```

## Nota importante

Una cámara normal no mide distancia real exacta. La app aproxima cercanía por el tamaño del objeto en pantalla. Para un producto final profesional se recomienda agregar sensor ultrasónico, LiDAR o profundidad.
