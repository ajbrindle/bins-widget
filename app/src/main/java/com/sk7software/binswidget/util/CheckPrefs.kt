package com.sk7software.binswidget.util

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.sk7software.binswidget.widget.BinsWidget
import kotlinx.coroutines.runBlocking

fun checkPrefs(context: Context) {
    runBlocking {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(BinsWidget::class.java)
        for (id in ids) {
            updateAppWidgetState(context, id) { prefs ->
                val json = prefs[BinsWidget.PREF_COLLECTIONS_JSON] ?: "null"
                Log.d("CheckPrefs", "JSON for $id: $json")
            }
        }
    }
}
