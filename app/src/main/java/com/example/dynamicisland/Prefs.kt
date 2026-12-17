package com.example.dynamicisland

import android.content.Context

object Prefs {
    private const val NAME = "island_prefs"
    private const val K_COLLAPSED_W = "collapsed_w"
    private const val K_COLLAPSED_H = "collapsed_h"
    private const val K_EXPANDED_W = "expanded_w"
    private const val K_EXPANDED_H = "expanded_h"
    private const val K_X = "pos_x"
    private const val K_Y = "pos_y"
    private const val K_PINNED = "pinned"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getCollapsedW(ctx: Context): Int = sp(ctx).getInt(K_COLLAPSED_W, 200)
    fun setCollapsedW(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_COLLAPSED_W, v).apply()

    fun getCollapsedH(ctx: Context): Int = sp(ctx).getInt(K_COLLAPSED_H, 40)
    fun setCollapsedH(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_COLLAPSED_H, v).apply()

    fun getExpandedW(ctx: Context): Int = sp(ctx).getInt(K_EXPANDED_W, 340)
    fun setExpandedW(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_EXPANDED_W, v).apply()

    fun getExpandedH(ctx: Context): Int = sp(ctx).getInt(K_EXPANDED_H, 84)
    fun setExpandedH(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_EXPANDED_H, v).apply()

    fun getX(ctx: Context): Int = sp(ctx).getInt(K_X, Int.MIN_VALUE)
    fun setX(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_X, v).apply()

    fun getY(ctx: Context): Int = sp(ctx).getInt(K_Y, 40)
    fun setY(ctx: Context, v: Int) = sp(ctx).edit().putInt(K_Y, v).apply()

    fun isPinned(ctx: Context): Boolean = sp(ctx).getBoolean(K_PINNED, false)
    fun setPinned(ctx: Context, v: Boolean) =
        sp(ctx).edit().putBoolean(K_PINNED, v).apply()
}
