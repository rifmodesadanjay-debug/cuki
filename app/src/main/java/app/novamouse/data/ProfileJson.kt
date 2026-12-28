package app.novamouse.data

import app.novamouse.domain.Profile
import app.novamouse.engine.Control
import app.novamouse.engine.ControlType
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
                .put("sy", c.sensY.toDouble()).put("accel", c.accel.toDouble())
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
                c.float("size"), keys.map { keys.getString(it) }, c.float("sx"), c.float("sy"), c.float("accel"),
            )
        })
    }
}
