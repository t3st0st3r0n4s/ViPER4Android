# External preset control API

External applications can enumerate saved presets, read the current effect settings
and apply a saved preset without opening the ViPER4Android UI. The API uses
Android's `ContentResolver.call()` and the existing preset format. It does not
expose individual DSP parameters or introduce an active-preset ID.

## Access

- Package: `com.llsl.viper4android`
- Provider URI: `content://com.llsl.viper4android.presets`
- Permission: `com.llsl.viper4android.permission.CONTROL_PRESETS` (dangerous)

Declare the permission in the client manifest and request it at runtime before
using the API. Clients targeting Android 11 or later can declare provider
visibility to discover a compatible installation:

```xml
<uses-permission android:name="com.llsl.viper4android.permission.CONTROL_PRESETS" />
<queries>
    <provider android:authorities="com.llsl.viper4android.presets" />
</queries>
```

Perform calls on a worker thread. Pass `null` for the extras Bundle.
No shared signing key or root access is required by the client.

## Methods

| Method | Argument (`arg`) | Result Bundle |
| --- | --- | --- |
| `get_presets` | `null` | `presets`: String containing a JSON array |
| `get_state` | `null` | `settingsJson`: String, `deviceId`: String; or `error`: String |
| `apply_preset` | Positive preset ID as a decimal String | `accepted`: Boolean; `error`: String on rejection |

### get_presets

Returns all saved presets, including an empty array if none exist. Each array
entry contains:

- `id`: numeric preset ID (64-bit integer).
- `name`: display name.
- `settingsJson`: a JSON-encoded String containing the stored preset settings.

Use the ID, not the display name, when applying a preset. The settings are
returned as stored; older presets may use an earlier schema.

### get_state

Returns the current configured effect settings in the existing JSON 2.1
format and the active audio output's `deviceId`. The ID identifies a device
profile, not a preset.

ViPER4Android stores effect state rather than an active preset identity.
Clients wishing to highlight a matching preset should compare parsed effect
settings, ignoring root metadata such as `name` and `createdAt`. Legacy or
partial presets may require schema-aware comparison. A raw String comparison
is not sufficient. The returned state is not direct DSP readback.

### apply_preset

Applies a saved preset to the active output's profile using the existing
preset-loading and service paths. External apply requests are serialized.
An accepted result means the selected device profile was saved, not that
the DSP has acknowledged every parameter. Live dispatch depends on the
selected output remaining active. Re-read `get_state` after applying.

State and apply operations require an initialized, running audio service.
API calls do not start a stopped audio service. Preset enumeration does not
require the service to be running.

## Change notifications

Register a `ContentObserver` on the provider URI and re-read the preset list
and current state when notified. Notifications invalidate cached data; they
are not a guaranteed event stream or a mechanism to wake an absent client
process. Re-read on resume as needed.

## Errors

Calls without the granted permission fail with a `SecurityException`.
Unknown methods are rejected. An unavailable live state returns an
`error` field instead of settings. Invalid or unknown preset IDs and
unavailable live state return `accepted = false` with an error message.
Clients should also handle missing providers, null results and IPC failures.
The error text is diagnostic, not a stable machine-readable code.

## Kotlin example

After permission is granted, on a worker thread:

```kotlin
val uri = Uri.parse("content://com.llsl.viper4android.presets")
val resolver = context.contentResolver

val presets = JSONArray(
    requireNotNull(resolver.call(uri, "get_presets", null, null)
        ?.getString("presets"))
)

if (presets.length() > 0) {
    val id = presets.getJSONObject(0).getLong("id")
    // Apply only in response to the user's preset selection.
    val result = resolver.call(uri, "apply_preset", id.toString(), null)
    if (result?.getBoolean("accepted") == true) {
        val state = resolver.call(uri, "get_state", null, null)
        val settingsJson = state?.getString("settingsJson")
        val deviceId = state?.getString("deviceId")
        // Update the client using the returned state, if available.
    }
}
```

This example illustrates the call contract; production clients should handle
the errors above and register/unregister their observer with the appropriate
client lifecycle.
