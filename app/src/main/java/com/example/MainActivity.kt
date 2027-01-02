package com.example

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.notifications.RentDueReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.view.SoundEffectConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.fragment.app.FragmentActivity
import androidx.core.view.WindowCompat
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.DateUtils
import com.example.domain.MoneyFormat
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.AppContentSkeleton
import com.example.ui.components.MonthCloseDialog
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.QuickAddBottomSheet
import com.example.ui.components.SandooqiBottomNav
import com.example.ui.components.SandooqiTopHeader
import com.example.ui.components.VoiceEntryDialog
import com.example.ui.components.WelcomeScreen
import com.example.ui.theme.IncomeGreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FullRedesignHomeScreen
import com.example.ui.screens.FintechDashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SewingScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TreasuryScreen
import com.example.ui.theme.SandooqiTheme
import com.example.ui.theme.LocalSandooqiThemeKey
import com.example.ui.theme.SandooqiDesignProfiles
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                SandooqiApp()
                AppUpdatePromptHost()
            }
        }
    }
}

@Composable
fun SandooqiApp(viewModel: SandooqiViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(state.isInitialLoading, state.debts) {
        if (!state.isInitialLoading) RentDueReminderScheduler.scheduleAll(context, state.debts)
    }
    val profilePhotoFile = remember(context) { File(context.noBackupFilesDir, "profile_photo.img") }
    var profilePhotoPath by remember(profilePhotoFile) {
        mutableStateOf(profilePhotoFile.takeIf { it.exists() && it.length() > 0L }?.absolutePath)
    }
    val profilePhotoScope = rememberCoroutineScope()
    val removeProfilePhoto = {
        if (profilePhotoFile.exists() && !profilePhotoFile.delete()) {
            viewModel.showToast("تعذر إزالة الصورة الشخصية؛ حاول مرة أخرى")
        } else {
            profilePhotoPath = null
            viewModel.showToast("تمت إزالة الصورة الشخصية من هذا الهاتف")
        }
    }
    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            profilePhotoScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val tempFile = File(context.noBackupFilesDir, "profile_photo.tmp")
                        val previousFile = File(context.noBackupFilesDir, "profile_photo.previous")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                        } ?: error("تعذر فتح الصورة")
                        val newLength = tempFile.length()
                        if (newLength <= 0L) error("الصورة فارغة")
                        if (previousFile.exists()) previousFile.delete()
                        val hadPrevious = profilePhotoFile.exists()
                        if (hadPrevious && !profilePhotoFile.renameTo(previousFile)) {
                            error("تعذر تأمين الصورة الحالية قبل استبدالها")
                        }
                        try {
                            if (!tempFile.renameTo(profilePhotoFile)) {
                                tempFile.copyTo(profilePhotoFile, overwrite = true)
                                tempFile.delete()
                            }
                            check(profilePhotoFile.isFile && profilePhotoFile.length() == newLength) {
                                "تعذر التحقق من الصورة الجديدة"
                            }
                            previousFile.delete()
                        } catch (error: Exception) {
                            profilePhotoFile.delete()
                            if (hadPrevious && previousFile.exists()) previousFile.renameTo(profilePhotoFile)
                            throw error
                        }
                        profilePhotoFile.absolutePath
                    }
                }
                savedPath.onSuccess {
                    profilePhotoPath = it
                    viewModel.showToast("تم حفظ صورتك على هذا الهاتف فقط")
                }.onFailure {
                    viewModel.showToast("تعذر حفظ الصورة، حاول اختيار صورة أخرى")
                }
            }
        }
    }
    val welcomePreferences = remember(context) {
        context.getSharedPreferences("hisabati_ui", 0)
    }
    var showWelcome by remember(welcomePreferences) {
        mutableStateOf(!welcomePreferences.getBoolean("welcome_seen", false))
    }
    val clickSoundView = LocalView.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val biometricAvailable = remember(context, activity) {
        activity != null && runCatching {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.lockApp()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val onBiometricUnlock: (() -> Unit)? = if (biometricAvailable && activity != null) {
        {
            val prompt = BiometricPrompt(
                activity,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        viewModel.unlockAppWithBiometrics()
                    }

                    override fun onAuthenticationFailed() {
                        viewModel.showToast("لم يتم التعرف على البصمة، حاول مرة أخرى")
                    }
                }
            )
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("فتح حساباتي")
                .setSubtitle("تحقق من هويتك باستخدام بصمة أو وسيلة حيوية مسجلة")
                .setDescription("يمكنك أيضاً استخدام الرمز السري للتطبيق")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .setNegativeButtonText("استخدام الرمز السري")
                .build()
            prompt.authenticate(promptInfo)
        }
    } else null
    val snackbarHostState = remember { SnackbarHostState() }
    var bottomBarVisible by remember { mutableStateOf(true) }
    val bottomBarScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Match Orion's dock behavior: hide on a deliberate upward content scroll,
                // reveal on downward scroll, and ignore tiny touch jitter.
                when {
                    available.y < -10f -> bottomBarVisible = false
                    available.y > 10f -> bottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(state.selectedTab) {
        bottomBarVisible = true
    }


    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg.withOperationStatusSymbol())
            viewModel.clearToast()
        }
    }

    SandooqiTheme(
        darkTheme = state.settings.darkMode,
        themeStyle = state.settings.themeStyle,
        fontFamily = state.settings.fontFamily,
        appearanceStyle = state.settings.appearanceStyle
    ) {
        SideEffect {
            activity?.window?.let { window ->
                window.statusBarColor = Color.Transparent.toArgb()
                WindowCompat.getInsetsController(window, clickSoundView).apply {
                    isAppearanceLightStatusBars = !state.settings.darkMode
                    isAppearanceLightNavigationBars = !state.settings.darkMode
                }
            }
        }
        CompositionLocalProvider(
            LocalLayoutDirection provides if (state.settings.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
        if (showWelcome) {
            WelcomeScreen(onEnter = {
                welcomePreferences.edit().putBoolean("welcome_seen", true).apply()
                showWelcome = false
            })
            return@CompositionLocalProvider
        }

        if (state.isAppLocked) {
            PinLockOverlay(
                onUnlock = { viewModel.unlockApp(it) },
                onBiometricUnlock = onBiometricUnlock
            )
            return@CompositionLocalProvider
        }

        BackHandler(enabled = state.selectedTab != MainNavTab.TREASURY && !state.settings.familyEntryOnlyMode) {
            viewModel.selectTab(MainNavTab.TREASURY)
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(bottomBarScrollConnection)
                // Observe completed taps without consuming events from child controls.
                .pointerInput(state.settings.soundEnabled) {
                    if (state.settings.soundEnabled) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            val released = waitForUpOrCancellation(
                                pass = PointerEventPass.Initial
                            )
                            if (released != null) {
                                clickSoundView.playSoundEffect(SoundEffectConstants.CLICK)
                            }
                        }
                    }
                },
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.88f,
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            ),
                        label = "operation_feedback_success_entrance"
                    ) {
                        androidx.compose.material3.Snackbar(
                            snackbarData = snackbarData,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                }
            },
            topBar = {
                if (state.selectedTab == MainNavTab.HOME) {
                    val alertCount = state.dueTodayOrdersCount + state.lowStockMaterialsCount + state.billSpikes.size
                    SandooqiTopHeader(
                        privacyMode = state.settings.privacyMode,
                        onTogglePrivacy = { viewModel.togglePrivacyMode() },
                        darkMode = state.settings.darkMode,
                        onToggleDarkMode = { viewModel.toggleDarkMode() },
                        onOpenNotifications = {
                            viewModel.showToast(if (alertCount == 0) "لا توجد تنبيهات جديدة" else "لديك $alertCount تنبيهات: تسليمات اليوم والمخزون والفواتير")
                        },
                        onOpenProfile = { viewModel.selectTab(MainNavTab.TOOLS) },
                        profilePhotoPath = profilePhotoPath,
                        onPickProfilePhoto = {
                            profilePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        currentYM = state.currentYM,
                        alertCount = alertCount,
                        onOpenSearch = { viewModel.setSearchDialog(true) }
                    )
                }
            },
            bottomBar = {
                AnimatedVisibility(
                    // Keep navigation available while modal workflows are open.
                    visible = bottomBarVisible ||
                        state.showVoiceDialog ||
                        state.showSearchDialog ||
                        state.showMonthCloseDialog ||
                        state.showQuickAddSheet,
                    enter = fadeIn(tween(180)) + androidx.compose.animation.slideInVertically(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetY = { it }
                    ),
                    exit = fadeOut(tween(140)) + slideOutVertically(
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        targetOffsetY = { it }
                    ),
                    label = "smart_bottom_navigation"
                ) {
                    Column {
                    if (state.selectedTab == MainNavTab.SEWING && !state.settings.familyEntryOnlyMode) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shape = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current).cardShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ذمم الزبائن", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    Text(MoneyFormat.formatDzd(state.workshopSummary.clientReceivablesCents, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("المحصّل", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    Text(MoneyFormat.formatDzd(state.workshopSummary.collectedNetCents, false), modifier = if (state.settings.privacyMode) Modifier.blur(7.dp) else Modifier, color = IncomeGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        SandooqiBottomNav(
                            selectedTab = state.selectedTab,
                            onSelectTab = { viewModel.selectTab(it) },
                            familyEntryOnlyMode = state.settings.familyEntryOnlyMode,
                            iconStyle = state.settings.iconStyle,
                            language = state.settings.language,
                            modifier = Modifier.fillMaxWidth(0.98f).padding(vertical = 3.dp),
                            onQuickAdd = { viewModel.setQuickAddSheet(true) }
                        )
                    }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                SectionAtmosphereBackground(
                    tab = state.selectedTab,
                    darkMode = state.settings.darkMode
                )
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(durationMillis = 420, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(durationMillis = 420, easing = FastOutSlowInEasing)) { it / 18 })
                            .togetherWith(
                                fadeOut(tween(durationMillis = 260, easing = FastOutSlowInEasing))
                            )
                    },
                    label = "main_tab_transition"
                ) { targetTab ->
                    if (state.isInitialLoading && !state.isAppLocked) {
                        AppContentSkeleton()
                    } else {
                        when (targetTab) {
                        MainNavTab.HOME -> FullRedesignHomeScreen(state = state, viewModel = viewModel)
                        MainNavTab.TREASURY -> TreasuryScreen(state = state, viewModel = viewModel)
                        MainNavTab.EXPENSES -> TransactionsHub(state = state, viewModel = viewModel)
                        MainNavTab.DEBTS -> DebtsScreen(state = state, viewModel = viewModel)
                        MainNavTab.BUDGET -> BudgetScreen(state = state, viewModel = viewModel)
                        MainNavTab.SEWING -> SewingScreen(state = state, viewModel = viewModel)
                        MainNavTab.REPORTS -> ReportsScreen(state = state, viewModel = viewModel)
                            MainNavTab.TOOLS -> ToolsScreen(
                                state = state,
                                viewModel = viewModel,
                                profilePhotoPath = profilePhotoPath,
                                onPickProfilePhoto = {
                                    profilePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemoveProfilePhoto = removeProfilePhoto
                            )
                        }
                    }
                }
            }

            if (state.showVoiceDialog) {
                VoiceEntryDialog(
                    onDismiss = { viewModel.setVoiceDialog(false) },
                    onSubmit = { parsed, title, amtCents, mode, party, immediate ->
                        viewModel.applyVoiceEntry(parsed, title, amtCents, mode, party, immediate)
                    }
                )
            }

            if (state.showSearchDialog) {
                GlobalSearchDialog(
                    onSearch = { viewModel.searchAll(it) },
                    onNavigate = { viewModel.selectTab(it) },
                    onDismiss = { viewModel.setSearchDialog(false) }
                )
            }

            if (state.showMonthCloseDialog) {
                MonthCloseDialog(
                    currentYM = state.currentYM,
                    surplusCents = state.currentReport.family.balanceCents,
                    goals = state.goals,
                    privacyMode = state.settings.privacyMode,
                    onDismiss = { viewModel.setMonthCloseDialog(false) },
                    onConfirmClose = { goalId, pct -> viewModel.closeMonth(goalId, pct) }
                )
            }

            if (state.showQuickAddSheet) {
                QuickAddBottomSheet(
                    quickExpenses = state.settings.quickExpenses,
                    familyMembers = state.settings.familyMembers,
                    privacyMode = state.settings.privacyMode,
                    onDismiss = { viewModel.setQuickAddSheet(false) },
                    onQuickPreset = { viewModel.runQuickExpense(it) },
                    onAddExpense = { person, item, amtCents ->
                        if (person != null) {
                            viewModel.addFamilyExpense(person, item, amtCents)
                        } else {
                            viewModel.addGroceryExpense(
                                name = item,
                                qty = 1.0,
                                unit = "حبة",
                                unitPriceCents = amtCents,
                                category = "مشتريات",
                                dateISO = DateUtils.todayISO(),
                                isCredit = false,
                                shopOrCreditor = ""
                            )
                        }
                    },
                    onAddDebt = { creditor, item, amtCents ->
                        viewModel.addManualHomeDebt(
                            creditor = creditor,
                            item = item,
                            amountCents = amtCents,
                            dueISO = "",
                            activity = "مشتريات"
                        )
                    },
                    onAddIncome = { accountId, name, amtCents ->
                        viewModel.quickAddIncome(accountId, name, amtCents)
                    },
                    initialTab = when (state.selectedTab) {
                        MainNavTab.DEBTS -> 1
                        MainNavTab.TREASURY -> 2
                        else -> 0
                    }
                )
            }
        }
        }
    }
}


@Composable
private fun SectionAtmosphereBackground(
    tab: MainNavTab,
    darkMode: Boolean
) {
    // Derive section atmosphere from the active theme rather than fixed emerald/blue
    // constants, so switching any of the seven identities updates the whole app shell.
    val scheme = MaterialTheme.colorScheme
    val accent = when (tab) {
        MainNavTab.HOME -> scheme.primary
        MainNavTab.TREASURY -> scheme.secondary
        MainNavTab.EXPENSES -> scheme.error
        MainNavTab.DEBTS -> scheme.tertiary
        MainNavTab.BUDGET -> scheme.primary
        MainNavTab.SEWING -> scheme.secondary
        MainNavTab.REPORTS -> scheme.tertiary
        MainNavTab.TOOLS -> scheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        accent.copy(alpha = if (darkMode) 0.105f else 0.075f)
                    )
                )
            )
    )
}

@Composable
private fun TransactionsHub(
    state: com.example.ui.viewmodel.SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    Column(Modifier.fillMaxSize()) {
        val designProfile = SandooqiDesignProfiles.resolve(LocalSandooqiThemeKey.current)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = designProfile.navShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    MainNavTab.TREASURY to "الخزينة",
                    MainNavTab.EXPENSES to "المصاريف",
                    MainNavTab.DEBTS to "الديون",
                    MainNavTab.BUDGET to "الميزانية"
                ).forEach { (tab, label) ->
                    val selected = state.selectedTab == tab
                    Surface(
                        onClick = { viewModel.selectTab(tab) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp),
                        shape = designProfile.navItemShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = if (selected) 2.dp else 0.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        when (state.selectedTab) {
            MainNavTab.DEBTS -> DebtsScreen(state = state, viewModel = viewModel)
            else -> ExpensesScreen(state = state, viewModel = viewModel)
        }
    }
}

private fun String.withOperationStatusSymbol(): String {
    val normalized = trim()
    val errorMarkers = listOf(
        "تعذر", "خطأ", "فشل", "لم يتم", "غير كاف", "لا يمكن", "رفض", "غير صالح"
    )
    val successMarkers = listOf(
        "تم ", "تمت ", "بنجاح", "اكتمل", "اكتملت", "نجح", "نجحت"
    )
    return when {
        errorMarkers.any { normalized.contains(it, ignoreCase = true) } -> "❌ $normalized"
        successMarkers.any { normalized.contains(it, ignoreCase = true) } -> "✅ $normalized"
        else -> normalized
    }
}
