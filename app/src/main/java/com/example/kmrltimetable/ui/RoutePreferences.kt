package com.example.kmrltimetable.ui

import android.content.Context

/** Remembers the last selected route, so regular travellers see their next train as soon as the app opens. */
class RoutePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("route_prefs", Context.MODE_PRIVATE)

    var fromCode: String?
        get() = prefs.getString("from_station_code", null)
        set(value) = prefs.edit().putString("from_station_code", value).apply()

    var toCode: String?
        get() = prefs.getString("to_station_code", null)
        set(value) = prefs.edit().putString("to_station_code", value).apply()
}
