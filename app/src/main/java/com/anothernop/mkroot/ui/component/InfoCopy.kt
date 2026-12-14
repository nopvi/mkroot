package com.anothernop.mkroot.ui.component

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, context.getString(com.anothernop.mkroot.R.string.copied_label, label), Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun Modifier.copyableInfo(label: String, value: String): Modifier {
    val context = LocalContext.current
    return this.pointerInput(label, value) {
        detectTapGestures(onLongPress = { copyToClipboard(context, label, value) })
    }
}
