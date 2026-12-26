package com.librebuds.libredial

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.ContactsContract.Data
import android.widget.Toast

/** Invisible screen: turns a tile tap into a call and disappears at once. */
class CallActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) start()
        finish()
    }

    private fun start() {
        val method = intent.getStringExtra(METHOD)?.let { n -> Method.entries.find { it.name == n } } ?: return
        val address = intent.getStringExtra(ADDRESS) ?: return
        val name = intent.getStringExtra(NAME).orEmpty()
        val now = SystemClock.elapsedRealtime()
        if (now - lastStart < DOUBLE_TAP_MS) return
        lastStart = now
        try {
            val call = if (method.mime == null) {
                Intent(Intent.ACTION_CALL, Uri.fromParts("tel", address, null))
            } else {
                val lookup = intent.data ?: return
                val row = RowMatcher.pick(Contacts.rows(this, lookup, method), address)
                    ?: return say(getString(R.string.no_row, name, getString(method.label)))
                if (method.pkg == "com.whatsapp") {
                    Confirm.arm(Contacts.name(this, lookup) ?: name, row.address, now)
                    ConfirmService.watch()
                }
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, row.id), method.mime)
                    .setPackage(method.pkg)
            }
            // Separate task, so LibreDial does not stay below the WhatsApp or Signal screen after the call.
            startActivity(call.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            say(getString(R.string.not_installed, getString(method.label)))
        } catch (_: SecurityException) {
            say(getString(R.string.no_permission))
        }
    }

    private fun say(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    companion object {
        private const val DOUBLE_TAP_MS = 1500L
        private var lastStart = -DOUBLE_TAP_MS
        const val METHOD = "method"
        const val ADDRESS = "address"
        const val NAME = "name"
    }
}
