package com.example.doomscrollingdetector.utils

import android.os.Build
import androidx.annotation.RequiresApi
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@RequiresApi(Build.VERSION_CODES.O)
fun dayIdRomeFromEpochMs(ms: Long): String {
  val zone = ZoneId.of("Europe/Rome")
  val date = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
  return date.format(DateTimeFormatter.BASIC_ISO_DATE) // "20260120"
}
