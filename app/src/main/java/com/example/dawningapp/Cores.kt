package com.example.dawningapp

import android.content.Context
import androidx.core.content.ContextCompat

fun Context.cor(id: Int): Int = ContextCompat.getColor(this, id)
