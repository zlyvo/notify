package com.zlyvo.notify.notify

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

class CopyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(EXTRA_TEXT) ?: return
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Webhook payload", text))
        Toast.makeText(context, "Payload copied", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val ACTION_COPY = "com.zlyvo.notify.action.COPY"
        const val EXTRA_TEXT = "text"
    }
}
