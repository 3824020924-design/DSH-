package com.chengji.rootsuite

import android.app.Application
import com.chengji.rootsuite.core.prefs.PrefsRepository

class RootSuiteApp : Application() {

    lateinit var prefs: PrefsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = PrefsRepository(this)
    }

    companion object {
        lateinit var instance: RootSuiteApp
            private set
    }
}
