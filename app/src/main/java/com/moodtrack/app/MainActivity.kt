package com.moodtrack.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.ui.MoodTrackRootNavigation
import com.moodtrack.app.ui.MoodTrackTab
import com.moodtrack.app.ui.theme.MoodTrackTheme

class MainActivity : AppCompatActivity() {

    private var requestedTabState = mutableStateOf(MoodTrackTab.ENTRY)
    private var tabRequestKeyState = mutableIntStateOf(0)

    private fun resolveInitialTab(intent: Intent?): MoodTrackTab {
        return if (intent?.action == "com.moodtrack.app.ACTION_OPEN_BACKUP_SETTINGS") {
            MoodTrackTab.SETTINGS
        } else {
            MoodTrackTab.ENTRY
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTabState.value = resolveInitialTab(intent)
        tabRequestKeyState.intValue += 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestedTabState.value = resolveInitialTab(intent)
        val prefs = PreferencesManager(this)

        setContent {
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var languageMode by remember { mutableStateOf(prefs.languageMode) }
            val initialTab by requestedTabState
            val tabRequestKey by tabRequestKeyState

            MoodTrackTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NotificationPermissionHandler()
                    MoodTrackRootNavigation(
                        themeMode = themeMode,
                        onThemeModeChange = { newMode ->
                            prefs.themeMode = newMode
                            themeMode = newMode
                        },
                        languageMode = languageMode,
                        onLanguageModeChange = { newLang ->
                            prefs.languageMode = newLang
                            languageMode = newLang
                            MoodTrackApp.applyLocalePreference(newLang)
                            MoodTrackApp.createNotificationChannels(this@MainActivity)
                        },
                        onResetPreferences = {
                            prefs.resetDefaults()
                            themeMode = prefs.themeMode
                            languageMode = prefs.languageMode
                            MoodTrackApp.applyLocalePreference(prefs.languageMode)
                            MoodTrackApp.createNotificationChannels(this@MainActivity)
                        },
                        initialTab = initialTab,
                        tabRequestKey = tabRequestKey
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationPermissionHandler() {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            hasNotificationPermission = isGranted
        }
    )

    LaunchedEffect(Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
