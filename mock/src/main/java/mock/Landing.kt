package mock

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.provider.ContactsContract.Data
import android.util.Log
import android.widget.TextView

class Landing : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        var name = "?"; var address = "?"
        contentResolver.query(intent.data!!, arrayOf(Data.DISPLAY_NAME, Data.DATA1), null, null, null)?.use {
            if (it.moveToFirst()) { name = it.getString(0); address = it.getString(1) }
        }
        // With a file named "other" in filesDir the dialog asks about a different person.
        val shown = if (java.io.File(filesDir, "other").exists()) "+48 999 888 777"
            else "+" + address.substringBefore('@').chunked(3).joinToString(" ")
        fun call() { Log.i("MOCK", "CALL $packageName $address"); setContentView(TextView(this).apply { text = "Calling: $name"; textSize = 30f }) }
        if (packageName != "com.whatsapp") return call()
        val video = intent.type!!.endsWith("video.call")
        Log.i("MOCK", "DIALOG $shown")
        AlertDialog.Builder(this).setTitle("Połączyć z: $shown?").setMessage(if (video) "Rozpocząć połączenie wideo?" else "Rozpocząć połączenie głosowe?")
            .setPositiveButton(if (video) "Wideorozmowa" else "Rozmowa głos.") { _, _ -> call() }
            .setNegativeButton("Anuluj") { _, _ -> finish() }.show()
    }
}
