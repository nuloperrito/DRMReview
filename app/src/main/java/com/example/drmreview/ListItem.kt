package com.example.drmreview

class ListItem(
    val drmParameter: String,
    val returnValue: String,
    val description: String,
    val isHeader: Boolean = false // Distinguish header views
)