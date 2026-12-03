package com.nsfy.app.ui.screens

const val RAIL_LAYOUT_MIN_DP = 600
const val EXPANDED_LAYOUT_MIN_DP = 840

fun isRailLayout(widthDp: Int): Boolean = widthDp >= RAIL_LAYOUT_MIN_DP
fun isExpandedLayout(widthDp: Int): Boolean = widthDp >= EXPANDED_LAYOUT_MIN_DP
