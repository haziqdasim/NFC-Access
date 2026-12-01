package com.example.ui

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.biometric.BiometricAuthHelper
import com.example.biometric.BiometricCapability
import com.example.data.KeyVaultRepository
import com.example.data.SecurityPreferencesRepository
import com.example.model.DigitalKey
import com.example.nfc.KeyVaultHceService
import com.example.nfc.NfcAdapterHelper
import com.example.nfc.ScannedNfcTag
import com.example.ui.components.KeyVaultShieldGraphic
import com.example.ui.screens.AccessLogsScreen
import com.example.ui.screens.AddKeySheet
import com.example.ui.screens.KeyDetailSheet
import com.example.ui.screens.KeysWalletScreen
import com.example.ui.screens.SecuritySettingsScreen
import com.example.ui.theme.EmeraldVault
import com.example.ui.viewmodel.CardTapFeedback
import com.example.ui.viewmodel.KeyVaultViewModel

private enum class VaultDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    KEYS("keys_wallet", R.string.nav_keys, Icons.Rounded.Key, Icons.Outlined.Key, "nav_keys"),
    LOGS("access_logs", R.string.nav_logs, Icons.Rounded.History, Icons.Outlined.History, "nav_logs"),
    SECURITY("security_settings", R.string.nav_security, Icons.Rounded.Security, Icons.Outlined.Security, "nav_security"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyVaultApp() {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current

    val viewModel: KeyVaultViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                KeyVaultViewModel(
                    repository = KeyVaultRepository(app),
                    prefsRepository = SecurityPreferencesRepository(app),
                )
            }
        },
    )

    val keysState by viewModel.keysState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val securityPrefs by viewModel.securityPrefs.collectAsStateWithLifecycle()
    val armedSession by viewModel.armedSession.collectAsStateWithLifecycle()
    val remainingArmSeconds by viewModel.remainingArmSeconds.collectAsStateWithLifecycle()
    val selectedKeyId by viewModel.selectedKeyId.collectAsStateWithLifecycle()
    val lastScannedTagForAdd by viewModel.lastScannedTagForAdd.collectAsStateWithLifecycle()
    val isAddScanModeActive by viewModel.isAddScanModeActive.collectAsStateWithLifecycle()
    val cardTapFeedback by viewModel.cardTapFeedback.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    var nfcStatus by remember { mutableStateOf(NfcAdapterHelper.getHardwareStatus(context)) }
    var biometricCapability by remember { mutableStateOf(BiometricAuthHelper.checkCapability(context)) }
    var hceSupported by remember { mutableStateOf(NfcAdapterHelper.isHceSupported(context)) }
    var isDefaultHce by remember { mutableStateOf(NfcAdapterHelper.isDefaultHceService(context)) }

    var vaultUnlocked by remember { mutableStateOf(false) }
    var initialLockChecked by remember { mutableStateOf(false) }

    var showAddKeySheet by remember { mutableStateOf(false) }
    var prefillScannedTag by remember { mutableStateOf<ScannedNfcTag?>(null) }
    var editingKey by remember { mutableStateOf<DigitalKey?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    LaunchedEffect(securityPrefs.requireBiometricOnLaunch, biometricCapability) {
        if (!initialLockChecked) {
            initialLockChecked = true
            if (!securityPrefs.requireBiometricOnLaunch || biometricCapability != BiometricCapability.AVAILABLE) {
                vaultUnlocked = true
            } else if (activity != null) {
                BiometricAuthHelper.authenticate(
                    activity = activity,
                    title = context.getString(R.string.biometric_vault_title),
                    subtitle = context.getString(R.string.biometric_vault_subtitle),
                    onSuccess = { vaultUnlocked = true },
                    onError = {},
                    onCancelled = {},
                )
            }
        }
    }

    LaunchedEffect(cardTapFeedback) {
        when (val feedback = cardTapFeedback) {
            is CardTapFeedback.PendingBiometric -> {
                if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
                if (activity != null && biometricCapability == BiometricCapability.AVAILABLE) {
                    BiometricAuthHelper.authenticate(
                        activity = activity,
                        title = "Unlock ${feedback.key.name}",
                        subtitle = feedback.key.doorLocation,
                        onSuccess = {
                            viewModel.completePhysicalCardGrant(feedback.key, biometricUsed = true)
                            if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
                        },
                        onError = { err ->
                            viewModel.recordBiometricDeniedForCardTap(feedback.key, err)
                        },
                        onCancelled = {
                            viewModel.recordBiometricDeniedForCardTap(feedback.key, "Authentication cancelled")
                        },
                    )
                }
            }
            is CardTapFeedback.VerifiedGrant,
            is CardTapFeedback.AccessDenied,
            is CardTapFeedback.UnregisteredCard -> {
                if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
            }
            CardTapFeedback.Idle -> Unit
        }
    }

    DisposableEffect(lifecycleOwner, activity, isAddScanModeActive) {
        val nfcAdapter = NfcAdapter.getDefaultAdapter(context)
        val cardEmulation = if (nfcAdapter != null) {
            try {
                CardEmulation.getInstance(nfcAdapter)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val hceComponent = ComponentName(context, KeyVaultHceService::class.java)
        val pendingIntent = if (activity != null) {
            val nfcIntent = Intent(activity, activity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            PendingIntent.getActivity(activity, 0, nfcIntent, flags)
        } else {
            null
        }

        fun applyNfcMode() {
            nfcStatus = NfcAdapterHelper.getHardwareStatus(context)
            biometricCapability = BiometricAuthHelper.checkCapability(context)
            hceSupported = NfcAdapterHelper.isHceSupported(context)
            isDefaultHce = NfcAdapterHelper.isDefaultHceService(context)

            if (activity == null || nfcAdapter == null || !nfcAdapter.isEnabled) return

            if (isAddScanModeActive) {
                // Dedicated ReaderMode only while scanning a new physical card in AddKeySheet
                try {
                    cardEmulation?.unsetPreferredService(activity)
                } catch (_: Exception) {
                }
                try {
                    nfcAdapter.disableForegroundDispatch(activity)
                } catch (_: Exception) {
                }
                val flags = NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V
                nfcAdapter.enableReaderMode(
                    activity,
                    { tag ->
                        val parsed = NfcAdapterHelper.parseTag(tag)
                        activity.runOnUiThread {
                            if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
                            viewModel.onNfcTagScanned(parsed)
                        }
                    },
                    flags,
                    null,
                )
            } else {
                // Default mode: keep HCE active for external NFC door readers AND listen for physical card taps via ForegroundDispatch
                try {
                    nfcAdapter.disableReaderMode(activity)
                } catch (_: Exception) {
                }
                try {
                    cardEmulation?.setPreferredService(activity, hceComponent)
                } catch (_: Exception) {
                }
                if (pendingIntent != null) {
                    try {
                        nfcAdapter.enableForegroundDispatch(activity, pendingIntent, null, null)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        fun clearNfcMode() {
            if (activity == null || nfcAdapter == null) return
            try {
                nfcAdapter.disableReaderMode(activity)
            } catch (_: Exception) {
            }
            try {
                nfcAdapter.disableForegroundDispatch(activity)
            } catch (_: Exception) {
            }
            try {
                cardEmulation?.unsetPreferredService(activity)
            } catch (_: Exception) {
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> applyNfcMode()
                Lifecycle.Event.ON_PAUSE -> clearNfcMode()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            applyNfcMode()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            clearNfcMode()
        }
    }

    if (securityPrefs.requireBiometricOnLaunch && !vaultUnlocked && biometricCapability == BiometricCapability.AVAILABLE) {
        VaultLockedOverlay(
            onUnlockClick = {
                if (activity != null) {
                    BiometricAuthHelper.authenticate(
                        activity = activity,
                        title = context.getString(R.string.biometric_vault_title),
                        subtitle = context.getString(R.string.biometric_vault_subtitle),
                        onSuccess = { vaultUnlocked = true },
                        onError = {},
                        onCancelled = {},
                    )
                }
            },
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: VaultDestination.KEYS.route
    val currentDestination = VaultDestination.entries.firstOrNull { it.route == currentRoute }
        ?: VaultDestination.KEYS

    val openNfcSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_NFC_SETTINGS)
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    val openSecuritySettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS)
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    val handleArmOrDisarm: (DigitalKey) -> Unit = { targetKey ->
        if (armedSession?.key?.id == targetKey.id) {
            viewModel.disarmHce()
        } else if (targetKey.biometricRequired && activity != null) {
            if (biometricCapability == BiometricCapability.AVAILABLE) {
                BiometricAuthHelper.authenticate(
                    activity = activity,
                    title = "Arm ${targetKey.name}",
                    subtitle = "Verify identity to transmit NFC credential to ${targetKey.doorLocation}",
                    onSuccess = {
                        if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
                        viewModel.armKeyForHce(targetKey, biometricVerified = true)
                    },
                    onError = { err ->
                        viewModel.recordBiometricDeniedForCardTap(targetKey, err)
                    },
                    onCancelled = {},
                )
            } else {
                viewModel.recordBiometricDeniedForCardTap(
                    targetKey,
                    "Biometrics or screen lock must be enrolled in device Settings",
                )
            }
        } else {
            if (securityPrefs.vibrateOnNfcTap) triggerHaptic(context)
            viewModel.armKeyForHce(targetKey, biometricVerified = false)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentDestination) {
                                VaultDestination.KEYS -> stringResource(R.string.app_name)
                                VaultDestination.LOGS -> stringResource(R.string.nav_logs)
                                VaultDestination.SECURITY -> stringResource(R.string.nav_security)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        VaultDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentDestination == VaultDestination.KEYS) {
                    FloatingActionButton(
                        onClick = {
                            prefillScannedTag = null
                            showAddKeySheet = true
                        },
                        containerColor = EmeraldVault,
                        contentColor = Color(0xFF02261A),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("fab_add_key"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_key),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        VaultDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = VaultDestination.KEYS.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(VaultDestination.KEYS.route) {
                        KeysWalletScreen(
                            keysState = keysState,
                            selectedKeyId = selectedKeyId,
                            armedSession = armedSession,
                            remainingArmSeconds = remainingArmSeconds,
                            hceDurationSeconds = securityPrefs.hceArmDurationSeconds,
                            nfcStatus = nfcStatus,
                            cardTapFeedback = cardTapFeedback,
                            onSelectKey = { viewModel.selectKey(it.id) },
                            onArmOrDisarmKey = handleArmOrDisarm,
                            onToggleKeyActive = { viewModel.toggleKeyActive(it) },
                            onOpenKeyDetails = { editingKey = it },
                            onOpenAddKey = { scanned ->
                                prefillScannedTag = scanned
                                showAddKeySheet = true
                            },
                            onOpenNfcSettings = openNfcSettings,
                            onDismissFeedback = { viewModel.dismissCardTapFeedback() },
                            onRetryBiometricForCardTap = { key ->
                                if (activity != null) {
                                    BiometricAuthHelper.authenticate(
                                        activity = activity,
                                        title = "Unlock ${key.name}",
                                        subtitle = key.doorLocation,
                                        onSuccess = {
                                            viewModel.completePhysicalCardGrant(key, biometricUsed = true)
                                        },
                                        onError = { err ->
                                            viewModel.recordBiometricDeniedForCardTap(key, err)
                                        },
                                        onCancelled = {
                                            viewModel.recordBiometricDeniedForCardTap(key, "Cancelled")
                                        },
                                    )
                                }
                            },
                        )
                    }

                    composable(VaultDestination.LOGS.route) {
                        AccessLogsScreen(
                            logsState = logsState,
                            onClearLogs = { viewModel.clearLogs() },
                        )
                    }

                    composable(VaultDestination.SECURITY.route) {
                        SecuritySettingsScreen(
                            biometricCapability = biometricCapability,
                            nfcStatus = nfcStatus,
                            hceSupported = hceSupported,
                            isDefaultHceService = isDefaultHce,
                            securityPrefs = securityPrefs,
                            onToggleLaunchBiometric = { enabled ->
                                if (enabled && activity != null) {
                                    BiometricAuthHelper.authenticate(
                                        activity = activity,
                                        title = "Enable Vault Lock",
                                        subtitle = "Confirm identity to require biometrics at launch",
                                        onSuccess = { viewModel.setRequireBiometricOnLaunch(true) },
                                        onError = {},
                                        onCancelled = {},
                                    )
                                } else {
                                    viewModel.setRequireBiometricOnLaunch(false)
                                }
                            },
                            onSelectHceTimeout = { viewModel.setHceArmDurationSeconds(it) },
                            onToggleVibrate = { viewModel.setVibrateOnNfcTap(it) },
                            onOpenSecuritySettings = openSecuritySettings,
                            onOpenNfcSettings = openNfcSettings,
                        )
                    }
                }
            }
        }
    }

    if (showAddKeySheet) {
        AddKeySheet(
            nfcStatus = nfcStatus,
            scannedTag = lastScannedTagForAdd,
            initialScannedTag = prefillScannedTag,
            isSaving = isMutating,
            onSetAddScanMode = { viewModel.setAddScanMode(it) },
            onOpenNfcSettings = openNfcSettings,
            onDismiss = {
                showAddKeySheet = false
                prefillScannedTag = null
                viewModel.clearScannedTagForAdd()
            },
            onSaveKey = { name, door, uid, tech, category, accent, bio, defaultKey, notes ->
                viewModel.addKey(
                    name = name,
                    doorLocation = door,
                    nfcUid = uid,
                    techType = tech,
                    category = category,
                    accentColor = accent,
                    biometricRequired = bio,
                    setAsDefault = defaultKey,
                    notes = notes,
                ) { success ->
                    if (success) {
                        showAddKeySheet = false
                        prefillScannedTag = null
                        viewModel.clearScannedTagForAdd()
                    }
                }
            },
        )
    }

    val currentEditing = editingKey
    if (currentEditing != null) {
        KeyDetailSheet(
            key = currentEditing,
            isSaving = isMutating,
            onDismiss = { editingKey = null },
            onSaveChanges = { name, door, uid, tech, category, accent, bio, active, notes ->
                viewModel.updateKeyDetails(
                    keyId = currentEditing.id,
                    name = name,
                    doorLocation = door,
                    nfcUid = uid,
                    techType = tech,
                    category = category,
                    accentColor = accent,
                    biometricRequired = bio,
                    active = active,
                    notes = notes,
                ) { success ->
                    if (success) editingKey = null
                }
            },
            onSetAsDefault = {
                viewModel.setDefaultKey(currentEditing)
                editingKey = null
            },
            onDeleteKey = {
                viewModel.deleteKey(currentEditing) {
                    editingKey = null
                }
            },
        )
    }
}

@Composable
private fun VaultLockedOverlay(onUnlockClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            KeyVaultShieldGraphic(
                isAnimating = true,
                modifier = Modifier.size(140.dp),
            )
            Text(
                text = "KeyVault Locked",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Verify your identity to access your digital door keys and live access logs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onUnlockClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldVault,
                    contentColor = Color(0xFF02261A),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("unlock_vault_button"),
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Unlock with Biometrics",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun triggerHaptic(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45L)
            }
        }
    } catch (_: Exception) {
    }
}
