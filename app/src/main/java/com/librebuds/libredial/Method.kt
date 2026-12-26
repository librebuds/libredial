package com.librebuds.libredial

import androidx.annotation.StringRes

/** How a tile calls. [mime] and [pkg] are null for a regular phone call. */
enum class Method(@param:StringRes val label: Int, val mime: String?, val pkg: String?) {
    PHONE(R.string.method_phone, null, null),
    SIGNAL(R.string.method_signal, "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.call", "org.thoughtcrime.securesms"),
    SIGNAL_VIDEO(R.string.method_signal_video, "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall", "org.thoughtcrime.securesms"),
    WHATSAPP(R.string.method_whatsapp, "vnd.android.cursor.item/vnd.com.whatsapp.voip.call", "com.whatsapp"),
    WHATSAPP_VIDEO(R.string.method_whatsapp_video, "vnd.android.cursor.item/vnd.com.whatsapp.video.call", "com.whatsapp"),
}
