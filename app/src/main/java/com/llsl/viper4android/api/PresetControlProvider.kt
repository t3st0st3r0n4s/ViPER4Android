package com.llsl.viper4android.api

import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import com.llsl.viper4android.data.repository.ViperRepository
import com.llsl.viper4android.effect.serializeEffectPrefs
import com.llsl.viper4android.service.ViperService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

class PresetControlProvider : ContentProvider() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RepositoryEntryPoint {
        fun repository(): ViperRepository
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val app = requireNotNull(context).applicationContext
        app.enforceCallingPermission(
            "com.llsl.viper4android.permission.CONTROL_PRESETS",
            "Preset control permission required",
        )
        require(method == "get_presets" || method == "get_state") { "Unknown method: $method" }
        check(Looper.myLooper() != Looper.getMainLooper()) { "Call the preset API off the main thread" }

        val identity = Binder.clearCallingIdentity()
        try {
            if (method == "get_state") return runBlocking { getState(app) }
            val repository =
                EntryPointAccessors.fromApplication(app, RepositoryEntryPoint::class.java).repository()
            return runBlocking(Dispatchers.IO) {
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
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    private suspend fun getState(app: Context): Bundle =
        withContext(Dispatchers.Main.immediate) {
            val connected = CompletableDeferred<ViperService?>()
            val connection =
                object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                        connected.complete((binder as? ViperService.LocalBinder)?.service)
                    }

                    override fun onServiceDisconnected(name: ComponentName) {
                        connected.complete(null)
                    }

                    override fun onNullBinding(name: ComponentName) {
                        connected.complete(null)
                    }

                    override fun onBindingDied(name: ComponentName) {
                        connected.complete(null)
                    }
                }
            // No BIND_AUTO_CREATE: reading state must not start the audio service.
            val bound = app.bindService(Intent(app, ViperService::class.java), connection, 0)
            try {
                val state =
                    if (bound) {
                        withTimeoutOrNull(1000L) { connected.await()?.currentPresetState() }
                    } else {
                        null
                    }
                Bundle().apply {
                    if (state != null) {
                        putString("settingsJson", serializeEffectPrefs(state).toString())
                        putString("deviceId", state.activeDeviceId)
                    } else {
                        putString("error", "Live state unavailable")
                    }
                }
            } finally {
                app.unbindService(connection)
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
