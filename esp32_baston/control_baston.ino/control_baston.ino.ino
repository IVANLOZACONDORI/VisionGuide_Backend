#include "BluetoothSerial.h"

BluetoothSerial SerialBT;

// =========================================
// LULU EYE - BASTÓN BLUETOOTH PROFESIONAL
// =========================================
// Función del bastón:
// - El botón físico SOLO activa la escucha de voz en Android.
// - No usa motor vibrador.
// - No manda patrones hápticos.
//
// Cableado recomendado del botón:
// Un lado del botón a GPIO 4.
// El otro lado del botón a GND.
// Se usa INPUT_PULLUP, por eso presionado = LOW.

const int BUTTON_PIN = 4;

bool lastReading = HIGH;
bool stableState = HIGH;
unsigned long lastDebounceTime = 0;
const unsigned long DEBOUNCE_MS = 70;

void setup() {
  pinMode(BUTTON_PIN, INPUT_PULLUP);

  Serial.begin(115200);
  delay(400);

  if (!SerialBT.begin("ESP32_BASTON")) {
    Serial.println("ERROR: no se pudo iniciar Bluetooth.");
    return;
  }

  Serial.println("ESP32_BASTON listo.");
  Serial.println("Empareja el celular con ESP32_BASTON una sola vez.");
  Serial.println("Al presionar el botón se enviará VOICE para que Android escuche al usuario.");
  sendReady();
}

void loop() {
  handleButton();
  handleAndroidMessages();
}

void handleButton() {
  bool reading = digitalRead(BUTTON_PIN);

  if (reading != lastReading) {
    lastDebounceTime = millis();
  }

  if ((millis() - lastDebounceTime) > DEBOUNCE_MS) {
    if (reading != stableState) {
      stableState = reading;

      if (stableState == LOW) {
        sendToPhone("VOICE");
      }
    }
  }

  lastReading = reading;
}

void handleAndroidMessages() {
  if (!SerialBT.available()) return;

  String command = SerialBT.readStringUntil('\n');
  command.trim();
  if (command.length() == 0) return;

  Serial.print("Recibido desde Android: ");
  Serial.println(command);

  if (command == "PING") {
    sendToPhone("READY");
  }
}

void sendReady() {
  sendToPhone("READY");
}

void sendToPhone(String command) {
  SerialBT.println(command);
  SerialBT.flush();
  Serial.print("Enviado a Android: ");
  Serial.println(command);
}
