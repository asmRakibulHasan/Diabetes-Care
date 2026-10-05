package com.example.diabetescare

import android.app.Application
import com.example.diabetescare.di.AppContainer

class DiaCareApp : Application() {
    val container by lazy { AppContainer() }
}
