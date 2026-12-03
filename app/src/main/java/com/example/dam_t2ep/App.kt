package com.example.dam_t2ep

import android.app.Application
import com.example.dam_t2ep.ui.viewmodel.AppContainer

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.seedIfEmpty()
    }
}