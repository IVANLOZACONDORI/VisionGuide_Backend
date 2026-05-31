# VisionGuide / Lulu Eye - Asistente profesional con voz inteligente

Esta versión mejora el comportamiento del asistente para que sea más profesional, natural e innovador.

## Mejoras principales

- La app funciona como un solo asistente artificial visual.
- El usuario no necesita navegar por menús: presiona el botón del bastón y habla.
- La voz ya no se solapa: cada frase termina antes de iniciar la siguiente.
- Las respuestas normales quedan en cola de voz.
- Las alertas críticas como “Alto, obstáculo delante” tienen prioridad de seguridad.
- Si el usuario presiona el botón mientras la app habla, se corta la voz para escuchar al usuario.
- Las preguntas generales siguen usando IA tipo ChatGPT desde el backend.
- Las preguntas visuales usan cámara + IA.
- Los obstáculos urgentes se atienden localmente para responder rápido.

## Ejemplos de uso

El usuario puede decir:

- ¿Qué hay delante?
- ¿Puedo avanzar?
- Lee el cartel.
- Busca una puerta.
- Explícame qué es la inteligencia artificial.
- Cuéntame una curiosidad.
- Llama a mi mamá.
- Llama a la policía.
- Me caí.
- Auxilio.

## Voz profesional

El archivo importante es:

```text
android_app/app/src/main/java/com/example/visionguide/voice/VoiceManager.kt
```

Ahora usa cola de voz, pausa breve entre frases y alertas urgentes sin montar audios.

## Backend IA

Configura `vision-backend/.env`:

```env
OPENAI_API_KEY=sk-proj-tu_clave_real
OPENAI_MODEL=gpt-4.1-mini
PORT=3000
```

Ejecuta:

```powershell
cd vision-backend
npm install
npm start
```

## Android Studio

Abre:

```text
VisionGuide_proyecto/android_app
```

En `local.properties`, para celular físico usa la IP de tu computadora:

```properties
VISION_BACKEND_URL=http://192.168.1.5:3000/
```

Luego ejecuta:

```text
File > Sync Project with Gradle Files
Build > Clean Project
Run
```
