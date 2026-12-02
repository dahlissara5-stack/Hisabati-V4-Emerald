package com.example

import android.os.Bundle
import android.view.SoundEffectConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.DateUtils
import com.example.ui.components.GlobalSearchDialog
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
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SewingScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TreasuryScreen
import com.example.ui.theme.SandooqiTheme
import com.example.ui.viewmodel.MainNavTab
import com.example.ui.viewmodel.SandooqiViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SandooqiApp()
        }
    }
}

@Composable
fun SandooqiApp(viewModel: SandooqiViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showWelcome by remember { mutableStateOf(true) }
    val context = LocalContext.current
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

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    SandooqiTheme(
        darkTheme = state.settings.darkMode,
        themeStyle = state.settings.themeStyle,
        fontFamily = state.settings.fontFamily,
        appearanceStyle = state.settings.appearanceStyle
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (state.settings.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
        if (showWelcome) {
            WelcomeScreen(onEnter = { showWelcome = false })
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
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                SandooqiTopHeader(
                    currentYM = state.currentYM,
                    darkMode = state.settings.darkMode,
                    privacyMode = state.settings.privacyMode,
                    themeStyle = state.settings.themeStyle,
                    language = state.settings.language,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onTogglePrivacy = { viewModel.togglePrivacyMode() },
                    onOpenVoice = { viewModel.setVoiceDialog(true) },
                    onOpenSearch = { viewModel.setSearchDialog(true) }
                )
            },
            bottomBar = {
                SandooqiBottomNav(
                    selectedTab = state.selectedTab,
                    onSelectTab = { viewModel.selectTab(it) },
                    familyEntryOnlyMode = state.settings.familyEntryOnlyMode,
                    iconStyle = state.settings.iconStyle,
                    language = state.settings.language,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            },
            floatingActionButton = {
                if (!state.settings.familyEntryOnlyMode) {
                    FloatingActionButton(
                        onClick = { viewModel.setQuickAddSheet(true) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("quick_add_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة سريعة")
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
                    when (targetTab) {
                        MainNavTab.HOME -> HomeScreen(state = state, viewModel = viewModel)
                        MainNavTab.TREASURY -> TreasuryScreen(state = state, viewModel = viewModel)
                        MainNavTab.EXPENSES -> TransactionsHub(state = state, viewModel = viewModel)
                        MainNavTab.DEBTS -> DebtsScreen(state = state, viewModel = viewModel)
                        MainNavTab.BUDGET -> BudgetScreen(state = state, viewModel = viewModel)
                        MainNavTab.SEWING -> SewingScreen(state = state, viewModel = viewModel)
                        MainNavTab.REPORTS -> ToolsScreen(state = state, viewModel = viewModel)
                        MainNavTab.TOOLS -> ToolsScreen(state = state, viewModel = viewModel)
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
    val motif = when (tab) {
        MainNavTab.HOME -> Icons.Rounded.Dashboard
        MainNavTab.TREASURY -> Icons.Rounded.AccountBalance
        MainNavTab.EXPENSES -> Icons.Rounded.ShoppingCart
        MainNavTab.DEBTS -> Icons.Rounded.RequestQuote
        MainNavTab.BUDGET -> Icons.Rounded.Savings
        MainNavTab.SEWING -> Icons.Rounded.ContentCut
        MainNavTab.REPORTS -> Icons.Rounded.Insights
        MainNavTab.TOOLS -> Icons.Rounded.Tune
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    if (darkMode) listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    ) else listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 54.dp, y = 48.dp)
                .size(300.dp)
                .blur(30.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = if (darkMode) 0.10f else 0.08f),
                    CircleShape
                )
        )
        Icon(
            imageVector = motif,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (darkMode) 0.10f else 0.085f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 28.dp, y = 24.dp)
                .size(260.dp)
                .blur(18.dp)
                .alpha(0.95f)
        )
    }
}


@Composable
private fun TransactionsHub(
    state: com.example.ui.viewmodel.SandooqiUiState,
    viewModel: SandooqiViewModel
) {
    var showDebts by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showDebts,
                onClick = { showDebts = false },
                label = { Text("المصاريف") },
                leadingIcon = { Icon(Icons.Rounded.ShoppingBasket, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("transactions_expenses_tab")
            )
            FilterChip(
                selected = showDebts,
                onClick = { showDebts = true },
                label = { Text("الديون") },
                leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("transactions_debts_tab")
            )
        }
        if (showDebts) DebtsScreen(state = state, viewModel = viewModel)
        else ExpensesScreen(state = state, viewModel = viewModel)
    }
}
