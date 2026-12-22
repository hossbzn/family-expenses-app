package com.familyexpenses.app.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import com.familyexpenses.app.BuildConfig
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.familyexpenses.app.core.model.AppThemeMode
import com.familyexpenses.app.core.ui.CategoryAvatar
import com.familyexpenses.app.core.ui.FintechCard
import com.familyexpenses.app.ui.theme.FintechTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onCategoriesClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onRecurrenceClick: () -> Unit,
    onDetectedPaymentsClick: () -> Unit = {},
    onDataSecurityClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val lastBackupTimestamp by viewModel.lastBackupTimestamp.collectAsStateWithLifecycle()

    SettingsScreen(
        onBack = onBack,
        onCategoriesClick = onCategoriesClick,
        onAccountsClick = onAccountsClick,
        onRecurrenceClick = onRecurrenceClick,
        onDetectedPaymentsClick = onDetectedPaymentsClick,
        onDataSecurityClick = onDataSecurityClick,
        notificationsEnabled = notificationsEnabled,
        onNotificationsToggle = viewModel::setNotificationsEnabled,
        themeMode = themeMode,
        onThemeModeSelected = viewModel::setThemeMode,
        lastBackupTimestamp = lastBackupTimestamp,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsScreen(
    onBack: () -> Unit,
    onCategoriesClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onRecurrenceClick: () -> Unit,
    onDetectedPaymentsClick: () -> Unit = {},
    onDataSecurityClick: () -> Unit,
    notificationsEnabled: Boolean = true,
    onNotificationsToggle: (Boolean) -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeSelected: (AppThemeMode) -> Unit = {},
    lastBackupTimestamp: Long? = null,
) {
    var showAboutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val colors = FintechTheme.colors

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        onNotificationsToggle(isGranted)
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ajustes",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = colors.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AppearanceThemeCard(
                    selectedMode = themeMode,
                    onModeSelected = onThemeModeSelected,
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Default.Category,
                    title = "Categorías",
                    subtitle = "7 favoritas de gasto, orden manual, iconos y archivado",
                    onClick = onCategoriesClick,
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Cuentas",
                    subtitle = "Configurar nombre e icono de Familia y Personal",
                    onClick = onAccountsClick,
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Default.Repeat,
                    title = "Movimientos recurrentes",
                    subtitle = "Reglas periódicas automáticas o pendientes de confirmar",
                    onClick = onRecurrenceClick,
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Default.Contactless,
                    title = "Detección de pagos",
                    subtitle = "Curve, Samsung Pay, Google Wallet y Crypto.com",
                    onClick = onDetectedPaymentsClick,
                )
            }
            item {
                SettingsSwitchRowCard(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones de pendientes",
                    subtitle = "Avisar en la barra de estado cuando haya recurrentes por revisar",
                    checked = notificationsEnabled,
                    onCheckedChange = { targetState ->
                        if (targetState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onNotificationsToggle(true)
                            }
                        } else {
                            onNotificationsToggle(targetState)
                        }
                    },
                )
            }
            item {
                val backupSubtitle = if (lastBackupTimestamp != null) {
                    val formatted = remember(lastBackupTimestamp) {
                        Instant.ofEpochMilli(lastBackupTimestamp)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES")))
                    }
                    "Última copia: $formatted · Exportación CSV y JSON"
                } else {
                    "Sin copia registrada · Exportación CSV y JSON"
                }
                SettingsRowCard(
                    icon = Icons.Default.Storage,
                    title = "Datos y seguridad",
                    subtitle = backupSubtitle,
                    onClick = onDataSecurityClick,
                )
            }
            item {
                SettingsRowCard(
                    icon = Icons.Default.Info,
                    title = "Acerca de",
                    subtitle = "Family Expenses v${BuildConfig.VERSION_NAME} · 100 % local y sin conexión",
                    onClick = { showAboutDialog = true },
                )
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Family Expenses V6") },
            text = {
                Text(
                    "Versión ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}, offline-first). " +
                        "Todos los movimientos, saldos reales de caja, " +
                        "adelantos bidireccionales y copias de seguridad se almacenan únicamente en este dispositivo en SharedPreferences/SQLite local, " +
                        "sin nube, sin cuentas externas ni sincronización automática.",
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Cerrar", color = colors.primary)
                }
            },
        )
    }
}

@Composable
private fun AppearanceThemeCard(
    selectedMode: AppThemeMode,
    onModeSelected: (AppThemeMode) -> Unit,
) {
    val colors = FintechTheme.colors
    val haptics = LocalHapticFeedback.current
    val options = listOf(
        AppThemeMode.SYSTEM to "Sistema",
        AppThemeMode.LIGHT to "Claro",
        AppThemeMode.DARK to "Oscuro OLED",
    )

    FintechCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(
                    icon = Icons.Default.DarkMode,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.primary,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Apariencia",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Elige tema claro, oscuro OLED o seguir el sistema",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { (mode, label) ->
                    val isSelected = selectedMode == mode
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onModeSelected(mode)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        color = if (isSelected) colors.primary else colors.surfaceElevated,
                        border = if (isSelected) null else BorderStroke(1.dp, colors.outline),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) colors.onPrimary else colors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                icon = icon,
                containerColor = colors.primaryContainer,
                contentColor = colors.primary,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FintechTheme.colors
    FintechCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                icon = icon,
                containerColor = colors.primaryContainer,
                contentColor = colors.primary,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                ),
            )
        }
    }
}
