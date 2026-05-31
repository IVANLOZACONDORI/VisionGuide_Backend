package com.example.visionguide.device

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import com.example.visionguide.BuildConfig
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class BluetoothManager(
    private val context: Context,
    private val onStatusChanged: (String) -> Unit,
    private val onCommandReceived: (String) -> Unit
) {
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var socket: BluetoothSocket? = null
    private var workerThread: Thread? = null
    private val running = AtomicBoolean(false)
    private val connected = AtomicBoolean(false)

    private val sppUUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val preferredDeviceName: String = BuildConfig.BLUETOOTH_DEVICE_NAME.ifBlank { "ESP32_BASTON" }

    fun isConnected(): Boolean = connected.get()

    fun start() {
        if (running.get()) return
        running.set(true)

        workerThread = Thread {
            connectionLoop()
        }.apply {
            name = "VisionGuide-Bluetooth"
            start()
        }
    }

    fun restart() {
        stop()
        Thread {
            sleepQuietly(350)
            start()
        }.start()
    }

    private fun connectionLoop() {
        while (running.get()) {
            try {
                if (bluetoothAdapter == null) {
                    onStatusChanged("Este celular no tiene Bluetooth.")
                    sleepQuietly(4000)
                    continue
                }

                if (!bluetoothAdapter.isEnabled) {
                    onStatusChanged("Activa el Bluetooth del celular.")
                    sleepQuietly(4000)
                    continue
                }

                if (!hasRequiredPermissions()) {
                    onStatusChanged("Faltan permisos Bluetooth. Acepta Bluetooth cercano.")
                    sleepQuietly(4000)
                    continue
                }

                val device = findBastonDevice()
                if (device == null) {
                    onStatusChanged("Bastón no encontrado. Empareja ESP32_BASTON una sola vez; la app se conectará automáticamente.")
                    sleepQuietly(5000)
                    continue
                }

                onStatusChanged("Conectando bastón ${safeName(device)} automáticamente...")
                bluetoothAdapter.cancelDiscovery()

                val connectedSocket = connectSocketWithFallback(device)
                socket = connectedSocket
                connected.set(true)

                onStatusChanged("Bastón conectado. Presiona el botón físico para hablar.")
                readLoop(connectedSocket.inputStream)
            } catch (e: Exception) {
                if (running.get()) {
                    onStatusChanged("Bluetooth sin conexión: ${e.message ?: "reintentando"}")
                }
            } finally {
                connected.set(false)
                closeConnection()
                if (running.get()) sleepQuietly(2500)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBastonDevice(): BluetoothDevice? {
        val devices = bluetoothAdapter?.bondedDevices?.toList().orEmpty()
        if (devices.isEmpty()) return null

        val preferred = preferredDeviceName.trim().uppercase()
        if (preferred.isNotBlank()) {
            devices.firstOrNull { safeName(it).uppercase() == preferred }?.let { return it }
            devices.firstOrNull { safeName(it).uppercase().contains(preferred) }?.let { return it }
        }

        val keywords = listOf(
            "ESP32_BASTON", "BASTON", "BASTÓN", "VISIONGUIDE", "VISION", "LULU", "ESP32", "HC-05", "HC-06"
        )

        return devices.firstOrNull { device ->
            val name = safeName(device).uppercase()
            keywords.any { key -> name.contains(key) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
        var firstError: Exception? = null

        try {
            // Para ESP32 BluetoothSerial suele funcionar mejor con socket inseguro.
            val insecure = device.createInsecureRfcommSocketToServiceRecord(sppUUID)
            insecure.connect()
            return insecure
        } catch (e: Exception) {
            firstError = e
            try { closeConnection() } catch (_: Exception) {}
        }

        try {
            val secure = device.createRfcommSocketToServiceRecord(sppUUID)
            secure.connect()
            return secure
        } catch (e: Exception) {
            throw firstError ?: e
        }
    }

    private fun readLoop(input: InputStream) {
        val buffer = ByteArray(64)
        val commandBuffer = StringBuilder()

        while (running.get()) {
            val count = input.read(buffer)
            if (count <= 0) break

            val chunk = String(buffer, 0, count, Charsets.UTF_8)
            for (char in chunk) {
                if (char == '\n' || char == '\r' || char == ';') {
                    dispatchCommand(commandBuffer.toString())
                    commandBuffer.clear()
                } else if (!char.isISOControl()) {
                    commandBuffer.append(char)

                    val current = commandBuffer.toString().trim().uppercase()
                    if (isInstantCommand(current)) {
                        dispatchCommand(current)
                        commandBuffer.clear()
                    } else if (commandBuffer.length > 40) {
                        dispatchCommand(commandBuffer.toString())
                        commandBuffer.clear()
                    }
                }
            }
        }

        dispatchCommand(commandBuffer.toString())
    }

    private fun isInstantCommand(command: String): Boolean {
        return command in setOf("VOICE", "BTN", "BUTTON", "TALK", "HABLAR", "PRESS", "PUSH", "SCAN", "READY")
    }

    private fun dispatchCommand(raw: String) {
        val command = raw.trim()
        if (command.isBlank()) return
        onCommandReceived(command)
    }

    fun sendCommand(command: String) {
        // Sin vibrador: se conserva este método solo para futuros comandos de diagnóstico.
        // El bastón profesional trabaja como control de voz, no como motor háptico.
        try {
            val output = socket?.outputStream ?: return
            output.write((command.trim() + "\n").toByteArray(Charsets.UTF_8))
            output.flush()
        } catch (_: Exception) {
            onStatusChanged("Bastón conectado, pero no pude enviar el comando auxiliar.")
        }
    }

    fun stop() {
        running.set(false)
        closeConnection()
        workerThread?.interrupt()
        workerThread = null
    }

    private fun closeConnection() {
        connected.set(false)
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
    }

    @SuppressLint("MissingPermission")
    private fun safeName(device: BluetoothDevice): String {
        return try {
            device.name ?: device.address ?: "Bluetooth"
        } catch (_: Exception) {
            "Bluetooth"
        }
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: Exception) {
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val connectGranted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED

            val scanGranted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED

            connectGranted && scanGranted
        } else {
            true
        }
    }
}
