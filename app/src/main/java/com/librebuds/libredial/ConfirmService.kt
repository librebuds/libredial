package com.librebuds.libredial

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Presses the call button in the WhatsApp dialog. Without a recent tile tap it does not even read the screen. */
class ConfirmService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            if (!Confirm.isArmed(SystemClock.elapsedRealtime())) return
            check()
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onServiceConnected() { running = this }

    override fun onDestroy() {
        if (running === this) running = null
        handler.removeCallbacks(poll)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = check()

    /** Events alone are not enough: they can arrive before the window is readable. */
    private fun watch() { handler.removeCallbacks(poll); handler.post(poll) }

    private fun check() {
        if (!Confirm.isArmed(SystemClock.elapsedRealtime())) return
        val root = rootInActiveWindow ?: return
        if (root.packageName != "com.whatsapp") return
        val positive = button(root, "android:id/button1") ?: return
        val negative = button(root, "android:id/button2") ?: return
        val texts = mutableListOf<String>()
        collect(root, texts)
        val dialog = Dialog(texts, positive.text?.toString(), negative.text?.toString())
        if (Confirm.take(dialog, SystemClock.elapsedRealtime())) {
            val done = positive.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            Log.i("LibreDial", "WhatsApp dialog confirmed: $done")
        }
    }

    override fun onInterrupt() = Unit

    private fun button(root: AccessibilityNodeInfo, id: String) =
        root.findAccessibilityNodeInfosByViewId(id).singleOrNull { it.isVisibleToUser && it.isEnabled && it.isClickable }

    private fun collect(node: AccessibilityNodeInfo, out: MutableList<String>) {
        if (out.size > 40) return
        node.text?.let { out += it.toString() }
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, out) }
    }

    companion object {
        private const val POLL_MS = 100L
        private var running: ConfirmService? = null

        /** Called after arming [Confirm]. */
        fun watch() { running?.watch() }

        fun enabled(context: Context): Boolean {
            val me = ComponentName(context, ConfirmService::class.java)
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
