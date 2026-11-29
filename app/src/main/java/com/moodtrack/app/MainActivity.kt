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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moodtrack.app.data.PreferencesManager
import com.moodtrack.app.ui.MoodTrackRootNavigation
import com.moodtrack.app.ui.MoodTrackTab
import com.moodtrack.app.ui.theme.MoodTrackTheme
import kotlinx.coroutines.delay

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
        val moodTrackApp = application as MoodTrackApp

        setContent {
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var languageMode by remember { mutableStateOf(prefs.languageMode) }
            val initialTab by requestedTabState
            val tabRequestKey by tabRequestKeyState
            val isDatabaseReady by moodTrackApp.isDatabaseReady.collectAsState()
            var minSplashElapsed by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                delay(420L)
                minSplashElapsed = true
            }

            val showSplash = !(isDatabaseReady && minSplashElapsed)

            MoodTrackTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        NotificationPermissionHandler(enabled = !showSplash)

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
                            tabRequestKey = tabRequestKey,
                            isSplashVisible = showSplash
                        )

                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 220))
                        ) {
                            MoodTrackSplashOverlay()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTrackSplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.splash_initializing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(140.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun NotificationPermissionHandler(enabled: Boolean = true) {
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

    LaunchedEffect(enabled) {
        if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
