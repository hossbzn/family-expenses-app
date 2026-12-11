package com.familyexpenses.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.familyexpenses.app.core.model.AppThemeMode
import com.familyexpenses.app.data.repository.UserPreferencesRepository
import com.familyexpenses.app.navigation.FamilyExpensesNavHost
import com.familyexpenses.app.ui.theme.FamilyExpensesTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    private var pendingShortcutRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE,
            ),
        )
        super.onCreate(savedInstanceState)
        pendingShortcutRoute = resolveShortcutRoute(intent)
        setContent {
            val themeMode by userPreferencesRepository.observeThemeMode()
                .collectAsState(initial = AppThemeMode.SYSTEM)
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDarkTheme) {
                if (isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(0xFF151C24.toInt()),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.WHITE,
                        ),
                    )
                }
            }

            FamilyExpensesTheme(darkTheme = isDarkTheme) {
                FamilyExpensesNavHost(
                    initialShortcutRoute = pendingShortcutRoute,
                    onShortcutHandled = { pendingShortcutRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcutRoute = resolveShortcutRoute(intent)
    }

    private fun resolveShortcutRoute(intent: Intent?): String? = when (intent?.action) {
        ACTION_ADD_EXPENSE -> "add-expense"
        ACTION_ADD_INCOME -> "add-income"
        else -> null
    }

    companion object {
        const val ACTION_ADD_EXPENSE = "com.familyexpenses.app.ACTION_ADD_EXPENSE"
        const val ACTION_ADD_INCOME = "com.familyexpenses.app.ACTION_ADD_INCOME"
    }
}
