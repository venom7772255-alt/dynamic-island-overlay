package com.example.dynamicisland

import android.content.Context

object Prefs {
    private const val NAME = "island_prefs"
    private const val KEY_SIZE = "size"
    private const val KEY_POS_X = "pos_x"
    private const val KEY_POS_Y = "pos_y"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getSize(ctx: Context): Int = sp(ctx).getInt(KEY_SIZE, 60)
    fun setSize(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_SIZE, v).apply()

    fun getPosX(ctx: Context): Int = sp(ctx).getInt(KEY_POS_X, 0)
    fun setPosX(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_POS_X, v).apply()

    fun getPosY(ctx: Context): Int = sp(ctx).getInt(KEY_POS_Y, 40)
    fun setPosY(ctx: Context, v: Int) = sp(ctx).edit().putInt(KEY_POS_Y, v).apply()
}
