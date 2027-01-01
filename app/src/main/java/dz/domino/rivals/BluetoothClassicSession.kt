package dz.domino.rivals

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Classic Bluetooth RFCOMM transport for nearby paired Android devices.
 * It deliberately does not perform discovery or access the internet.
 *
 * Wire protocol is UTF-8 newline-delimited messages. The game layer can send
 * validated commands/state snapshots through send(); this class owns only the
 * transport and never mutates a game round itself.
 */
class BluetoothClassicSession(
    private val adapter: BluetoothAdapter?,
    private val onStatus: (String) -> Unit,
    private val onMessage: (String) -> Unit
) {
    companion object {
        private const val SERVICE_NAME = "DominoRivalsDZ"
        private val SERVICE_UUID: UUID =
            UUID.fromString("c17d0a6e-4e53-4b0a-9f67-4c2e9c7a2031")
    }

    private val io = Executors.newCachedThreadPool()
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var server: BluetoothServerSocket? = null
    private val writeLock = Any()

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<BluetoothDevice> =
        adapter?.bondedDevices?.sortedBy { it.name ?: it.address }?.toList().orEmpty()

    @SuppressLint("MissingPermission")
    fun host() {
        val bt = adapter ?: return onStatus("هذا الهاتف لا يدعم Bluetooth")
        closeSockets()
        io.execute {
            try {
                val listening = bt.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                server = listening
                onStatus("في انتظار اتصال جهاز مقترن…")
                val accepted = listening.accept()
                server = null
                socket = accepted
                onStatus("اتصال Bluetooth جاهز: ${accepted.remoteDevice.name ?: accepted.remoteDevice.address}")
                readLoop(accepted)
            } catch (e: Exception) {
                onStatus("تعذر استقبال اتصال Bluetooth: ${e.message ?: "خطأ غير معروف"}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        val bt = adapter ?: return onStatus("هذا الهاتف لا يدعم Bluetooth")
        closeSockets()
        io.execute {
            try {
                bt.cancelDiscovery()
                val candidate = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                candidate.connect()
                socket = candidate
                onStatus("متصل عبر Bluetooth: ${device.name ?: device.address}")
                readLoop(candidate)
            } catch (e: Exception) {
                onStatus("فشل اتصال Bluetooth: ${e.message ?: "تحقق من الاقتران"}")
                closeSockets()
            }
        }
    }

    fun send(message: String): Boolean {
        val active = socket ?: return false
        return try {
            synchronized(writeLock) {
                val writer = BufferedWriter(OutputStreamWriter(active.outputStream, Charsets.UTF_8))
                writer.write(message.replace("\\n", " "))
                writer.newLine()
                writer.flush()
            }
            true
        } catch (_: Exception) {
            onStatus("انقطع اتصال Bluetooth")
            false
        }
    }

    private fun readLoop(active: BluetoothSocket) {
        try {
            val reader = BufferedReader(InputStreamReader(active.inputStream, Charsets.UTF_8))
            while (active.isConnected) {
                val line = reader.readLine() ?: break
                onMessage(line)
            }
        } catch (_: Exception) {
            // Closing a socket interrupts the blocking read.
        } finally {
            if (socket === active) {
                socket = null
                onStatus("انتهى اتصال Bluetooth")
            }
        }
    }

    fun close() {
        closeSockets()
        io.shutdownNow()
    }

    private fun closeSockets() {
        try { server?.close() } catch (_: Exception) { }
        server = null
        try { socket?.close() } catch (_: Exception) { }
        socket = null
    }
}
