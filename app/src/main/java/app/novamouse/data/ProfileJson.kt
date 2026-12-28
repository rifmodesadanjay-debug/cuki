package app.novamouse.data

import app.novamouse.domain.Profile
import app.novamouse.engine.Control
import app.novamouse.engine.ControlType
import app.novamouse.engine.MouseSettings
import org.json.JSONArray
import org.json.JSONObject

private fun <T> JSONArray.map(f: (Int) -> T) = (0 until length()).map(f)
private fun JSONObject.float(key: String) = getDouble(key).toFloat()

fun encodeProfiles(list: List<Profile>): String = JSONArray(list.map { p ->
    JSONObject().put("id", p.id).put("name", p.name).putOpt("game", p.gamePackage)
        .put("controls", JSONArray(p.controls.map { c ->
            JSONObject().put("id", c.id).put("type", c.type.name)
                .put("x", c.x.toDouble()).put("y", c.y.toDouble()).put("size", c.size.toDouble())
                .put("keys", JSONArray(c.keys)).put("sx", c.sensX.toDouble())
                .put("sy", c.sensY.toDouble()).put("accel", c.accel.toDouble()).put("resp", c.responseMs)
                .put("sm", c.smooth.toDouble())
        }))
}).toString()

fun decodeProfiles(text: String): List<Profile> {
    val array = JSONArray(text)
    return array.map { i ->
        val p = array.getJSONObject(i)
        val controls = p.getJSONArray("controls")
        Profile(p.getLong("id"), p.getString("name"), p.optString("game").ifEmpty { null }, controls.map { j ->
            val c = controls.getJSONObject(j)
            val keys = c.getJSONArray("keys")
            Control(
                c.getInt("id"), ControlType.valueOf(c.getString("type")), c.float("x"), c.float("y"),
                c.float("size"), keys.map { keys.getString(it) }, c.float("sx"), c.float("sy"), c.float("accel"), c.optInt("resp"),
                smooth = c.optDouble("sm", 0.0).toFloat(),
            )
        })
    }
}

/** Pengaturan mouse global, disimpan sebagai satu objek JSON. */
fun encodeMouse(m: MouseSettings): String = JSONObject()
    .put("ptr", m.pointerSensitivity.toDouble())
    .put("h", m.horizontal.toDouble())
    .put("v", m.vertical.toDouble())
    .put("acc", m.acceleration.toDouble())
    .put("smo", m.smoothing.toDouble())
    .put("scr", m.scrollSpeed.toDouble())
    .put("ih", m.invertHorizontal)
    .put("iv", m.invertVertical)
    .toString()

fun decodeMouse(text: String): MouseSettings {
    val o = JSONObject(text)
    val d = MouseSettings()
    return MouseSettings(
        pointerSensitivity = o.optDouble("ptr", d.pointerSensitivity.toDouble()).toFloat(),
        horizontal = o.optDouble("h", d.horizontal.toDouble()).toFloat(),
        vertical = o.optDouble("v", d.vertical.toDouble()).toFloat(),
        acceleration = o.optDouble("acc", d.acceleration.toDouble()).toFloat(),
        smoothing = o.optDouble("smo", d.smoothing.toDouble()).toFloat(),
        scrollSpeed = o.optDouble("scr", d.scrollSpeed.toDouble()).toFloat(),
        invertHorizontal = o.optBoolean("ih", false),
        invertVertical = o.optBoolean("iv", false),
    ).clamped()
}
