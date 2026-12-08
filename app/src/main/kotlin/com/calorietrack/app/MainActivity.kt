package com.calorietrack.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.calorietrack.app.data.CalorieAppRepository
import com.calorietrack.app.ui.theme.CalorieTrackTheme

data class SharedFoodPayload(
    val text: String? = null,
    val imageUri: Uri? = null,
    val eventId: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {

    private var pendingSharedPayload by mutableStateOf<SharedFoodPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CalorieAppRepository.instance.init(applicationContext)
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            CalorieTrackTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation(
                        sharedPayload = pendingSharedPayload,
                        onConsumeSharedPayload = { pendingSharedPayload = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val type = intent.type ?: return

        when {
            type == "text/plain" -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    pendingSharedPayload = SharedFoodPayload(text = sharedText)
                }
            }
            type.startsWith("image/") -> {
                val imageUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (imageUri != null) {
                    pendingSharedPayload = SharedFoodPayload(imageUri = imageUri)
                }
            }
        }
    }
}
