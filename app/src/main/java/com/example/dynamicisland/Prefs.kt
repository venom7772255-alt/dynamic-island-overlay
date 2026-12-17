package com.example.dynamicisland

import android.content.Context

object Prefs {
    private const val NAME = "island_prefs"
    private const val K_SIZE = "size"
    private const val K_X = "pos_x"
    private const val K_Y = "pos_y"
    private const val K_PINNED = "pinned"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getSize(ctx: Context): Int = sp(ctx).getInt(K_SIZE, 60)
    fun setSize(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_SIZE, v).apply()

    fun getX(ctx: Context): Int = sp(ctx).getInt(K_X, Int.MIN_VALUE)
    fun setX(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_X, v).apply()

    fun getY(ctx: Context): Int = sp(ctx).getInt(K_Y, 40)
    fun setY(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_Y, v).apply()

    fun isPinned(ctx: Context): Boolean = sp(ctx).getBoolean(K_PINNED, false)
    fun setPinned(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(K_PINNED, v).apply()
}
