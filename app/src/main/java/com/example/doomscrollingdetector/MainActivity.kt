package com.example.doomscrollingdetector

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import com.example.doomscrollingdetector.data.repository.ThresholdRepository
import com.example.doomscrollingdetector.utils.generateThresholdsViaServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val layout = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(40)
    }

    val title = TextView(this).apply {
      text = "TikTokLogger is running.\nEvents will be logged automatically."
      textSize = 18f
    }

    val button = Button(this).apply {
      text = "Generate Thresholds (TEST)"
      setOnClickListener {
        generateThresholdsTest()
      }
    }

    layout.addView(title)
    layout.addView(button)

    setContentView(layout)
  }

  private fun generateThresholdsTest() {
    val datasetJson = loadTestDatasetFromAssets()
    CoroutineScope(Dispatchers.IO).launch {
      val result = generateThresholdsViaServer(datasetJson)

      ThresholdRepository(this@MainActivity).saveThresholds(result)

      runOnUiThread {
        println("🔥 Thresholds salvate: $result")
      }
    }
  }

  private fun loadTestDatasetFromAssets(): String {
    return assets.open("dataset_test.json")
      .bufferedReader()
      .use { it.readText() }
  }
}
