plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  id("org.jetbrains.kotlin.plugin.compose") version "2.0.0"
  id("kotlin-kapt")
  id("com.google.gms.google-services")
}

android {
  namespace = "com.example.doomscrollingdetector"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.example.doomscrollingdetector"
    minSdk = 24
    targetSdk = 35
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildFeatures {
    compose = true
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  kotlinOptions {
    jvmTarget = "11"
  }
}

dependencies {

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.appcompat)
  implementation(libs.material)
  implementation(libs.androidx.lifecycle.viewmodel.compose.android)
  val roomVersion = "2.6.1"

  implementation("androidx.room:room-runtime:$roomVersion")
  implementation("androidx.room:room-ktx:$roomVersion")
  kapt("androidx.room:room-compiler:$roomVersion")
  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)

  implementation(libs.okhttp)
  implementation(libs.gson)
  implementation(libs.androidx.material3)


  implementation(platform(libs.androidx.compose.bom))

  implementation(libs.androidx.ui)
  implementation(libs.material3)
  implementation(libs.androidx.ui.tooling.preview)
  debugImplementation(libs.androidx.ui.tooling)
  implementation(libs.androidx.core.ktx.v1120)

  implementation(libs.androidx.material.icons.extended)
  implementation(platform("androidx.compose:compose-bom:2024.02.01"))
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.material3:material3")
  implementation("androidx.activity:activity-compose:1.9.0")

  implementation(platform("com.google.firebase:firebase-bom:34.8.0"))
  implementation("com.google.firebase:firebase-analytics")
  // Auth (per identificare utenti)
  implementation("com.google.firebase:firebase-auth-ktx:23.2.1")
  // Firestore (storage dati)
  implementation("com.google.firebase:firebase-firestore-ktx:25.1.4")
}