package com.llsl.viper4android.api

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import com.llsl.viper4android.data.repository.ViperRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
        require(method == "get_presets") { "Unknown method: $method" }

        val identity = Binder.clearCallingIdentity()
        try {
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
