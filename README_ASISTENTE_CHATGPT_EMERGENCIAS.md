# VisionGuide / Lulu Eye - Asistente IA + emergencias

Esta versión convierte la app en un asistente único: el usuario presiona el botón del bastón, habla natural y la app decide si debe responder como IA, analizar la cámara o iniciar una llamada.

## Funciones añadidas

- Respuestas tipo ChatGPT para preguntas generales y curiosidades.
- Comandos naturales:
  - ¿Qué hay delante?
  - ¿Puedo avanzar?
  - Describe la escena.
  - Lee el cartel.
  - Cuéntame una curiosidad.
  - ¿Qué es la inteligencia artificial?
  - Llama a mi mamá.
  - Llama a mi papá.
  - Llama a mi hermano.
  - Llama a mi hospital.
  - Llama a la policía.
  - Auxilio.
  - Tuve un accidente.
  - Me caí.

## Configurar contactos

En `android_app/local.properties` coloca números reales:

```properties
VISION_BACKEND_URL=http://IP_DE_TU_PC:3000/

EMERGENCY_MOM_PHONE=76543210
EMERGENCY_DAD_PHONE=71234567
EMERGENCY_BROTHER_PHONE=79876543
EMERGENCY_HOSPITAL_PHONE=167
EMERGENCY_POLICE_PHONE=110
EMERGENCY_DEFAULT_PHONE=76543210
```

Si `EMERGENCY_DEFAULT_PHONE` está vacío, cuando el usuario diga “auxilio” o “tuve un accidente”, la app intentará llamar en este orden: mamá, papá, hermano, hospital y policía.

## Backend IA

En `vision-backend/.env` coloca tu clave:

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

## Android Studio

Abre la carpeta:

```text
VisionGuide_proyecto/android_app
```

Luego:

```text
File > Sync Project with Gradle Files
Build > Clean Project
Run
```

## Nota importante

Para llamadas, Android puede pedir permiso de teléfono. Si el permiso de llamada directa no está aceptado, la app abre el marcador con el número listo y el usuario debe confirmar la llamada.
