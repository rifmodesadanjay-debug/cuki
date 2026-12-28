package app.novamouse.backend

import android.os.Process
import app.novamouse.IInjector
import app.novamouse.data.decodeProfiles
import app.novamouse.engine.*
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/** UserService Shizuku: membaca keyboard dari /dev/input dan menjalankan mapping engine. */
class InjectorService : IInjector.Stub() {
    private val lock = Any()
    private val opened = mutableSetOf<String>()
    private var handler: InputHandler? = null
    private var enabled = false
    private var ticking = false

    override fun destroy() {
        synchronized(lock) { handler?.handle(InputEvent.Reset) }
        exitProcess(0)
    }

    override fun start(profileJson: String, width: Int, height: Int): String = try {
        val profile = decodeProfiles(profileJson).single()
        synchronized(lock) {
            handler?.handle(InputEvent.Reset)
            val engine = MappingEngine(MappingConfiguration(profile.controls), width.toFloat() / height)
            handler = InputHandler(engine, TouchInjector(width, height))
            enabled = false
            if (!ticking) {
                ticking = true
                thread(isDaemon = true) {
                    while (true) {
                        Thread.sleep(8)
                        synchronized(lock) { runCatching { handler?.tick(8f) } }
                    }
                }
            }
            File("/dev/input").listFiles().orEmpty()
                .filter { it.name.startsWith("event") && it.path !in opened }
                .forEach { open(it) }
            if (opened.isEmpty()) "Gagal: tidak ada perangkat input yang bisa dibaca"
            else "Siap. Buka game, lalu tekan F12 untuk aktif/jeda."
        }
    } catch (e: Exception) {
        "Gagal: $e"
    }

    private fun open(file: File) {
        val stream = runCatching { DataInputStream(FileInputStream(file)) }.getOrNull() ?: return
        opened += file.path
        thread(isDaemon = true) {
            // struct input_event: timeval, u16 type, u16 code, s32 value.
            val header = if (Process.is64Bit()) 16 else 8
            val bytes = ByteArray(header + 8)
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder())
            runCatching {
                while (true) {
                    stream.readFully(bytes)
                    if (buffer.getShort(header).toInt() == 1) { // EV_KEY
                        onKey(buffer.getShort(header + 2).toInt(), buffer.getInt(header + 4))
                    }
                }
            }
            synchronized(lock) {
                opened -= file.path
                handler?.handle(InputEvent.Reset)
            }
            runCatching { stream.close() }
        }
    }

    private fun onKey(scancode: Int, value: Int) {
        synchronized(lock) {
            val down = value == 1
            val isKey = value == 0 || down // nilai 2 = pengulangan, diabaikan
            if (isKey && scancode == LinuxKeys.TOGGLE && down) {
                enabled = !enabled
                if (!enabled) handler?.handle(InputEvent.Reset)
            } else if (isKey && enabled) {
                LinuxKeys.code(scancode)?.let { handler?.handle(InputEvent.Button(it, down)) }
            }
            Unit
        }
    }
}
