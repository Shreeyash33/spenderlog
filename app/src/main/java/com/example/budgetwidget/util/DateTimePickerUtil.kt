package com.example.budgetwidget.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

fun extractLocalTime(epochMillis: Long): LocalTime {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
}

fun combineDateTime(dateMillis: Long?, time: LocalTime): Long? {
    val zone = ZoneId.systemDefault()
    val dateVal = dateMillis?.let {
        Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
    } ?: return null
    val localDateTime = dateVal.atTime(time)
    return localDateTime.atZone(zone).toInstant().toEpochMilli()
}

fun formatTimeOnly(time: LocalTime): String {
    val hour = time.hour
    val minute = time.minute
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = if (hour % 12 == 0) 12 else hour % 12
    return String.format("%d:%02d %s", displayHour, minute, amPm)
}
