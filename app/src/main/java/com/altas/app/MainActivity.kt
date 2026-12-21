package com.altas.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

val Gold = Color(0xFFD4AF37)
val Black = Color(0xFF0A0A0A)
val DarkGray = Color(0xFF1A1A1A)

data class Message(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private var pendingStart: (() -> Unit)? = null

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) pendingStart?.invoke()
            pendingStart = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            AltasScreen(
                onSpeak = { speak(it) },
                onStop = { tts?.stop() },
                onListen = { onHeard, onState, onFail ->
                    startListening(onHeard, onState, onFail)
                }
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setPitch(1.15f)
            tts?.setSpeechRate(0.95f)
            ttsReady = true
        }
    }

    private fun speak(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "altas")
        }
    }

    private fun startListening(
        onHeard: (String) -> Unit,
        onState: (Boolean) -> Unit,
        onFail: () -> Unit
    ) {
        val start = { beginListening(onHeard, onState, onFail) }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            start()
        } else {
            pendingStart = start
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun beginListening(
        onHeard: (String) -> Unit,
        onState: (Boolean) -> Unit,
        onFail: () -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onFail()
            return
        }
        tts?.stop()
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { onState(true) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { onState(false) }
            override fun onError(error: Int) {
    onState(false)
    android.widget.Toast.makeText(
        this@MainActivity,
        "Mic error code: $error",
        android.widget.Toast.LENGTH_LONG
    ).show()
    onFail()
            }
            override fun onResults(results: Bundle?) {
                onState(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!text.isNullOrBlank()) onHeard(text) else onFail()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        }
        recognizer?.startListening(intent)
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AltasScreen(
    onSpeak: (String) -> Unit,
    onStop: () -> Unit,
    onListen: ((String) -> Unit, (Boolean) -> Unit, () -> Unit) -> Unit
) {
    val messages = remember {
        mutableStateListOf(Message("Hello. I am ALTAS. How can I help you?", false))
    }
    var input by remember { mutableStateOf("") }
    var voiceOn by remember { mutableStateOf(true) }
    var listening by remember { mutableStateOf(false) }

    fun send(text: String) {
        messages.add(Message(text, true))
        val lower = text.lowercase()
        val words = lower.split(Regex("[^a-z]+"))
        val reply = when {
            "hello" in words || "hi" in words -> "Hello, Rynn. How can I help you?"
            "your name" in lower -> "I am ALTAS, your Advanced Life Technology Artificial System."
            "thank" in lower -> "You're welcome, Rynn."
            else -> "I heard you, but my AI brain is not connected yet."
        }
        messages.add(Message(reply, false))
        if (voiceOn) onSpeak(reply)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "ALTAS",
                color = Gold,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            TextButton(
                onClick = {
                    voiceOn = !voiceOn
                    if (!voiceOn) onStop()
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text(
                    text = if (voiceOn) "Voice: ON" else "Voice: OFF",
                    color = Gold,
                    fontSize = 12.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement =
                        if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (msg.fromUser) Gold else DarkGray,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.fromUser) Black else Gold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        if (listening) "Listening..." else "Message ALTAS...",
                        color = Color.Gray
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Gold,
                    unfocusedTextColor = Gold,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Gold.copy(alpha = 0.5f),
                    cursorColor = Gold
                )
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (listening) Gold else Gold.copy(alpha = 0.3f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = {
                    onListen(
                        { heard -> send(heard) },
                        { state -> listening = state },
                        {
                            messages.add(
                                Message("I could not hear that. Please try again.", false)
                            )
                        }
                    )
                }) {
                    Text(
                        if (listening) "..." else "Mic",
                        color = if (listening) Black else Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = {
                    if (input.isNotBlank()) {
                        send(input)
                        input = ""
                    }
                }) {
                    Text("Go", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
