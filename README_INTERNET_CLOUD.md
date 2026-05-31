# VisionGuide IA en Internet / Producción

Esta versión está preparada para que la IA ya no dependa de la laptop. La app Android debe llamar a un backend público HTTPS, por ejemplo:

```properties
VISION_BACKEND_URL=https://visionguide-backend.onrender.com/
```

## Arquitectura final

```text
Celular Android -> Backend público en internet -> OpenAI API -> Respuesta hablada en la app
```

## Opción recomendada: Render

1. Sube la carpeta `VisionGuide_proyecto` a un repositorio GitHub.
2. En Render crea un servicio desde el archivo `render.yaml`.
3. Cuando Render pida variables secretas, coloca:

```env
OPENAI_API_KEY=sk-proj-tu_clave_real
```

4. Verifica que Render tenga también:

```env
OPENAI_MODEL=gpt-4o-mini
NODE_ENV=production
```

5. Cuando termine el despliegue, Render te dará una URL parecida a:

```text
https://visionguide-backend.onrender.com
```

6. Prueba estas rutas en el navegador:

```text
https://visionguide-backend.onrender.com/health
https://visionguide-backend.onrender.com/debug/openai
```

Si `/health` responde, el servidor está vivo. Si `/debug/openai` responde `ok:true`, la IA ya está conectada.

## Cambiar Android para usar internet

En Android Studio abre:

```text
android_app/local.properties
```

Cambia la IP de la laptop por la URL pública:

```properties
VISION_BACKEND_URL=https://visionguide-backend.onrender.com/
```

Luego ejecuta:

```text
File > Sync Project with Gradle Files
Build > Clean Project
Run
```

## Importante para que no falle

Para una app de asistencia a persona no vidente, no uses plan gratuito si necesitas disponibilidad real. En planes gratuitos el servidor puede dormir o tardar en despertar. Para producción usa un plan siempre activo, por ejemplo `starter` en Render.

## Qué queda en el celular

- Detección rápida local de obstáculos.
- Voz profesional sin solapar frases.
- Botón del bastón para activar escucha.
- Comandos de emergencia y llamadas.
- Preguntas tipo ChatGPT usando el backend público.

## Qué queda en el servidor

- API Key de OpenAI protegida.
- Análisis inteligente de imagen.
- Respuestas conversacionales.
- Diagnóstico `/health` y `/debug/openai`.
