package com.chengji.rootsuite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.chengji.rootsuite.core.prefs.Personalization
import com.chengji.rootsuite.ui.nav.RootSuiteNav
import com.chengji.rootsuite.ui.theme.RootSuiteTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs = RootSuiteApp.instance.prefs
            val personalization by prefs.personalization.collectAsState(initial = Personalization())

            RootSuiteTheme(personalization = personalization) {
                RootSuiteNav(personalization = personalization)
            }
        }
    }
}
