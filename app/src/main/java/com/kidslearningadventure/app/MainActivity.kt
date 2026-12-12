package com.kidslearningadventure.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kidslearningadventure.app.navigation.AdventureNavHost
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.core.ui.theme.KidsLearningAdventureTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var audioController: AdventureAudioController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KidsLearningAdventureTheme {
                AdventureNavHost()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        audioController.onAppResumed()
    }

    override fun onPause() {
        audioController.onAppPaused()
        super.onPause()
    }
}
