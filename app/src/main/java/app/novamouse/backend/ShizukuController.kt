package app.novamouse.backend

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Display
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.novamouse.BuildConfig
import app.novamouse.IInjector
import app.novamouse.data.encodeProfiles
import app.novamouse.domain.Profile
import rikka.shizuku.Shizuku
import kotlin.math.max
import kotlin.math.min

/** Ukuran layar penuh dalam orientasi landscape. */
@Suppress("DEPRECATION")
fun landscapeSize(context: Context): Pair<Int, Int> {
    val metrics = DisplayMetrics()
    context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(metrics)
    return max(metrics.widthPixels, metrics.heightPixels) to min(metrics.widthPixels, metrics.heightPixels)
}

object ShizukuController {
    var status by mutableStateOf("Belum aktif")
        private set

    private var injector: IInjector? = null
    private var pending: (() -> Unit)? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            injector = IInjector.Stub.asInterface(binder)
            pending?.invoke()
            pending = null
        }

        override fun onServiceDisconnected(name: ComponentName) {
            injector = null
            status = "Backend berhenti"
        }
    }

    private fun args(context: Context) =
        Shizuku.UserServiceArgs(ComponentName(context.packageName, InjectorService::class.java.name))
            .daemon(true) // tetap hidup saat game di depan
            .processNameSuffix("injector")
            .version(BuildConfig.VERSION_CODE)

    private fun ready(): Boolean {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
            status = "Shizuku tidak berjalan. Pasang dan jalankan Shizuku terlebih dahulu."
            return false
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(1)
            status = "Izinkan NOVA MOUSE di dialog Shizuku, lalu tekan lagi."
            return false
        }
        return true
    }

    fun start(context: Context, profile: Profile) {
        if (!ready()) return
        val (width, height) = landscapeSize(context)
        val send = {
            status = runCatching { injector!!.start(encodeProfiles(listOf(profile)), width, height) }
                .getOrElse { "Gagal: $it" }
        }
        if (injector?.asBinder()?.pingBinder() == true) {
            send()
        } else {
            pending = send
            status = "Menghubungkan..."
            runCatching { Shizuku.bindUserService(args(context), connection) }
                .onFailure { status = "Gagal: $it" }
        }
    }

    fun stop(context: Context) {
        if (!ready()) return
        runCatching { Shizuku.unbindUserService(args(context), connection, true) }
        injector = null
        pending = null
        status = "Dihentikan"
    }
}
