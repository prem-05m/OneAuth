package com.oneauth.app.util

import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object ClipboardHelper {
    @Suppress("DEPRECATION")
    @OptIn(DelicateCoroutinesApi::class)
    fun copyAndAutoClear(
        clipboardManager: ClipboardManager,
        text: String,
        autoClearEnabled: Boolean,
        delaySeconds: Int
    ) {
        clipboardManager.setText(AnnotatedString(text))
        if (autoClearEnabled && delaySeconds > 0) {
            GlobalScope.launch {
                delay(delaySeconds * 1000L)
                if (clipboardManager.getText()?.text == text) {
                    clipboardManager.setText(AnnotatedString(""))
                }
            }
        }
    }
}
