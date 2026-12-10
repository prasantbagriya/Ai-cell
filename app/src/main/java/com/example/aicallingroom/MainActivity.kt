package com.example.aicallingroom

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import android.content.Context
import android.net.Uri
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.os.Build
import android.speech.tts.TextToSpeech
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var numberInput: EditText
    private lateinit var examplesInput: EditText
    private var tts: TextToSpeech? = null
    private val requestCode = 410

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        fun add(view: android.view.View) {
            root.addView(view, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 18 })
        }

        add(TextView(this).apply {
            text = "AI Calling Room"
            textSize = 26f
        })
        add(TextView(this).apply {
            text = "Local-first Android prototype • cellular AI audio bridge is not available through standard Android APIs."
            textSize = 14f
        })
        status = TextView(this).apply { textSize = 14f }
        add(status)

        add(Button(this).apply {
            text = "Check SIMs and call accounts"
            setOnClickListener { inspectSubscriptions() }
        })

        numberInput = EditText(this).apply {
            hint = "Phone number for a user-initiated test call"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        add(numberInput)
        add(Button(this).apply {
            text = "Request test call using matched SIM 2"
            setOnClickListener { requestTestCall() }
        })

        examplesInput = EditText(this).apply {
            hint = "Your example conversation / preferred reply style"
            minLines = 3
            gravity = android.view.Gravity.TOP
        }
        add(examplesInput)
        add(Button(this).apply {
            text = "Save example locally"
            setOnClickListener { saveExample() }
        })
        add(Button(this).apply {
            text = "Generate a local sample reply"
            setOnClickListener {
                val reply = LocalReplyEngine.reply(examplesInput.text.toString())
                status.text = "Local placeholder reply: $reply"
                tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "local-reply")
            }
        })
        add(Button(this).apply {
            text = "Listen using on-device speech recognition"
            setOnClickListener { listenOnDevice() }
        })

        setContentView(root)
        inspectSubscriptions()
    }

    private fun inspectSubscriptions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_PHONE_STATE), requestCode)
            status.text = "Phone-state permission is needed to inspect active subscriptions."
            return
        }
        try {
            val subManager = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
            val subs = subManager.activeSubscriptionInfoList.orEmpty()
            val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val accounts = telecom.callCapablePhoneAccounts.orEmpty()
            val lines = mutableListOf("Active subscriptions:")
            subs.forEachIndexed { index, sub ->
                lines.add("SIM ${index + 1}: ${sub.displayName} • subscriptionId=${sub.subscriptionId} • slot=${sub.simSlotIndex}")
            }
            lines.add("Call-capable phone accounts:")
            accounts.forEach { lines.add("• ${it.id}") }
            lines.add("SIM/account matching is device-specific; no match is assumed.")
            status.text = lines.joinToString("\n")
        } catch (e: SecurityException) {
            status.text = "Android denied SIM information: ${e.message}"
        } catch (e: Exception) {
            status.text = "Could not inspect SIMs: ${e.message}"
        }
    }

    private fun requestTestCall() {
        val number = numberInput.text.toString().trim()
        if (number.isBlank()) {
            Toast.makeText(this, "Enter a phone number first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.CALL_PHONE),
                requestCode
            )
            return
        }
        try {
            val subs = (getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager)
                .activeSubscriptionInfoList.orEmpty()
            val sim2 = subs.firstOrNull { it.simSlotIndex == 1 }
                ?: run {
                    status.text = "SIM 2 was not found. Insert/enable SIM 2 and retry."
                    return
                }
            val telecom = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val matched = telecom.callCapablePhoneAccounts.orEmpty()
                .firstOrNull { it.id == sim2.subscriptionId.toString() }
            if (matched == null) {
                status.text = "No safe SIM 2 ↔ phone-account match was found. Call not placed. Account IDs vary by device/OEM."
                return
            }
            val extras = Bundle().apply {
                putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, matched)
            }
            telecom.placeCall(Uri.fromParts("tel", number, null), extras)
            status.text = "Call request sent to Android using the best-effort SIM 2 account match. Confirm the selected SIM in the system dialer."
        } catch (e: Exception) {
            status.text = "Call request failed: ${e.message}"
        }
    }


    private fun listenOnDevice() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), requestCode + 1)
            return
        }
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            status.text = "This phone reports no Android on-device recognizer. No cloud fallback will be used."
            return
        }
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening locally…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Processing on device…" }
            override fun onError(error: Int) {
                status.text = "On-device speech recognition error: " + error
                recognizer.destroy()
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                examplesInput.setText(spoken.orEmpty())
                status.text = "Recognized locally: " + (spoken ?: "No speech detected")
                recognizer.destroy()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        status.text = "Starting on-device Hindi recognition…"
        recognizer.startListening(intent)
    }

    private fun saveExample() {
        val example = examplesInput.text.toString().trim()
        if (example.isEmpty()) {
            Toast.makeText(this, "Enter an example first.", Toast.LENGTH_SHORT).show()
            return
        }
        val prefs = getSharedPreferences("local_training_examples", MODE_PRIVATE)
        val old = prefs.getString("examples", "").orEmpty()
        prefs.edit().putString("examples", listOf(old, example).filter { it.isNotBlank() }.joinToString("\n---\n")).apply()
        Toast.makeText(this, "Example saved on this device.", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode) inspectSubscriptions()
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

private object LocalReplyEngine {
    fun reply(example: String): String {
        if (example.isBlank()) return "Namaste. Main ek AI assistant hoon. Aap kis baare mein baat karna chahenge?"
        val cleaned = example.replace(Regex("\\s+"), " ").take(180)
        return "Aapke diye hue example ke style ko dhyan mein rakhte hue: $cleaned"
    }
}
