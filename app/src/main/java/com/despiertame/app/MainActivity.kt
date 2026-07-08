package com.despiertame.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.despiertame.app.data.DestinationDataStore
import com.despiertame.app.data.SettingsDataStore
import com.despiertame.app.service.AlarmForegroundService
import com.despiertame.app.ui.alarm.AlarmScreen
import com.despiertame.app.ui.home.HomeScreen
import com.despiertame.app.ui.splash.SplashScreen
import com.despiertame.app.ui.theme.DespiertameTheme
import com.despiertame.app.util.PermissionHelper

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "Despiertame"
    }

    private lateinit var dataStore: DestinationDataStore
    private lateinit var settingsDataStore: SettingsDataStore

    private val fineLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    private val backgroundLocationLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
    } else null
    private val notificationLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
    } else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            android.util.Log.e(TAG, "UNCAUGHT EXCEPTION on thread: ${thread.name}", throwable)
        }

        try {
            dataStore = DestinationDataStore(this)
            settingsDataStore = SettingsDataStore(this)
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error creating DataStore", e)
        }

        val showAlarm = intent?.getBooleanExtra(AlarmForegroundService.EXTRA_SHOW_ALARM, false) ?: false

        setContent {
            val themeMode by settingsDataStore.themeModeFlow.collectAsState(initial = "system")
            val darkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            DespiertameTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = if (showAlarm) "alarm" else "splash"
                ) {
                    composable("splash") {
                        SplashScreen(
                            onSplashFinished = {
                                if (needsOnboarding()) {
                                    navController.navigate("onboarding") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                } else {
                                    navController.navigate("home") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable("onboarding") {
                        OnboardingScreen(
                            fineLocationLauncher = fineLocationLauncher,
                            backgroundLocationLauncher = backgroundLocationLauncher,
                            notificationLauncher = notificationLauncher,
                            onFinished = {
                                navController.navigate("home") {
                                    popUpTo("onboarding") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("home") {
                        HomeScreen(
                            dataStore = dataStore,
                            onNavigateToAlarm = {
                                navController.navigate("alarm") {
                                    popUpTo("home")
                                }
                            }
                        )
                    }

                    composable("alarm") {
                        AlarmScreen(
                            onDismiss = {
                                navController.navigate("home") {
                                    popUpTo("alarm") { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AlarmForegroundService.EXTRA_SHOW_ALARM, false) == true) {
            // Navigation handled via startDestination in NavHost
        }
    }

    private fun needsOnboarding(): Boolean {
        return !PermissionHelper.hasFineLocation(this)
    }
}

@Composable
fun OnboardingScreen(
    fineLocationLauncher: androidx.activity.result.ActivityResultLauncher<String>?,
    backgroundLocationLauncher: androidx.activity.result.ActivityResultLauncher<String>?,
    notificationLauncher: androidx.activity.result.ActivityResultLauncher<String>?,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }

    val steps = listOf(
        OnboardingStep(
            title = "Ubicación en primer plano",
            description = "Despiertame necesita acceso a tu ubicación para detectar cuándo llegas a tu destino.",
            permissionRequest = {
                fineLocationLauncher?.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            isGranted = { PermissionHelper.hasFineLocation(context) }
        ),
        OnboardingStep(
            title = "Ubicación en segundo plano",
            description = "Para que la alarma funcione aunque la app esté en segundo plano o el celular bloqueado, necesitamos acceso a tu ubicación en segundo plano.",
            permissionRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundLocationLauncher?.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            isGranted = { PermissionHelper.hasBackgroundLocation(context) }
        ),
        OnboardingStep(
            title = "Notificaciones",
            description = "Necesitamos permiso para mostrarte notificaciones cuando llegues a tu destino.",
            permissionRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher?.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            isGranted = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionHelper.hasNotificationPermission(context)
                } else true
            }
        ),
        OnboardingStep(
            title = "Batería",
            description = "Para que la alarma funcione de forma confiable, excluye Despiertame de la optimización de batería.",
            permissionRequest = {
                PermissionHelper.openBatteryOptimizationSettings(context)
            },
            isGranted = { PermissionHelper.isBatteryOptimizationExempt(context) }
        )
    )

    val currentStep = steps[step]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = currentStep.title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = currentStep.description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!currentStep.isGranted()) {
            Button(
                onClick = { currentStep.permissionRequest() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Conceder permiso",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                if (step < steps.size - 1) {
                    step++
                } else {
                    onFinished()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary
            )
        ) {
            Text(
                text = if (step < steps.size - 1) "Siguiente" else "Finalizar",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

data class OnboardingStep(
    val title: String,
    val description: String,
    val permissionRequest: () -> Unit,
    val isGranted: () -> Boolean
)
