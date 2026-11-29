package dev.hoboware.boopbox

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Box(Modifier.fillMaxSize().background(Color(0xFFF6E7D2))) }
        tts = TextToSpeech(this) { status ->
            val engine = tts ?: return@TextToSpeech
            Log.i("boopboxTTS", "init=$status engine=${engine.defaultEngine}")
            engine.voices.orEmpty()
                .filter { it.locale.language in setOf("en", "ro", "nl") }
                .forEach { Log.i("boopboxTTS", "voice=${it.name} net=${it.isNetworkConnectionRequired} features=${it.features}") }
            Log.i("boopboxTTS", "en-US=${engine.isLanguageAvailable(Locale.US)}")
            engine.speak("One, two, three", TextToSpeech.QUEUE_FLUSH, null, "probe")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
