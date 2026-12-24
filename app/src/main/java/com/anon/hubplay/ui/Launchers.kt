package com.anon.hubplay.ui

import android.content.Context
import android.content.Intent
import com.anon.hubplay.data.MediaItemEntity
import com.anon.hubplay.data.MediaKind
import com.anon.hubplay.officials.WebViewActivity
import com.anon.hubplay.player.PlayerActivity
import com.anon.hubplay.reader.ReaderActivity

fun Context.openPlayer(mediaId: String) {
    startActivity(
        Intent(this, PlayerActivity::class.java)
            .putExtra(PlayerActivity.EXTRA_MEDIA_ID, mediaId)
    )
}

fun Context.openRemotePlayer(url: String, title: String, subtitle: String = "") {
    startActivity(
        Intent(this, PlayerActivity::class.java)
            .putExtra(PlayerActivity.EXTRA_URL, url)
            .putExtra(PlayerActivity.EXTRA_TITLE, title)
            .putExtra(PlayerActivity.EXTRA_SUBTITLE, subtitle)
    )
}

fun Context.openReader(mediaId: String) {
    startActivity(
        Intent(this, ReaderActivity::class.java)
            .putExtra(ReaderActivity.EXTRA_MEDIA_ID, mediaId)
    )
}

fun Context.openOfficial(url: String, title: String) {
    startActivity(
        Intent(this, WebViewActivity::class.java)
            .putExtra(WebViewActivity.EXTRA_URL, url)
            .putExtra(WebViewActivity.EXTRA_TITLE, title)
    )
}

fun Context.openEntryItem(item: MediaItemEntity) {
    if (item.kindEnum == MediaKind.VIDEO) openPlayer(item.id) else openReader(item.id)
}
