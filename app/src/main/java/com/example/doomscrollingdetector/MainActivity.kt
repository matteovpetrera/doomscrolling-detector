package com.example.doomscrollingdetector

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.TextView

class MainActivity : AppCompatActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val textView = TextView(this)
    textView.text = "TikTokLogger is running.\nEvents will be logged automatically."
    setContentView(textView)
  }
}
