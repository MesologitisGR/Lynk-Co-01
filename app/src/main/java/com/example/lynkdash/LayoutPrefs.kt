package com.example.lynkdash

import android.content.Context

/** Αποθηκεύει τη σειρά και την ορατότητα των πλακιδίων. */
class LayoutPrefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("layout", Context.MODE_PRIVATE)

    data class Item(val id: String, val visible: Boolean)

    fun load(): List<Item> {
        val saved = p.getString("order", null)?.split(",")?.filter { it.isNotBlank() }.orEmpty()
        val hidden = p.getStringSet("hidden", null)
            ?: Tiles.all.filter { !it.defaultVisible }.map { it.id }.toSet()
        val known = Tiles.all.map { it.id }
        val ordered = saved.filter { it in known } + known.filter { it !in saved }
        return ordered.map { Item(it, it !in hidden) }
    }

    fun save(items: List<Item>) {
        p.edit()
            .putString("order", items.joinToString(",") { it.id })
            .putStringSet("hidden", items.filter { !it.visible }.map { it.id }.toSet())
            .apply()
    }

    var columns: Int
        get() = p.getInt("columns", 2)
        set(v) { p.edit().putInt("columns", v).apply() }
}
