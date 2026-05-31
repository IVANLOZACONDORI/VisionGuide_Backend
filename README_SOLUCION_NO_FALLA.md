# VisionGuide - solución estable IA + detección local

Esta versión corrige dos problemas comunes:

1. La app decía demasiadas veces "no avances". Ahora solo bloquea cuando hay peligro claro o cercano. Si solo ve un objeto visible, recomienda avanzar lento con bastón.
2. La app mostraba "No pude conectar con la IA" sin explicar bien. Ahora verifica el backend y muestra mensajes más claros.

## Prueba obligatoria en tu PC

En `vision-backend` ejecuta:

```powershell
npm install
npm start
```

Luego prueba en navegador de la PC:

```text
http://localhost:3000/health
http://localhost:3000/debug/openai
```

`/health` debe decir `openaiKeyConfigured:true`.
`/debug/openai` debe decir `ok:true`.

## Si usas celular físico

En `android_app/local.properties` NO uses 10.0.2.2. Eso es solo para emulador.

Usa la IP real de tu laptop:

```properties
VISION_BACKEND_URL=http://192.168.1.5:3000/
```

Cambia `192.168.1.5` por tu IPv4 de `ipconfig`.

Luego en Android Studio:

```text
File > Sync Project with Gradle Files
Build > Clean Project
Run
```

## Firewall Windows

Si desde el celular no abre `http://TU_IP:3000/health`, ejecuta PowerShell como administrador:

```powershell
New-NetFirewallRule -DisplayName "VisionGuide Backend 3000" -Direction Inbound -Protocol TCP -LocalPort 3000 -Action Allow
```

## Nota realista

La API de OpenAI requiere clave real y créditos activos. Si no hay crédito o la clave está mal, la app seguirá con detección local, pero no responderá como ChatGPT.
