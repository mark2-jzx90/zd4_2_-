package com.bignerdranch.android.pr_42

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phone: String = "",
    val crimeTitle: String = "",
    val category: String = "Административное"
)

object UserStore {
    private const val PREFS = "app_prefs"
    private const val KEY = "users"
    private val items = mutableListOf<User>()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString(KEY, "[]"))
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            items.add(
                User(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    crimeTitle = o.optString("crimeTitle"),
                    category = o.optString("category", "Административное")
                )
            )
        }
    }

    fun all(): List<User> = items.toList()

    fun get(id: String): User? = items.find { it.id == id }

    fun add(context: Context, user: User) {
        items.add(0, user)
        save(context)
    }

    private fun save(context: Context) {
        val arr = JSONArray()
        items.forEach { u ->
            arr.put(JSONObject().apply {
                put("id", u.id)
                put("name", u.name)
                put("phone", u.phone)
                put("crimeTitle", u.crimeTitle)
                put("category", u.category)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }
}
