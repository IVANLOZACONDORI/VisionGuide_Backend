# VisionGuide / Lulu Eye - Modo Alexa Visual

Esta versión combina dos capas:

1. **Detección rápida local en Android**
   - Sirve para avisos urgentes: obstáculo delante, silla, mesa, persona, vehículo, mochila, etc.
   - Da instrucciones como: "Alto, silla delante, gira a la derecha con cuidado".
   - No depende de internet para el aviso rápido.

2. **Asistente con API de IA**
   - Sirve para conversar natural: "¿qué ves?", "¿puedo avanzar?", "lee el cartel", "busca la puerta".
   - Usa el backend `vision-backend` y tu `OPENAI_API_KEY` en el archivo `.env`.
   - No pongas la API KEY dentro de Android.

## Botones nuevos

- **Modo automático:** escanea seguido y avisa obstáculos.
- **Conversar con IA:** escucha la voz de manera repetida para hablar más natural.
- **Hablar una vez:** mantén presionado para decir una orden puntual.

## Ejemplos de voz

- "Lulu, qué hay delante"
- "Puedo avanzar"
- "Describe la escena"
- "Lee el cartel"
- "Busca una puerta"
- "Activa modo automático"
- "Detente"

## Backend

En `vision-backend/.env`:

```env
OPENAI_API_KEY=sk-proj-tu_clave_real
OPENAI_MODEL=gpt-4.1-mini
PORT=3000
```

Ejecutar:

```bash
cd vision-backend
npm install
npm start
```

## Android físico

En `android_app/local.properties` cambia la URL por la IP de tu PC:

```properties
VISION_BACKEND_URL=http://192.168.1.5:3000/
```

El celular y la PC deben estar en el mismo WiFi.
