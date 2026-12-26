package com.librebuds.libredial

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts as C
import android.provider.ContactsContract.Data

object Contacts {
    /** Current contact name; the tile may hold an old one. */
    fun name(context: Context, lookupUri: Uri): String? =
        C.lookupContact(context.contentResolver, lookupUri)?.let { uri ->
            context.contentResolver.query(uri, arrayOf(C.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }

    /** Rows of one method for a contact. The lookup key survives merges and syncs, row ids do not. */
    fun rows(context: Context, lookupUri: Uri, method: Method): List<Row> {
        val contact = C.lookupContact(context.contentResolver, lookupUri) ?: return emptyList()
        val id = contact.lastPathSegment ?: return emptyList()
        val out = mutableListOf<Row>()
        context.contentResolver.query(
            Data.CONTENT_URI, arrayOf(Data._ID, Data.DATA1),
            "${Data.CONTACT_ID}=? AND ${Data.MIMETYPE}=?",
            arrayOf(id, method.mime ?: Phone.CONTENT_ITEM_TYPE), null,
        )?.use { while (it.moveToNext()) it.getString(1)?.let { a -> out += Row(it.getLong(0), a) } }
        return out
    }
}
