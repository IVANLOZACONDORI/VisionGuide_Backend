# VisionGuide / Lulu Eye - Versión PRO Internet + Bastón Automático

## Qué se corrigió

1. **IA por internet más estable**
   - La app normaliza automáticamente el link del backend.
   - Si por error pegas `/health` o `/debug/openai`, la app lo corrige.
   - Si olvidas `https://`, la app lo agrega.
   - Aumenté los tiempos de espera porque servidores gratuitos como Render pueden tardar en despertar.

2. **Bastón Bluetooth automático**
   - Al abrir la app, busca y conecta automáticamente con `ESP32_BASTON`.
   - Si se desconecta, vuelve a intentar solo.
   - El botón en pantalla queda como apoyo para otra persona, pero el uso principal es el botón físico del bastón.

3. **Sin vibrador**
   - Eliminé el uso del motor vibrador.
   - El bastón ahora solo funciona como control físico de voz.
   - Al presionar el botón, manda `VOICE` por Bluetooth y la app detiene la voz, escucha y responde.

## Configuración de Android

En `android_app/local.properties` coloca tu backend público:

```properties
VISION_BACKEND_URL=https://TU_BACKEND_PUBLICO.onrender.com/
```

No coloques:

```properties
VISION_BACKEND_URL=https://TU_BACKEND_PUBLICO.onrender.com/health
```

Contactos:

```properties
EMERGENCY_MOM_PHONE=71234567
EMERGENCY_DAD_PHONE=72345678
EMERGENCY_BROTHER_PHONE=73456789
EMERGENCY_HOSPITAL_PHONE=167
EMERGENCY_POLICE_PHONE=110
EMERGENCY_DEFAULT_PHONE=71234567
BLUETOOTH_DEVICE_NAME=ESP32_BASTON
```

Luego en Android Studio:

```text
File > Sync Project with Gradle Files
Build > Clean Project
Run
```

## Pruebas del servidor de internet

En navegador prueba:

```text
https://TU_BACKEND_PUBLICO.onrender.com/health
https://TU_BACKEND_PUBLICO.onrender.com/debug/openai
```

`/health` debe confirmar que el backend está activo.
`/debug/openai` debe confirmar que la API de OpenAI funciona.

Si `/health` funciona pero `/debug/openai` falla, el problema está en variables del servidor: `OPENAI_API_KEY`, créditos o modelo.

## Bastón ESP32

El sketch está en:

```text
esp32_baston/control_baston.ino/control_baston.ino.ino
```

Cableado:

```text
Botón: GPIO 4 ↔ GND
```

No se usa motor vibrador.

En Monitor Serial a 115200, al presionar el botón debe salir:

```text
Enviado a Android: VOICE
```

La primera vez debes emparejar el celular con `ESP32_BASTON` desde Bluetooth del sistema. Después la app intenta conectarse sola.
