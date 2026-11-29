#!/usr/bin/env bash
set -euo pipefail
out="$PWD/api-test-client"
mkdir -p "$out/src/com/llsl/viper4android/apitest" "$out/classes" "$out/dex"
sdk="${ANDROID_HOME:?}"
bt="$sdk/build-tools/37.0.0"
jar="$sdk/platforms/android-37.2/android.jar"
test -f "$jar"
cat > "$out/AndroidManifest.xml" <<'EOF'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.llsl.viper4android.apitest">
    <uses-sdk android:minSdkVersion="28" android:targetSdkVersion="35" />
    <uses-permission android:name="com.llsl.viper4android.permission.CONTROL_PRESETS" />
    <queries><provider android:authorities="com.llsl.viper4android.presets" /></queries>
    <application android:label="V4A API test" android:theme="@android:style/Theme.Material.Light.NoActionBar">
        <activity android:name=".ProbeActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF
cat > "$out/src/com/llsl/viper4android/apitest/ProbeActivity.java" <<'EOF'
package com.llsl.viper4android.apitest;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

public final class ProbeActivity extends Activity {
    private static final String PERMISSION = "com.llsl.viper4android.permission.CONTROL_PRESETS";
    private static final Uri URI = Uri.parse("content://com.llsl.viper4android.presets");
    private static final String TAG = "V4A_API_TEST";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<Long> ids = new ArrayList<>();
    private TextView results;
    private Spinner presets;
    private boolean observing;
    private final ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange, Uri uri) {
            log("INVALIDATED " + uri);
            call("get_state", null);
        }
    };

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(24, 48, 24, 24);
        button(panel, "Request permission", () -> requestPermissions(new String[]{PERMISSION}, 1));
        button(panel, "Get presets", () -> call("get_presets", null));
        presets = new Spinner(this);
        panel.addView(presets);
        button(panel, "Apply selected preset", () -> {
            int i = presets.getSelectedItemPosition();
            if (i >= 0 && i < ids.size()) call("apply_preset", Long.toString(ids.get(i)));
        });
        button(panel, "Get state", () -> call("get_state", null));
        button(panel, "Apply invalid ID", () -> call("apply_preset", "-1"));
        button(panel, "Apply unknown ID", () -> call("apply_preset", Long.toString(Long.MAX_VALUE)));
        button(panel, "Observe changes", () -> {
            if (observing) return;
            try {
                getContentResolver().registerContentObserver(URI, true, observer);
                observing = true;
                log("Observer registered");
            } catch (Exception e) { log(e.toString()); }
        });
        results = new TextView(this);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(results);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(panel);
        log("Permission granted: " + (checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED));
    }

    private void button(LinearLayout panel, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        panel.addView(b);
    }

    private void log(String value) {
        Log.i(TAG, value);
        runOnUiThread(() -> results.append(value + "\n\n"));
    }

    private void call(String method, String arg) {
        worker.execute(() -> {
            try {
                Bundle result = getContentResolver().call(URI, method, arg, null);
                if (result == null) { log(method + ": null result"); return; }
                JSONObject json = new JSONObject();
                for (String key : result.keySet()) json.put(key, result.get(key));
                log(method + "(" + arg + "): " + json);
                if ("get_presets".equals(method) && result.containsKey("presets")) {
                    JSONArray rows = new JSONArray(result.getString("presets"));
                    List<Long> loadedIds = new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (int i = 0; i < rows.length(); i++) {
                        JSONObject row = rows.getJSONObject(i);
                        loadedIds.add(row.getLong("id"));
                        names.add(row.getString("name"));
                    }
                    runOnUiThread(() -> {
                        ids.clear(); ids.addAll(loadedIds);
                        presets.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
                    });
                }
            } catch (Exception e) { log(method + ": " + e); }
        });
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        log("Permission granted: " + (checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED));
    }

    @Override protected void onDestroy() {
        if (observing) getContentResolver().unregisterContentObserver(observer);
        worker.shutdownNow();
        super.onDestroy();
    }
}
EOF
javac --release 8 -cp "$jar" -d "$out/classes" "$out/src/com/llsl/viper4android/apitest/ProbeActivity.java"
"$bt/d8" --lib "$jar" --min-api 28 --output "$out/dex" $(find "$out/classes" -name '*.class')
"$bt/aapt2" link -I "$jar" --manifest "$out/AndroidManifest.xml" -o "$out/unsigned.apk"
(cd "$out/dex"; zip -q -j "$out/unsigned.apk" classes.dex)
"$bt/zipalign" -f 4 "$out/unsigned.apk" "$out/aligned.apk"
keytool -genkeypair -keystore "$out/client.jks" -storepass android -keypass android -alias api-client -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=V4A API qualification client" >/dev/null 2>&1
"$bt/apksigner" sign --ks "$out/client.jks" --ks-pass pass:android --key-pass pass:android --out "$out/api-client.apk" "$out/aligned.apk"
"$bt/apksigner" verify --print-certs "$out/api-client.apk"
