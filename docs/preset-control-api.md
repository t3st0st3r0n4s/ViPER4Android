# External preset control API (development draft)

Authority: `content://com.llsl.viper4android.presets`.
Clients must request and receive the dangerous permission
`com.llsl.viper4android.permission.CONTROL_PRESETS`.
Use `ContentResolver.call()` from a worker thread.

| Method | Argument | Bundle result |
| --- | --- | --- |
| get_presets | null | presets: JSON array containing id, name and settingsJson |
| get_state | null | settingsJson and deviceId, or error |
| apply_preset | Decimal preset ID | accepted: Boolean; error on rejection |

The existing preset JSON 2.1 format is used. Preset matching and presentation
are external client responsibilities. API calls do not start the audio
service. State and apply operations require an initialized running service.
An accepted request means application-level dispatch, not DSP readback.

Register a ContentObserver on the provider URI and re-read on invalidation.
Notifications are hints, not a guaranteed event stream, and do not wake
a client whose process is absent.

## Qualification status

This implementation is not yet a release candidate. Build and device tests
are pending. In particular, overlapping applies, device transitions during
persistence, ViewModel lifecycle transitions, quick-settings master toggles
and observer delivery must be checked. A rejected application during a
device transition is not currently guaranteed to leave persistence unchanged.
