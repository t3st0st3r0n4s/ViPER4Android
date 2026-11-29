package com.llsl.viperwidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.llsl.viperwidget.api.PresetApi
import com.llsl.viperwidget.ui.theme.ViperTheme
import com.llsl.viperwidget.widget.PresetWidgetProvider

class WidgetActivity : ComponentActivity() {
    private var granted by mutableStateOf(false)
    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        if (it) PresetWidgetProvider.refreshAll(this)
    }

    override fun onResume() {
        super.onResume()
        granted = PresetApi.hasPermission(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        granted = PresetApi.hasPermission(this)
        setContent {
            ViperTheme {
                Scaffold { padding ->
                    Column(Modifier.padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("ViPER preset widget", style = MaterialTheme.typography.headlineSmall)
                        Text("Add the widget from your home screen's widget picker.")
                        if (!granted) {
                            Text("Grant preset control permission to connect to ViPER4Android.")
                            Button(onClick = { requestPermission.launch(PresetApi.PERMISSION) }) { Text("Grant permission") }
                        } else {
                            Text("Preset control permission granted.")
                            Button(onClick = { PresetWidgetProvider.refreshAll(this) }) { Text("Refresh widgets") }
                        }
                    }
                }
            }
        }
    }
}
