package com.sk7software.binswidget.worker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sk7software.binswidget.util.BitmapUtils
import com.sk7software.binswidget.widget.BinsWidget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

class BinsWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(BinsWidget::class.java)

            for (glanceId in glanceIds) {
                var widgetId = ""
                updateAppWidgetState(context, glanceId) { prefs ->
                    widgetId = prefs[BinsWidget.PREF_WIDGET_ID] ?: ""
                }

                if (widgetId.isEmpty()) {
                    continue
                }

                val collectionsArray = fetchBinsData(context, glanceId.hashCode(), widgetId)
                if (collectionsArray != null) {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[BinsWidget.PREF_COLLECTIONS_JSON] = collectionsArray.toString()
                    }
                }
            }

            BinsWidget().updateAll(context)
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }

    companion object {
        fun fetchBinsData(context: Context, hash: Int, widgetId: String): JSONArray? {
            val jsonUrl = "https://www.sk7software.co.uk/bins/index.php?id=$widgetId"
            val jsonResponse = fetchUrl(jsonUrl)
            if (jsonResponse.isNullOrEmpty()) return null

            val json = JSONObject(jsonResponse)
            val binsArray = json.optJSONArray("bins") ?: return null

            val inputDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.UK)
            val outputDateFormat = SimpleDateFormat("EEE d MMM", Locale.UK)

            val dateToColours = mutableMapOf<String, MutableList<String>>()
            for (i in 0 until binsArray.length()) {
                val binObj = binsArray.getJSONObject(i)
                val dateStr = binObj.optString("date")
                val colour = binObj.optString("colour").lowercase(Locale.UK)
                if (dateStr.isNotEmpty() && colour.isNotEmpty()) {
                    dateToColours.getOrPut(dateStr) { mutableListOf() }.add(colour)
                }
            }

            val sortedDates = dateToColours.keys.mapNotNull { dateStr ->
                inputDateFormat.parse(dateStr)?.let { date ->
                    Pair(dateStr, date.time)
                }
            }.sortedBy { it.second }
             .filter { it.second >= System.currentTimeMillis() - 86400000 }
             .take(8)

            val collectionsArray = JSONArray()

            for ((dateStr, timestamp) in sortedDates) {
                val colours = dateToColours[dateStr] ?: continue
                val coloursStr = colours.joinToString(",")
                val imgUrl = "https://www.sk7software.co.uk/bins/makeImage.php?bins=$coloursStr&width=500&cb=${System.currentTimeMillis()}"

                val bitmap = fetchImage(imgUrl)
                if (bitmap != null) {
                    val processedBitmap = BitmapUtils.makeWhiteTransparent(bitmap)
                    val formattedDate = outputDateFormat.format(timestamp)
                    val cacheFile = File(context.cacheDir, "bins_${hash}_${dateStr}.png")
                    FileOutputStream(cacheFile).use { out ->
                        processedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }

                    val collectionObj = JSONObject().apply {
                        put("date", formattedDate)
                        put("imagePath", cacheFile.absolutePath)
                    }
                    collectionsArray.put(collectionObj)
                }
            }
            return collectionsArray
        }

        private fun fetchUrl(urlString: String): String? {
            var connection: HttpURLConnection? = null
            return try {
                val url = URL(urlString)
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.useCaches = false
                connection.inputStream.bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }

        private fun fetchImage(urlString: String): Bitmap? {
            var connection: HttpURLConnection? = null
            return try {
                val url = URL(urlString)
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.useCaches = false
                connection.doInput = true
                connection.connect()
                BitmapFactory.decodeStream(connection.inputStream)
            } catch (e: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }
}
