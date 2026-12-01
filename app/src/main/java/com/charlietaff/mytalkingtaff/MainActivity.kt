package com.charlietaff.mytalkingtaff

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.charlietaff.mytalkingtaff.ui.theme.TaffTheme

class MainActivity : ComponentActivity() {
    private val vm: TaffViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TaffTheme {
                TaffApp(vm)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onForeground(true)
    }

    override fun onStop() {
        // Mic, TTS and meter decay pause in the background; the ViewModel releases
        // TextToSpeech, SoundPool and the recorder in onCleared().
        vm.onForeground(false)
        super.onStop()
    }
}
