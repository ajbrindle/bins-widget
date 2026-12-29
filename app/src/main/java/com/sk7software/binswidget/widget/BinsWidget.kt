package com.sk7software.binswidget.widget

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.sk7software.binswidget.worker.BinsWorker
import org.json.JSONArray

class BinsWidget : GlanceAppWidget() {
    companion object {
        val PREF_WIDGET_ID = stringPreferencesKey("widget_id")
        val PREF_COLLECTIONS_JSON = stringPreferencesKey("collections_json")
        val PREF_CURRENT_PAGE = intPreferencesKey("current_page")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val widgetId = currentState(key = PREF_WIDGET_ID) ?: ""
            val collectionsJsonStr = currentState(key = PREF_COLLECTIONS_JSON) ?: ""
            val currentPage = currentState(key = PREF_CURRENT_PAGE) ?: 0

            Log.d("BinsWidget", "Providing content. Page: $currentPage")

            if (widgetId.isEmpty() || collectionsJsonStr.isEmpty()) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.75f))
                        .padding(8.dp)
                        .clickable(actionRunCallback<RefreshAction>()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = if (widgetId.isEmpty()) "Please configure widget" else "Loading...")
                }
                return@provideContent
            }

            val collectionsArray = try {
                JSONArray(collectionsJsonStr)
            } catch (e: Exception) {
                JSONArray()
            }

            val collections = mutableListOf<Pair<String, String>>()
            for (i in 0 until collectionsArray.length()) {
                val obj = collectionsArray.optJSONObject(i) ?: continue
                val date = obj.optString("date", "")
                val imagePath = obj.optString("imagePath", "")
                if (date.isNotEmpty() && imagePath.isNotEmpty()) {
                    collections.add(Pair(date, imagePath))
                }
            }

            if (collections.isEmpty()) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.75f))
                        .padding(8.dp)
                        .clickable(actionRunCallback<RefreshAction>()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "No upcoming collections found")
                }
                return@provideContent
            }

            val pageIndex = currentPage.coerceIn(0, maxOf(0, collections.size - 1))
            val (currentDateStr, _) = collections[pageIndex]

            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.75f))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (pageIndex > 0) {
                    Text(
                        text = "<",
                        modifier = GlanceModifier.padding(end = 8.dp).clickable(actionRunCallback<PrevPageAction>()),
                        style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                } else {
                    Spacer(modifier = GlanceModifier.width(18.dp)) // Reserve space
                }

                Column(
                    modifier = GlanceModifier.defaultWeight().clickable(actionRunCallback<RefreshAction>()),
                    verticalAlignment = Alignment.Top,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentDateStr,
                        style = TextStyle(fontSize = 14.sp, textAlign = TextAlign.Center)
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))

                    // Emit all images into the hierarchy so they receive unique RemoteViews IDs,
                    // but only set the active one to be visible (occupying space).
                    collections.forEachIndexed { index, (_, path) ->
                        if (index == pageIndex) {
                            val bitmap = BitmapFactory.decodeFile(path)
                            if (bitmap != null) {
                                key(path) {
                                    Image(
                                        provider = ImageProvider(bitmap),
                                        contentDescription = "Bins for collection $index",
                                        modifier = GlanceModifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Text("Error loading image")
                            }
                        } else {
                            // Render a 0-sized placeholder for inactive pages to keep the node active in the tree
                            Spacer(modifier = GlanceModifier.height(0.dp).width(0.dp))
                        }
                    }
                }

                if (pageIndex < collections.size - 1) {
                    Text(
                        text = ">",
                        modifier = GlanceModifier.padding(start = 8.dp).clickable(actionRunCallback<NextPageAction>()),
                        style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                } else {
                    Spacer(modifier = GlanceModifier.width(18.dp)) // Reserve space
                }
            }
        }
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        try {
            Log.d("BinsWidget", "RefreshAction started")
            var widgetId = ""
            updateAppWidgetState(context, glanceId) { prefs ->
                widgetId = prefs[BinsWidget.PREF_WIDGET_ID] ?: ""
            }
            if (widgetId.isNotEmpty()) {
                val collectionsArray = BinsWorker.fetchBinsData(context, glanceId.hashCode(), widgetId)
                if (collectionsArray != null) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[BinsWidget.PREF_COLLECTIONS_JSON] = collectionsArray.toString()
                        prefs[BinsWidget.PREF_CURRENT_PAGE] = 0
                    }
                    BinsWidget().update(context, glanceId)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

class NextPageAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        try {
            updateAppWidgetState(context, glanceId) { prefs ->
                val currentPage = prefs[BinsWidget.PREF_CURRENT_PAGE] ?: 0
                prefs[BinsWidget.PREF_CURRENT_PAGE] = currentPage + 1
                Log.d("BinsWidget", "NextPageAction: changing from $currentPage to ${currentPage + 1}")
            }
            BinsWidget().update(context, glanceId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

class PrevPageAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        try {
            updateAppWidgetState(context, glanceId) { prefs ->
                val currentPage = prefs[BinsWidget.PREF_CURRENT_PAGE] ?: 0
                prefs[BinsWidget.PREF_CURRENT_PAGE] = maxOf(0, currentPage - 1)
                Log.d("BinsWidget", "PrevPageAction: changing from $currentPage to ${maxOf(0, currentPage - 1)}")
            }
            BinsWidget().update(context, glanceId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
