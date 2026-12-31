package com.raksha.ai

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var tts: TextToSpeech
    private var biometricPassed = false
    private val voiceRequest = 101
    private val bg = Color.rgb(8, 14, 27)
    private val panel = Color.rgb(23, 34, 56)
    private val cyan = Color.rgb(0, 229, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        tts = TextToSpeech(this, this)
        showBiometricGate()
    }

    private fun showBiometricGate() {
        val manager = androidx.biometric.BiometricManager.from(this)
        val authenticators = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
            biometricPassed = true
            buildUi()
            return
        }
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    biometricPassed = true
                    buildUi()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    statusToast("Authentication required: $errString")
                    finish()
                }
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock RAKSHA AI")
            .setSubtitle("Authenticate to open the private assistant")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 40)
            setBackgroundColor(bg)
        }
        layout.addView(TextView(this).apply {
            text = "🛡 RAKSHA AI"; textSize = 29f; gravity = Gravity.CENTER
            setTextColor(cyan); setTypeface(null, android.graphics.Typeface.BOLD)
        })
        layout.addView(TextView(this).apply {
            text = "Hindi Assistant  •  Scam & Privacy Shield"
            textSize = 14f; gravity = Gravity.CENTER; setTextColor(Color.LTGRAY)
            setPadding(0, 12, 0, 28)
        })
        input = EditText(this).apply {
            hint = "Command, URL, email ya message paste karein…"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setBackgroundColor(panel); setPadding(20, 18, 20, 18)
            minLines = 3; gravity = Gravity.TOP; isSaveEnabled = false
        }
        layout.addView(input, LinearParams(-1, -2))
        addButton(layout, "🎙 Hindi Voice Assistant") { startVoice() }
        addButton(layout, "⚡ Run Command") { processCommand(input.text.toString()) }
        addButton(layout, "🔎 Internet Search") { search(input.text.toString()) }
        addButton(layout, "🛡 Scan Email / Message") { scan(input.text.toString()) }
        addButton(layout, "🔗 Check Suspicious URL") { scanUrl(input.text.toString()) }
        addButton(layout, "📞 Call a Number") { dialNumber(input.text.toString()) }
        addButton(layout, "🟢 WhatsApp Chat") { whatsapp(input.text.toString()) }
        addButton(layout, "🔐 Re-authenticate") { showBiometricGate() }
        addButton(layout, "🧹 Clear Private Data") {
            input.text.clear(); status.text = "Screen cleared. Nothing is stored by this app."
        }
        status = TextView(this).apply {
            text = "Raksha AI ready. Aapki privacy ke liye input device par hi process hota hai."
            textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.rgb(0, 230, 118))
            setPadding(8, 32, 8, 12)
        }
        layout.addView(status)
        scroll.addView(layout)
        setContentView(scroll)
    }

    private fun LinearParams(w: Int, h: Int) = LinearLayout.LayoutParams(w, h)

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label; isAllCaps = false; textSize = 15f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(38, 63, 98)); setOnClickListener { action() }
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 }
        parent.addView(button, lp)
    }

    private fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Apni command boliye")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { startActivityForResult(intent, voiceRequest) }
        catch (_: Exception) { say("Voice recognition is not available on this device.") }
    }

    @Deprecated("Legacy activity result API retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == voiceRequest && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            input.setText(spoken)
            processCommand(spoken)
        }
    }

    private fun processCommand(raw: String) {
        val command = raw.trim()
        if (command.isBlank()) { say("कृपया पहले कोई कमांड बोलें या लिखें।"); return }
        val lower = command.lowercase(Locale.ROOT)
        when {
            lower == "youtube kholo" || lower == "यूट्यूब खोलो" -> openWeb("https://www.youtube.com/")
            lower == "google kholo" || lower == "गूगल खोलो" -> openWeb("https://www.google.com/")
            lower == "gmail kholo" || lower == "जीमेल खोलो" -> openWeb("https://mail.google.com/")
            lower.startsWith("search ") -> search(command.substringAfter(" ", ""))
            lower.endsWith(" सर्च करो") -> search(command.removeSuffix(" सर्च करो"))
            lower.startsWith("call ") || lower.startsWith("कॉल ") -> {
                val number = command.substringAfter(" ").trim()
                dialNumber(number)
            }
            else -> say("कमांड समझ नहीं आई। Google खोलो, YouTube खोलो या सर्च करो बोलें।")
        }
    }

    private fun search(query: String) {
        if (query.isBlank()) { say("Search ke liye text likhein."); return }
        if (query.length > 500) { say("Text bahut lamba hai. Private information search na karein."); return }
        AlertDialog.Builder(this).setTitle("Internet search?")
            .setMessage("Yeh query Google ko bheji jayegi:\n\n$query")
            .setPositiveButton("Search") { _, _ -> openWeb("https://www.google.com/search?q=" + Uri.encode(query)) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun dialNumber(raw: String) {
        val number = raw.filter { it.isDigit() || it == '+' }
        if (!Regex("""^\+?[0-9]{7,15}$""").matches(number)) {
            say("Valid phone number likhein. Contact name lookup abhi supported nahi hai."); return
        }
        AlertDialog.Builder(this).setTitle("Call confirmation")
            .setMessage("$number par phone dialer khulega. Call karne se pehle number check karein.")
            .setPositiveButton("Open dialer") { _, _ ->
                try { startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))) }
                catch (_: Exception) { say("Phone dialer open nahi hua.") }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun whatsapp(raw: String) {
        val number = raw.filter { it.isDigit() }
        if (!Regex("""^[1-9][0-9]{7,14}$""").matches(number)) {
            say("WhatsApp ke liye country code ke saath number likhein, jaise 919876543210."); return
        }
        val uri = Uri.parse("https://wa.me/$number")
        try { startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp")) }
        catch (_: Exception) {
            try { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            catch (_: Exception) { say("WhatsApp ya browser available nahi hai.") }
        }
    }

    private fun scan(text: String) {
        if (text.isBlank()) { say("Pehle email ya message paste karein."); return }
        val report = ScamDetector.scan(text)
        status.setTextColor(if (report.score >= 60) Color.RED else if (report.score >= 25) Color.YELLOW else cyan)
        status.text = "Risk: ${report.level} (${report.score}/100)\n${report.reasons.joinToString("\n")}\n\n${report.advice}"
        say("Scan complete. Risk ${report.level}.")
    }

    private fun scanUrl(raw: String) {
        val candidate = Regex("""https?://[^\s]+""", RegexOption.IGNORE_CASE).find(raw)?.value ?: raw.trim()
        val report = ScamDetector.scanUrl(candidate)
        status.setTextColor(if (report.score >= 50) Color.RED else cyan)
        status.text = "URL risk: ${report.level} (${report.score}/100)\n${report.reasons.joinToString("\n")}\n\n${report.advice}"
        say("URL check complete. Risk ${report.level}.")
    }

    private fun openWeb(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { say("Browser available nahi hai.") }
    }

    private fun say(message: String) {
        status.text = message
        if (::tts.isInitialized) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "raksha_speech")
    }
    private fun statusToast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts.language = Locale("hi", "IN")
    }
    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
