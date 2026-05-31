# Lulu Eye / VisionGuide con API de Inteligencia Artificial

Esta versión convierte la app en un asistente visual profesional:

- La app Android toma una imagen de la cámara.
- Envía la imagen al backend `vision-backend`.
- El backend consulta la API de OpenAI.
- La respuesta vuelve como JSON seguro para que la app lo lea en voz alta.

## 1. Configurar backend IA

Entra a la carpeta:

```bash
cd vision-backend
npm install
```

Crea un archivo `.env` usando `.env.example`:

```env
OPENAI_API_KEY=tu_api_key_aqui
OPENAI_MODEL=gpt-4.1-mini
PORT=3000
```

Levanta el servidor:

```bash
npm start
```

Debe mostrar:

```bash
Servidor IA activo en http://0.0.0.0:3000
```

## 2. Configurar Android

En `android_app/local.properties` cambia la URL:

### Si usas emulador Android

```properties
VISION_BACKEND_URL=http://10.0.2.2:3000/
```

### Si usas celular físico

El celular y la computadora deben estar en la misma red WiFi. Usa la IP de tu computadora:

```properties
VISION_BACKEND_URL=http://192.168.1.5:3000/
```

Luego abre `android_app` en Android Studio y ejecuta la app.

## 3. Comandos de voz que entiende

Puedes decir:

- ¿Qué tengo delante?
- ¿Puedo avanzar?
- Busca una puerta.
- Lee el cartel.
- Describe la escena.
- ¿Dónde estoy?
- ¿Qué hora es?
- ¿Cómo está el clima?

Si dices una frase no registrada, la app igual la manda a la IA como pregunta libre.

## 4. Seguridad

La clave de OpenAI ya no debe estar dentro de Android. Debe estar solo en el backend, dentro del archivo `.env`.

Si una clave fue subida por error dentro de `local.properties`, revócala y genera una nueva desde tu panel de OpenAI.
