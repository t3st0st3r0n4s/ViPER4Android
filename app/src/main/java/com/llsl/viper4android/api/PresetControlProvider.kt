package com.llsl.viper4android.api

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import com.llsl.viper4android.audio.AudioOutputDetector
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.effect.deserializeEffectPrefs
import com.llsl.viper4android.effect.loadEffectStateFromPrefs
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.service.ViperService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PresetControlProvider : ContentProvider() {
    companion object {
        private const val PERMISSION = "com.llsl.viper4android.permission.CONTROL_PRESETS"
        private val URI = Uri.parse("content://com.llsl.viper4android.presets")

        internal fun notifyChanged(context: Context) {
            context.contentResolver.notifyChange(URI, null, 0)
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RepositoryEntryPoint {
        fun repository(): ViperRepository
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val app = requireNotNull(context).applicationContext
        app.enforceCallingPermission(PERMISSION, "Preset control permission required")
        val identity = Binder.clearCallingIdentity()
        try {
            val repository =
                EntryPointAccessors.fromApplication(app, RepositoryEntryPoint::class.java).repository()
            return runBlocking(Dispatchers.IO) {
                when (method) {
                    "get_presets" -> {
                        val rows = JSONArray()
                        repository.getAllPresets().first().forEach { preset ->
                            rows.put(
                                JSONObject()
                                    .put("id", preset.id)
                                    .put("name", preset.name)
                                    .put("settingsJson", preset.settingsJson),
                            )
                        }
                        Bundle().apply { putString("presets", rows.toString()) }
                    }

                    "get_state" -> {
                        val state = ViperService.presetState() ?: run {
                            val device =
                                withContext(Dispatchers.Main.immediate) {
                                    val detector = AudioOutputDetector(app)
                                    try {
                                        detector.activeDevice.value
                                    } finally {
                                        detector.stop()
                                    }
                                }
                            val base = loadEffectStateFromPrefs(repository)
                            val saved = repository.getDeviceSettings(device.id)
                            val current =
                                saved?.let { deserializeEffectPrefs(JSONObject(it.settingsJson), base) } ?: base
                            current.copy(activeDeviceId = device.id)
                        }
                        Bundle().apply {
                            putString("settingsJson", serializeEffectPrefs(state).toString())
                            putString("deviceId", state.activeDeviceId)
                        }
                    }

                    "apply_preset" -> {
                        val id = arg?.toLongOrNull()
                        if (id == null || id <= 0 || repository.getPresetById(id) == null) {
                            Bundle().apply {
                                putBoolean("accepted", false)
                                putString("error", "Unknown preset")
                            }
                        } else {
                            try {
                                app.startForegroundService(
                                    Intent(app, ViperService::class.java)
                                        .setAction(ViperService.ACTION_APPLY_PRESET)
                                        .putExtra(ViperService.EXTRA_PRESET_ID, id),
                                )
                                Bundle().apply { putBoolean("accepted", true) }
                            } catch (e: IllegalStateException) {
                                Bundle().apply {
                                    putBoolean("accepted", false)
                                    putString("error", e.message)
                                }
                            }
                        }
                    }

                    else -> throw IllegalArgumentException("Unknown method: $method")
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = throw UnsupportedOperationException()

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()
}
