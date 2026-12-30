package com.omarcharaf.aikeyboard.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.omarcharaf.aikeyboard.security.SecureKeyStorage

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val secure = SecureKeyStorage(this)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    SettingsScreen(
                        initialGemini = secure.read("gemini").orEmpty(),
                        initialDeepL = secure.read("deepl").orEmpty(),
                        initialModel = prefs.getString("gemini_model", "gemini-2.5-flash") ?: "gemini-2.5-flash",
                        initialTarget = prefs.getString("target_language", "EN") ?: "EN",
                        onSave = { gemini, deepl, model, target ->
                            secure.save("gemini", gemini)
                            secure.save("deepl", deepl)
                            prefs.edit().putString("gemini_model", model).putString("target_language", target).apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    initialGemini: String,
    initialDeepL: String,
    initialModel: String,
    initialTarget: String,
    onSave: (String, String, String, String) -> Unit
) {
    var gemini by remember { mutableStateOf(initialGemini) }
    var deepl by remember { mutableStateOf(initialDeepL) }
    var model by remember { mutableStateOf(initialModel) }
    var target by remember { mutableStateOf(initialTarget) }
    var expanded by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var haptics by remember { mutableStateOf(true) }
    var suggestions by remember { mutableStateOf(true) }
    var autocorrect by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Omar AI Keyboard", style = MaterialTheme.typography.headlineMedium)
        Text("AI services", style = MaterialTheme.typography.titleLarge)
        Text("Your text is sent to the selected provider only after you tap an AI action. API keys are encrypted with Android Keystore.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(gemini, { gemini = it; saved = false }, label = { Text("Gemini API key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(deepl, { deepl = it; saved = false }, label = { Text("DeepL API key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
        OutlinedTextField(model, { model = it.trim(); saved = false }, label = { Text("Gemini model ID") }, supportingText = { Text("Use a model ID enabled for your API key, for example gemini-2.5-flash.") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text("Preferred translation language", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Target: $target", modifier = Modifier.weight(1f))
            TextButton(onClick = { expanded = true }) { Text("Change") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                listOf("EN", "AR", "FR", "ES", "DE", "IT", "PT", "JA", "ZH").forEach { code ->
                    DropdownMenuItem(text = { Text(code) }, onClick = { target = code; expanded = false; saved = false })
                }
            }
        }
        Text("Typing preferences", style = MaterialTheme.typography.titleLarge)
        SettingSwitch("Haptic feedback", haptics) { haptics = it }
        SettingSwitch("Suggestions", suggestions) { suggestions = it }
        SettingSwitch("Autocorrection", autocorrect) { autocorrect = it }
        Button(onClick = { onSave(gemini, deepl, model.ifBlank { "gemini-2.5-flash" }, target); saved = true }, modifier = Modifier.fillMaxWidth()) { Text("Save settings") }
        if (saved) Text("Settings saved.", color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Privacy", style = MaterialTheme.typography.titleLarge)
        Text("Typing stays on-device. AI requests are never sent automatically. Password fields disable AI actions. Clipboard access occurs only when you tap Paste.", style = MaterialTheme.typography.bodyMedium)
        Text("Version 1.0.0 · Build 1", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
