package com.altas.app

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            AltasScreen(
                onSpeak = { speak(it) },
                onStop = { tts?.stop() }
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

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AltasScreen(onSpeak: (String) -> Unit, onStop: () -> Unit) {
    val messages = remember {
        mutableStateListOf(Message("Hello. I am ALTAS. How can I help you?", false))
    }
    var input by remember { mutableStateOf("") }
    var voiceOn by remember { mutableStateOf(true) }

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
                placeholder = { Text("Message ALTAS...", color = Color.Gray) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Gold,
                    unfocusedTextColor = Gold,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Gold.copy(alpha = 0.5f),
                    cursorColor = Gold
                )
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = {
                    if (input.isNotBlank()) {
                        messages.add(Message(input, true))
                        val text = input.lowercase()
val reply = when {
    "hello" in text || "hi" in text -> "Hello, Rynn. How can I help you?"
    "your name" in text -> "I am ALTAS, your Advanced Life Technology Artificial System."
    "thank" in text -> "You're welcome, Rynn."
    else -> "I heard you, but my AI brain is not connected yet."
}
                        messages.add(Message(reply, false))
                        if (voiceOn) onSpeak(reply)
                        input = ""
                    }
                }) {
                    Text("Go", color = Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
