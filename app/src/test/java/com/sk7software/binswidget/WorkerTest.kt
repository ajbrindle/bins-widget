package com.sk7software.binswidget

import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale

class WorkerTest {
    @Test
    fun testGrouping() {
        val jsonStr = """
        {
          "bins": [
            {
              "colour": "Black",
              "date": "2026-12-31"
            },
            {
              "colour": "Blue",
              "date": "2027-01-07"
            },
            {
              "colour": "Green",
              "date": "2027-01-07"
            },
            {
              "colour": "Brown",
              "date": "2027-01-21"
            }
          ]
        }
        """.trimIndent()
        val json = JSONObject(jsonStr)
        val binsArray = json.optJSONArray("bins")!!
        val dateToColours = mutableMapOf<String, MutableList<String>>()
        for (i in 0 until binsArray.length()) {
            val binObj = binsArray.getJSONObject(i)
            val dateStr = binObj.optString("date")
            val colour = binObj.optString("colour").lowercase(Locale.UK)
            if (dateStr.isNotEmpty() && colour.isNotEmpty()) {
                dateToColours.getOrPut(dateStr) { mutableListOf() }.add(colour)
            }
        }
        val inputDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.UK)
        val sortedDates = dateToColours.keys.mapNotNull { dateStr ->
            inputDateFormat.parse(dateStr)?.let { date ->
                Pair(dateStr, date.time)
            }
        }.sortedBy { it.second }.take(8)
        
        for ((dateStr, timestamp) in sortedDates) {
            val colours = dateToColours[dateStr] ?: continue
            val coloursStr = colours.joinToString(",")
            val imgUrl = "https://www.sk7software.co.uk/bins/makeImage.php?bins=$coloursStr&width=500"
            println(imgUrl)
        }
    }
}
