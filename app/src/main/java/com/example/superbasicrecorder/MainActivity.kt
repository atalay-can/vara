package com.example.superbasicrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private val MIC_PERMISSION = Manifest.permission.RECORD_AUDIO
    private val REQ_CODE = 100

    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnBeep: Button
    private lateinit var txtOut: TextView

    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var recognizerIntent: Intent
    private val transcript = StringBuilder()
    private var isRecording = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ensureMicPermission()

        // Connect UI elements
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnBeep = findViewById(R.id.btnBeep)
        txtOut = findViewById(R.id.txtOut)

        // Initialize SpeechRecognizer
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                Log.d("SR", "Error: $error")
                // Relaunch next chunk if still recording
                if (isRecording) listenChunk()
            }

            override fun onResults(results: Bundle) {
                val matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcript.append(matches[0]).append(" ")
                    runOnUiThread { txtOut.text = transcript.toString() }
                }
                if (isRecording) listenChunk()
            }

            override fun onPartialResults(partialResults: Bundle) {
                val matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    runOnUiThread { txtOut.text = transcript.toString() + matches[0] }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        // Prepare recognizer intent
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
        }

        // Start button
        btnStart.setOnClickListener {
            if (!isRecording) {
                isRecording = true
                listenChunk()
            }
        }

        // Stop button
        btnStop.setOnClickListener {
            isRecording = false
        }

        // Beep button
        btnBeep.setOnClickListener { beepBeep() }

        // Keeps edge insets stuff
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun listenChunk() {
        if (!isRecording) return
        speechRecognizer.startListening(recognizerIntent)
        Log.d("SR", "Chunk listening started")
    }

    private fun beepBeep() {
        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tg.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
        Handler(Looper.getMainLooper()).postDelayed({
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
        }, 300)
    }

    private fun ensureMicPermission() {
        if (checkSelfPermission(MIC_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(MIC_PERMISSION), REQ_CODE)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQ_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Mic permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Mic permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer.destroy()
    }
}

