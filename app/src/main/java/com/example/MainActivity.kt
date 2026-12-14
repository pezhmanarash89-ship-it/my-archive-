package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.MyArchiveNavHost
import com.example.ui.screens.security.PinLockScreen
import com.example.ui.theme.MyArchiveTheme
import com.example.ui.viewmodel.ArchiveViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ArchiveViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

            MyArchiveTheme(themeMode = prefs.themeMode) {
                if (prefs.isPinEnabled && !isUnlocked) {
                    PinLockScreen(
                        prefs = prefs,
                        onUnlocked = { viewModel.unlockApp() }
                    )
                } else {
                    MyArchiveNavHost(viewModel = viewModel)
                }
            }
        }
    }
}
