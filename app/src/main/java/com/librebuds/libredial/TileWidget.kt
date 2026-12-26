package com.librebuds.libredial

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import kotlin.concurrent.thread

class TileWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        thread { try { update(context, manager, ids) } finally { pending.finish() } }
    }

    companion object {
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, TileWidget::class.java))
            if (ids.isNotEmpty()) thread { update(app, manager, ids) }
        }

        @Synchronized
        private fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val store = Store(context)
            val tiles = store.tiles
            val layout = when (store.columns) {
                3 -> R.layout.widget_3; 5 -> R.layout.widget_5; 6 -> R.layout.widget_6; else -> R.layout.widget_4
            }
            val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
            tiles.forEach { tile ->
                items.addItem(tile.id, RemoteViews(context.packageName, R.layout.widget_tile).apply {
                    setImageViewBitmap(R.id.photo, TileImage.draw(context, tile))
                    setTextViewText(R.id.name, tile.name)
                    setViewVisibility(R.id.name, if (store.showNames) View.VISIBLE else View.GONE)
                    setContentDescription(R.id.tile, "${tile.name}, ${context.getString(tile.method.label)}")
                    setOnClickFillInIntent(R.id.tile, tile.fill(Intent()))
                })
            }
            // The template must be mutable: the system adds the tapped tile to it. The target is explicit.
            val call = PendingIntent.getActivity(
                context, 1, Intent(context, CallActivity::class.java),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val open = PendingIntent.getActivity(
                context, 2, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, layout).apply {
                setRemoteAdapter(R.id.grid, items.build())
                setPendingIntentTemplate(R.id.grid, call)
                setEmptyView(R.id.grid, R.id.empty)
                setOnClickPendingIntent(R.id.empty, open)
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}
