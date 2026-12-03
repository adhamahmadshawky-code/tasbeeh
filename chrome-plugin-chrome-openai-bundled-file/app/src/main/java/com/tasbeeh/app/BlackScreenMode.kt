package com.tasbeeh.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** A window-local, reversible dark overlay. It never changes system brightness. */
@Composable
fun BlackScreenMode(onExit: () -> Unit) {
    val activity = LocalContext.current.findActivity()
    var visible by remember { mutableStateOf(true) }
    var exitRequested by remember { mutableStateOf(false) }
    DisposableEffect(activity) {
        val window = activity?.window
        val previousBrightness = window?.attributes?.screenBrightness
        window?.let {
            val attributes = it.attributes
            attributes.screenBrightness = 0f
            it.attributes = attributes
        }
        onDispose {
            if (previousBrightness != null) {
                window?.let {
                    val attributes = it.attributes
                    attributes.screenBrightness = previousBrightness
                    it.attributes = attributes
                }
            }
        }
    }

    LaunchedEffect(exitRequested) {
        if (exitRequested) {
            delay(150)
            onExit()
        }
    }
    val requestExit = {
        if (!exitRequested) {
            exitRequested = true
            visible = false
        }
    }
    BackHandler(onBack = requestExit)
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = requestExit))
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
