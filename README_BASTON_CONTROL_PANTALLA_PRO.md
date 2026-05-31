# Lulu Eye - Bastón Bluetooth + controles en pantalla

## Qué trae esta versión

- El botón físico del ESP32_BASTON activa la voz de la app.
- El usuario no necesita mantener presionado: presiona una vez, habla y la app escucha hasta silencio o hasta 9 segundos.
- Se mantienen controles visibles en pantalla para que otra persona pueda ayudar:
  - HABLAR
  - Escanear
  - Conectar bastón
  - Ayuda rápida
- Estado separado del bastón: la app muestra si está buscando, conectado o si recibió VOICE.
- Bluetooth más estable: reconexión automática, búsqueda por nombres parecidos y lectura robusta de comandos.
- Llamadas directas si el permiso de Teléfono está aceptado.

## Nombre Bluetooth obligatorio

El ESP32 se anuncia como:

```text
ESP32_BASTON
```

En Android `local.properties` debe existir:

```properties
BLUETOOTH_DEVICE_NAME=ESP32_BASTON
```

## Cableado del botón

Conecta el botón así:

```text
Un lado del botón -> GPIO 4
El otro lado -> GND
```

El código usa `INPUT_PULLUP`, por eso el botón presionado se lee como `LOW`.

Si tu botón está conectado a otro GPIO, cambia esta línea del archivo `.ino`:

```cpp
const int BUTTON_PIN = 4;
```

## Uso normal

1. Cargar el código `control_baston.ino.ino` al ESP32.
2. Emparejar el celular con `ESP32_BASTON` desde Bluetooth.
3. Abrir la app Android.
4. Si no conecta solo, tocar `Conectar bastón`.
5. Presionar una vez el botón físico del bastón.
6. Cuando la app diga que escucha, hablar:

```text
¿Qué hay delante?
¿Puedo avanzar?
Llama a mi mamá.
Llama a la policía.
Describe la escena.
```

## Backend de IA por internet

Si ya subiste el backend a internet, en `local.properties` usa tu URL pública:

```properties
VISION_BACKEND_URL=https://tu-backend.onrender.com/
```

No coloques la API KEY de OpenAI en Android. La clave va solo en el servidor backend.

## Números de emergencia

Configura números reales antes de compilar:

```properties
EMERGENCY_MOM_PHONE=71234567
EMERGENCY_DAD_PHONE=72345678
EMERGENCY_BROTHER_PHONE=73456789
EMERGENCY_HOSPITAL_PHONE=167
EMERGENCY_POLICE_PHONE=110
EMERGENCY_DEFAULT_PHONE=71234567
```

Para llamada directa debes aceptar el permiso `Teléfono / Realizar llamadas` en el celular.

## Prueba rápida del botón

Abre Monitor Serial a 115200. Al presionar el botón debe aparecer:

```text
Enviado a Android: VOICE
```

Si no aparece, el problema es de cableado o pin del botón.
