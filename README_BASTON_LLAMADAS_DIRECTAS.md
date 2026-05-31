# VisionGuide - Bastón como botón principal y llamadas directas

## Funcionamiento corregido

- El no vidente no necesita tocar la pantalla.
- El botón físico del bastón envía `VOICE` por Bluetooth.
- Al recibir `VOICE`, Android activa el micrófono.
- El usuario habla natural: “qué hay delante”, “llama a papá”, “llama a la policía”, etc.
- La app no corta la frase al soltar el botón; escucha hasta silencio o tiempo máximo.

## Llamadas directas

La app usa `ACTION_CALL` para iniciar llamadas directas cuando escucha comandos como:

- “llama a papá”
- “llama a mamá”
- “llama a mi hermano”
- “llama al hospital”
- “llama a la policía”
- “auxilio”
- “tuve un accidente”

Para que sea directo, el usuario debe aceptar el permiso **Teléfono / CALL_PHONE** la primera vez. Si no se acepta ese permiso, Android no permite iniciar la llamada automática.

Configura números en `android_app/local.properties`:

```properties
EMERGENCY_MOM_PHONE=76543210
EMERGENCY_DAD_PHONE=71234567
EMERGENCY_BROTHER_PHONE=79876543
EMERGENCY_HOSPITAL_PHONE=167
EMERGENCY_POLICE_PHONE=110
EMERGENCY_DEFAULT_PHONE=76543210
```

## ESP32

El archivo del bastón está en:

`esp32_baston/control_baston.ino/control_baston.ino.ino`

Ahora el botón envía `VOICE` apenas se presiona y no envía `VOICE_END`, para no cortar la voz del usuario.

## Importante para probar

1. Empareja el celular con `ESP32_BASTON`.
2. Acepta permisos de Cámara, Micrófono, Bluetooth, Ubicación y Teléfono.
3. Para hablar, presiona una vez el botón físico del bastón.
4. Para llamadas directas, acepta el permiso de Teléfono.
