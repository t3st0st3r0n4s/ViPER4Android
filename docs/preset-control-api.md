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
An accepted request means the selected device profile was saved. Live DSP
dispatch is conditional on that output still being active; acceptance is not
DSP readback. Re-read get_state to determine the current configuration.
External apply requests are serialized at the provider boundary.
With the UI absent, apply updates the existing active-device Room profile
and dispatches it through the service; global preference defaults are not
rewritten. With the UI present, its native load operation still persists
preferences and saves the selected device profile.

Register a ContentObserver on the provider URI and re-read on invalidation.
Notifications are hints, not a guaranteed event stream, and do not wake
a client whose process is absent.

## Qualification status

This implementation is not yet a release candidate. The minified release build of
`36f604768ac83b3c5fe77099df1b83f3cd8bff42` passed in [run 46301462291](https://github.com/t3st0st3r0n4s/ViPER4Android/actions/runs/46301462291).
An independently signed client on Galaxy S24 FE (SM-S721B, Android 15)
verified permission denial/grant, preset retrieval, live state/device ID,
JSON 2.1 and invalid/unknown preset rejection in [run 46303721740](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46303721740).
[Run 46303968544](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46303968544)
verified all three saved preset records, schema 2.1, valid apply with a
native UI binding present, matching effect settings and observer invalidation.
The original matching preset was restored and checked. The initial headless
test was blocked by a harness predicate counting MasterTileService bindings.
[Run 46304370015](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46304370015)
confirmed that the no-history launch destroyed MainActivity and removed the
ViperService UI binding while leaving the foreground service running.
[Run 46304421747](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46304421747)
passed headless preset application, observer invalidation, exact effect
settings matching, unchanged device ID, persistence after reopening the UI,
and restoration of the original preset. These tests qualify the application
state contract, not direct DSP parameter readback.
[Run 46305199859](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46305199859)
confirmed native preset changes invalidate a registered external observer while
its process is backgrounded, with a longer observation window. Earlier runs
did not observe delivery within their shorter windows. Native settings matched
the selected preset. That run failed the stopped-service assertion and
could not verify cleanup restoration. [Run 46305565449](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46305565449)
recovered the original preset from pre-change client evidence, verified its
settings, and confirmed persistence after a package process restart.
Package force-stop was not a clean service-only test: the subsequent provider
access coincided with the native START action (run 46305881599).
[Run 46306261299](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46306261299)
isolated a service-only stop while keeping the application process intact.
It verified get_state error, rejection of a valid preset ID with accepted=false,
no active service after either call, and original preset persistence after
normal service restart. A temporary binding with flags=0 can leave an
inactive ServiceRecord (app=null, requested=false, received=false, hasBound=false);
this is not a running service. No implementation change was needed.
[Run 46306561410](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46306561410)
verified Quick Settings master OFF/ON with the native UI binding present,
external preset application in both states, exact effect settings matching,
and retention of the persisted master preference. The original preset and
master state were restored. Master preference was independently checked in
DataStore; this is not direct DSP readback.
[Run 46306967680](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46306967680)
used a separately signed instrumentation client with two concurrent worker
threads and native UI confirmation actions. Three simultaneous external
request pairs and three native/external overlap attempts passed: both
external calls in each pair were accepted, the external call in each
native overlap attempt was accepted, and the resulting state matched
one complete preset. The original preset was restored and verified.
This is a bounded concurrency qualification, not proof of all internal
interleavings, concurrent arbitrary edits, or device changes mid-write.

[Run 46306819120](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46306819120)
found only built-in speaker, earpiece and telephony outputs, with the
speaker active. Subsequent runs [46307555748](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46307555748)
and [46308197811](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46308197811)
verified a real Bluetooth-to-speaker transition, observer invalidation,
and identification of matching saved presets for both profiles.
No preset mutation was reached. The Google speaker does not automatically
reconnect after adapter cycling; the user confirmed this hardware behavior.
A targeted reconnect attempt also did not restore the route (run 46308333214).
The manual three-stage test completed successfully:
- [Stage A, run 46308735279](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46308735279): captured the inactive speaker profile via a read-only Room snapshot, identified the original Bluetooth preset, applied a distinct Bluetooth preset and verified exact settings.
- [Stage B, run 46308833348](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46308833348): after manual disconnect, the speaker device ID and original profile matched the baseline.
- [Stage C, run 46308920496](https://github.com/t3st0st3r0n4s/opi5u-aosp14/actions/runs/46308920496): after manual reconnect, the original Bluetooth device ID and test preset were retained; the original Bluetooth preset was restored and verified.

Stable-route profile isolation and Bluetooth preset persistence with the native
UI alive are qualified. Headless route-transition isolation and device changes
during an in-flight persistence operation remain unqualified. No V4A source
changes were necessary for the three-stage test. The headless path does not write
DataStore; the native UI path still uses both stores.
Observer delivery when the external process is absent belongs to standalone
client qualification. The API deliberately does not start a stopped
audio service; native startup behavior is unchanged.

## Minimality review (2026-11-29)

The clean-upstream [shared preset operation experiment](https://github.com/t3st0st3r0n4s/ViPER4Android/tree/experiment/shared-preset-operation) was rejected by the user: it increased the application diff from +275/-8 to +291/-13 and changed an additional upstream file (EffectPrefs), master-toggle handling and native profile persistence. It was not deployed.

A follow-up source review found that the existing service state-provider reference is deliberately cleared by upstream's Quick Settings master handler. Removing the API's retained reference without changing that behavior would lose access to current UI edits after a master toggle. Removing the native preset loader would instead require a new mechanism to synchronize the editable ViewModel state and its delayed writes/background profile saves. The service's headless operation remains necessary because upstream does not expose a native service preset loader. Replacing temporary Android service binding with a process-global service instance would shorten provider boilerplate but change lifecycle ownership and is not a justified simplification. The existing provider binding is retained.

No further production code change is proposed on the evidence available. Retain the qualified API as the integration baseline, without claiming that the internal implementation is mathematically minimal or that untested race cases are closed. The next development stage is standalone widget extraction; revisit the API only for a demonstrated integration gap or a demonstrably less invasive design. P02 edge-case qualification remains open.
