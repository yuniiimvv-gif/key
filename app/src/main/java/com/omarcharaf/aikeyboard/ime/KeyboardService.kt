package com.omarcharaf.aikeyboard.ime

import android.content.ClipData
import android.content.ClipboardManager as AndroidClipboard
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.setPadding
import com.omarcharaf.aikeyboard.ai.AiClients
import com.omarcharaf.aikeyboard.ai.LanguageDetector
import com.omarcharaf.aikeyboard.security.SecureKeyStorage
import com.omarcharaf.aikeyboard.ui.SettingsActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KeyboardService : InputMethodService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val ai = AiClients()
    private lateinit var keys: SecureKeyStorage
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private lateinit var resultBox: TextView
    private lateinit var applyButton: Button
    private var pendingResult: String? = null
    private var currentLanguage = "EN"
    private var shifted = false
    private var symbols = false
    private var busy = false
    private var lastSource = "AUTO"

    override fun onCreate() { super.onCreate(); keys = SecureKeyStorage(this) }

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(6)); setBackgroundColor(backgroundColor()) }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, -2))
        renderKeyboard()
        return root
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        pendingResult = null
        if (::root.isInitialized) renderKeyboard()
    }

    override fun onFinishInput() { pendingResult = null; super.onFinishInput() }
    override fun onDestroy() { serviceScope.cancel(); super.onDestroy() }

    private fun renderKeyboard() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val inputType = currentInputEditorInfo?.inputType ?: 0
        val variation = inputType and android.text.InputType.TYPE_MASK_VARIATION
        val isPassword = variation == android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            inputType == (android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        val toolbar = row()
        listOf("AI", "Translate", "Fix", "😊", "Paste", "⚙").forEach { label ->
            toolbar.addView(keyButton(label, small = true) {
                when (label) {
                    "AI" -> showAiTools(isPassword)
                    "Translate" -> runAi("translate", isPassword)
                    "Fix" -> runAi("grammar", isPassword)
                    "😊" -> showEmoji()
                    "Paste" -> pasteClipboard()
                    "⚙" -> startActivity(Intent(this, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }, weighted())
        }
        content.addView(toolbar)
        status = TextView(this).apply { textSize = 11f; setTextColor(textColor()); setPadding(dp(4), dp(2), dp(4), dp(2)); text = if (isPassword) "AI disabled for password fields" else "Ready · $currentLanguage" }
        content.addView(status)
        resultBox = TextView(this).apply { textSize = 14f; setTextColor(textColor()); setPadding(dp(8)); visibility = View.GONE }
        content.addView(resultBox)
        applyButton = keyButton("Apply", small = true) { applyResult() }
        applyButton.visibility = View.GONE
        content.addView(applyButton)
        if (isPassword) {
            addRows()
            return
        }
        addRows()
    }

    private fun addRows() {
        val layout = when (currentLanguage) {
            "AR" -> listOf("ض ص ث ق ف غ ع ه خ ح ج", "ش س ي ب ل ا ت ن م ك ط", "ئ ء ؤ ر لا ى ة و ز ظ")
            "FR" -> listOf("a z e r t y u i o p", "q s d f g h j k l m", "w x c v b n")
            "DE" -> listOf("q w e r t z u i o p", "a s d f g h j k l", "y x c v b n m")
            "ES" -> listOf("q w e r t y u i o p", "a s d f g h j k l ñ", "z x c v b n m")
            else -> if (symbols) listOf("1 2 3 4 5 6 7 8 9 0", "@ # $ % & - + ( ) /", "* \" ' : ; ! ?") else listOf("q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m")
        }
        layout.forEachIndexed { index, line ->
            val r = row()
            if (index == 2) r.addView(keyButton("⇧", true) { shifted = !shifted; renderKeyboard() }, weighted(1.25f))
            line.split(" ").forEach { char ->
                r.addView(keyButton(if (shifted && currentLanguage != "AR") char.uppercase() else char, true) {
                    val value = if (shifted && currentLanguage != "AR") char.uppercase() else char
                    currentInputConnection?.commitText(value, 1)
                    shifted = false
                }, weighted())
            }
            if (index == 2) r.addView(keyButton("⌫", true) { currentInputConnection?.deleteSurroundingText(1, 0) }, weighted(1.25f))
            content.addView(r)
        }
        val bottom = row()
        bottom.addView(keyButton("?123", true) { symbols = !symbols; renderKeyboard() }, weighted(1.2f))
        bottom.addView(keyButton("🌐", true) { cycleLanguage() }, weighted(1f))
        bottom.addView(keyButton(",", true) { currentInputConnection?.commitText(",", 1) }, weighted(.8f))
        bottom.addView(keyButton("space", true) { currentInputConnection?.commitText(" ", 1) }, weighted(4f))
        bottom.addView(keyButton(".", true) { currentInputConnection?.commitText(".", 1) }, weighted(.8f))
        bottom.addView(keyButton("↵", true) { currentInputConnection?.performEditorAction(currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE) ?: currentInputConnection?.commitText("\n", 1) }, weighted(1.2f))
        content.addView(bottom)
    }

    private fun showAiTools(password: Boolean) {
        if (password) { status.text = "AI is unavailable in password fields."; return }
        val panel = row()
        listOf("Natural", "Shorter", "Longer", "Professional", "Simplify", "Summarize").forEach { op ->
            panel.addView(keyButton(op, true) { runAi(op.lowercase(), false) }, weighted())
        }
        content.addView(panel, 2)
    }

    private fun runAi(operation: String, password: Boolean) {
        if (password) { status.text = "AI is disabled for password fields."; return }
        if (busy) return
        val before = currentInputConnection?.getTextBeforeCursor(5000, 0)?.toString().orEmpty()
        val after = currentInputConnection?.getTextAfterCursor(2000, 0)?.toString().orEmpty()
        val selected = currentInputConnection?.getSelectedText(0)?.toString().orEmpty()
        val original = selected.ifBlank { before }
        if (original.isBlank()) { status.text = "Type or select text first."; return }
        lastSource = LanguageDetector.detect(original)
        busy = true
        pendingResult = null
        resultBox.visibility = View.GONE
        applyButton.visibility = View.GONE
        status.text = "Working…"
        serviceScope.launch {
            try {
                val result = if (operation == "translate") {
                    val target = getSharedPreferences("settings", MODE_PRIVATE).getString("target_language", "EN") ?: "EN"
                    if (lastSource == target || (lastSource == "EN" && target.startsWith("EN"))) throw IllegalStateException("Text is already in the selected target language.")
                    ai.translate(original, keys.read("deepl").orEmpty(), target, lastSource)
                } else {
                    val model = getSharedPreferences("settings", MODE_PRIVATE).getString("gemini_model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
                    ai.gemini(original, keys.read("gemini").orEmpty(), model, operation)
                }
                pendingResult = result
                resultBox.text = result
                resultBox.visibility = View.VISIBLE
                applyButton.visibility = View.VISIBLE
                status.text = "Review the result, then Apply."
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { status.text = e.message ?: "Request failed. Your text was not changed." }
            finally { busy = false }
        }
    }

    private fun applyResult() {
        val result = pendingResult ?: return
        val ic = currentInputConnection ?: return
        ic.beginBatchEdit()
        try {
            val selected = ic.getSelectedText(0)
            if (selected != null) ic.commitText(result, 1)
            else {
                val before = ic.getTextBeforeCursor(5000, 0)?.length ?: 0
                ic.deleteSurroundingText(before, 0)
                ic.commitText(result, 1)
            }
        } finally { ic.endBatchEdit() }
        pendingResult = null
        resultBox.visibility = View.GONE
        applyButton.visibility = View.GONE
        status.text = "Applied."
    }

    private fun showEmoji() {
        val r = row()
        listOf("😀", "😂", "🥲", "❤️", "👍", "😭", "✨", "🔥", "🙏", "😊").forEach { emoji ->
            r.addView(keyButton(emoji, true) { currentInputConnection?.commitText(emoji, 1) }, weighted())
        }
        content.addView(r, 2)
    }

    private fun pasteClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as AndroidClipboard
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (text.isNullOrEmpty()) status.text = "Clipboard is empty." else currentInputConnection?.commitText(text, 1)
    }

    private fun cycleLanguage() {
        val languages = listOf("EN", "AR", "FR", "ES", "DE")
        currentLanguage = languages[(languages.indexOf(currentLanguage) + 1) % languages.size]
        symbols = false
        renderKeyboard()
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(2)) }
    private fun weighted(weight: Float = 1f) = LinearLayout.LayoutParams(0, dp(43), weight).apply { setMargins(dp(2), dp(1), dp(2), dp(1)) }
    private fun keyButton(label: String, small: Boolean = false, action: () -> Unit) = Button(this).apply {
        text = label; textSize = if (small) 11f else 17f; isAllCaps = false; minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(2)); setTextColor(textColor()); setBackgroundColor(if (label in listOf("⇧", "⌫", "↵", "?123", "🌐", "AI", "Translate", "Fix", "⚙")) specialColor() else keyColor())
        setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); action() }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun backgroundColor() = if (isDark()) Color.rgb(25, 27, 31) else Color.rgb(225, 228, 234)
    private fun keyColor() = if (isDark()) Color.rgb(55, 59, 66) else Color.WHITE
    private fun specialColor() = if (isDark()) Color.rgb(75, 82, 96) else Color.rgb(190, 202, 220)
    private fun textColor() = if (isDark()) Color.WHITE else Color.rgb(25, 28, 33)
    private fun isDark() = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
}
