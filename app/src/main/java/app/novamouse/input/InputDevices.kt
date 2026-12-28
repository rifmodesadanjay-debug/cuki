package app.novamouse.input

import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

data class InputDevices(
    val keyboard: Boolean = false,
    val mouse: Boolean = false,
    val names: List<String> = emptyList(),
    /** Info mouse: nama, vendor:product, dan jumlah tombol bila tersedia. */
    val mouseNames: List<String> = emptyList(),
)

private fun scan(): InputDevices {
    val all = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }.filter { !it.isVirtual }
    val mice = all.filter { it.supportsSource(InputDevice.SOURCE_MOUSE) }
    return InputDevices(
        keyboard = all.any { it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC },
        mouse = mice.isNotEmpty(),
        names = all.filter { it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC }
            .map { "${it.name} (ID ${it.vendorId}:${it.productId})" },
        mouseNames = mice.map { describeMouse(it) },
    )
}

/** Info perangkat mouse dari InputDevice; ditampilkan apa adanya, tanpa asumsi merek. */
fun describeMouse(device: InputDevice): String {
    val id = "ID ${device.vendorId}:${device.productId}"
    val source = if ((device.sources and InputDevice.SOURCE_TOUCHPAD) != 0) "touchpad" else "mouse"
    return "${device.name} ($id, $source)"
}

/** Memperbarui status saat perangkat dipasang atau dicabut. */
@Composable
fun rememberInputDevices(): InputDevices {
    val context = LocalContext.current
    var state by remember { mutableStateOf(InputDevices()) }
    DisposableEffect(context) {
        val manager = context.getSystemService(InputManager::class.java)
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { state = scan() }
            override fun onInputDeviceRemoved(deviceId: Int) { state = scan() }
            override fun onInputDeviceChanged(deviceId: Int) { state = scan() }
        }
        manager.registerInputDeviceListener(listener, null)
        state = scan()
        onDispose { manager.unregisterInputDeviceListener(listener) }
    }
    return state
}
