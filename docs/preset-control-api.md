# External preset control API

Request the runtime permission `com.llsl.viper4android.permission.CONTROL_PRESETS` from a visible Android activity. Install ViPER4Android first. Separate signing certificates are supported. The provider enforces the permission on every call.

Use `ContentResolver.call()` on `content://com.llsl.viper4android.presets` off the main thread.

| Method | Argument | Bundle result |
| --- | --- | --- |
| `get_presets` | null | `presets`: JSON array of objects containing `id` (Long), `name` and `settingsJson` (existing preset JSON). |
| `get_state` | null | `settingsJson`: current effect settings in the existing preset format; `deviceId`: active audio device ID. |
| `apply_preset` | Decimal preset ID | `accepted`: Boolean; `error`: optional String. |

An accepted apply request is asynchronous, not confirmation that the DSP has processed it. Android may deny starting a foreground service from the background; clients must handle a rejected request. Apply only in response to a user action. Observe the provider URI for invalidation and re-read state and presets. Clients manage notification delivery, matching, presentation and refresh themselves.

The API uses existing preset JSON 2.1 serialization, which excludes global master enable and device identity. It does not introduce another preset format or database, or determine which preset is active.
