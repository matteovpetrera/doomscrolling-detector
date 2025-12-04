package com.example.logtest.utils

import com.google.gson.Gson
import com.google.gson.GsonBuilder

private val gson: Gson = GsonBuilder().create()

fun Any.toJson(): String = gson.toJson(this)
