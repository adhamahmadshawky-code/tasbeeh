package com.tasbeeh.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val viewModel: TasbeehViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdsManager.initialize(applicationContext)
        setContent {
            TasbeehApp(viewModel)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val state = viewModel.state.value

            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (state.volumeUpEnabled) {
                        viewModel.increment(state.volumeUpCounter)
                        return true
                    }
                }

                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (state.volumeDownEnabled) {
                        viewModel.increment(state.volumeDownCounter)
                        return true
                    }
                }
            }
        }

        return super.dispatchKeyEvent(event)
    }
}
