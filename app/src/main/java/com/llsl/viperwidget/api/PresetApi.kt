package com.llsl.viperwidget.api

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class Preset(val id: Long, val name: String, val settingsJson: String)
data class LiveState(val deviceId: String, val settingsJson: String)

/** The only connection to ViPER4Android. Never starts its activity or service. */
object PresetApi {
    const val PERMISSION = "com.llsl.viper4android.permission.CONTROL_PRESETS"
    val URI: Uri = Uri.parse("content://com.llsl.viper4android.presets")

    fun hasPermission(context: Context) =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    private suspend fun <T> request(context: Context, block: () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                check(hasPermission(context)) { "Preset control permission required" }
                Result.success(block())
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Result.failure(e)
            }
        }

    suspend fun presets(context: Context): Result<List<Preset>> = request(context) {
        val result = context.contentResolver.call(URI, "get_presets", null, null)
        val rows = JSONArray(result?.getString("presets") ?: error("Preset list unavailable"))
        List(rows.length()) { index ->
            val row = rows.getJSONObject(index)
            Preset(row.getLong("id"), row.getString("name"), row.getString("settingsJson"))
        }
    }

    suspend fun state(context: Context): Result<LiveState> = request(context) {
        val result = context.contentResolver.call(URI, "get_state", null, null)
            ?: error("Live state unavailable")
        LiveState(
            result.getString("deviceId") ?: error(result.getString("error") ?: "Live state unavailable"),
            result.getString("settingsJson") ?: error("Live state unavailable"),
        )
    }

    suspend fun apply(context: Context, id: Long): Result<Unit> = request(context) {
        val result = context.contentResolver.call(URI, "apply_preset", id.toString(), null)
        check(result?.getBoolean("accepted") == true) { result?.getString("error") ?: "Preset rejected" }
    }

    fun matches(current: String?, saved: String): Boolean {
        if (current == null) return false
        return try {
            fun canonical(raw: String) = JSONObject(raw).apply {
                remove("name")
                remove("createdAt")
            }
            equal(canonical(current), canonical(saved))
        } catch (_: Exception) {
            false
        }
    }

    private fun equal(a: Any?, b: Any?): Boolean = when {
        a is JSONObject && b is JSONObject ->
            a.length() == b.length() && a.keys().asSequence().all { b.has(it) && equal(a.get(it), b.get(it)) }
        a is JSONArray && b is JSONArray ->
            a.length() == b.length() && (0 until a.length()).all { equal(a.get(it), b.get(it)) }
        a is Number && b is Number -> a.toDouble() == b.toDouble()
        else -> a == b
    }
}
