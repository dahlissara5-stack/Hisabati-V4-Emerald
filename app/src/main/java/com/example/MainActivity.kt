package com.example

import android.os.Bundle
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import android.view.SoundEffectConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.FintechDashboardScreen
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

        // Preserve the previous fatal exception handler while saving a private diagnostic
        // report. The next launch shows the report before creating the ViewModel/database.
        val crashFile = File(filesDir, "hisabati_last_crash.txt")
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                crashFile.writeText(
                    "حساباتي V4 Emerald startup crash\n" +
                        "Thread: ${thread.name}\n" +
                        Log.getStackTraceString(throwable)
                )
            }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }

        enableEdgeToEdge()
        setContent {
            var savedCrash by remember {
                mutableStateOf(crashFile.takeIf { it.isFile }?.let {
                    runCatching { it.readText() }.getOrNull()
                })
            }
            val report = savedCrash
            if (report != null) {
                CrashReportScreen(
                    report = report,
                    onContinue = {
                        crashFile.delete()
                        savedCrash = null
                    }
                )
            } else {
                SandooqiApp()
            }
        }
    }
}

@Composable
private fun CrashReportScreen(
    report: String,
    onContinue: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var schemaReport by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F0FA))
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "تم حفظ تقرير توقف التطبيق",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "انسخ التقرير وأرسله في المحادثة حتى أحدد سبب الانهيار. لن يتم حذف بياناتك.",
            style = MaterialTheme.typography.bodyMedium
        )
        Button(
            onClick = { clipboard.setText(AnnotatedString(report)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("نسخ تقرير العطل")
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color.White
        ) {
            Text(
                text = report.take(12000),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Button(
            onClick = { schemaReport = readDatabaseSchemaSafely(context) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("فحص هيكل قاعدة البيانات بأمان")
        }
        schemaReport?.let { schema ->
            Text(
                text = "هذا التقرير يحتوي أسماء الجداول والأعمدة فقط، ولا يحتوي سجلاتك أو مبالغك.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = { clipboard.setText(AnnotatedString(schema)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("نسخ تقرير هيكل قاعدة البيانات")
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White
            ) {
                Text(
                    text = schema.take(18000),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("متابعة فتح التطبيق")
        }
    }
}


private fun readDatabaseSchemaSafely(context: android.content.Context): String {
    val databaseFile = context.getDatabasePath("sandooqi_local.db")
    if (!databaseFile.exists()) {
        return "لم يتم العثور على ملف قاعدة البيانات: sandooqi_local.db"
    }

    return runCatching {
        val database = SQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        try {
            buildString {
                appendLine("Hisabati database structure report")
                database.rawQuery("PRAGMA user_version", null).use { cursor ->
                    if (cursor.moveToFirst()) appendLine("user_version=${cursor.getInt(0)}")
                }
                database.rawQuery(
                    "SELECT type, name, sql FROM sqlite_master WHERE type IN ('table','index','trigger') AND name NOT LIKE 'sqlite_%' ORDER BY type, name",
                    null
                ).use { objects ->
                    while (objects.moveToNext()) {
                        val type = objects.getString(0)
                        val name = objects.getString(1)
                        val sql = objects.getString(2).orEmpty()
                        appendLine()
                        appendLine("$type: $name")
                        if (sql.isNotBlank()) appendLine(sql)
                        if (type == "table") {
                            val safeName = name.replace("\\"", "\\"\\"")
                            database.rawQuery("PRAGMA table_info(\"$safeName\")", null).use { columns ->
                                while (columns.moveToNext()) {
                                    val columnName = columns.getString(1)
                                    val columnType = columns.getString(2)
                                    val notNull = columns.getInt(3)
                                    val defaultValue = if (columns.isNull(4)) "NULL" else columns.getString(4)
                                    val primaryKey = columns.getInt(5)
                                    appendLine("  column=$columnName type=$columnType notNull=$notNull default=$defaultValue pk=$primaryKey")
                                }
                            }
                            database.rawQuery("PRAGMA foreign_key_list(\"$safeName\")", null).use { keys ->
                                while (keys.moveToNext()) {
                                    appendLine("  foreignKey table=${keys.getString(2)} from=${keys.getString(3)} to=${keys.getString(4)}")
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            database.close()
        }
    }.getOrElse { error ->
        "تعذر قراءة هيكل قاعدة البيانات بأمان: ${error.javaClass.simpleName}: ${error.message.orEmpty()}"
    }
}

@Composable
fun SandooqiApp(viewModel: SandooqiViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
                if (state.selectedTab == MainNavTab.HOME) {
                    SandooqiTopHeader(
                        privacyMode = state.settings.privacyMode,
                        onTogglePrivacy = { viewModel.togglePrivacyMode() },
                        darkMode = state.settings.darkMode,
                        onToggleDarkMode = { viewModel.toggleDarkMode() },
                        onOpenNotifications = {
                            val count = state.dueTodayOrdersCount + state.lowStockMaterialsCount + state.billSpikes.size
                            viewModel.showToast(if (count == 0) "لا توجد تنبيهات جديدة" else "لديك $count تنبيهات: تسليمات اليوم والمخزون والفواتير")
                        },
                        onOpenProfile = { viewModel.selectTab(MainNavTab.TOOLS) }
                    )
                }
            },
            bottomBar = {
                Column {
                    if (state.selectedTab == MainNavTab.SEWING && !state.settings.familyEntryOnlyMode) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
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
                    SandooqiBottomNav(
                        selectedTab = state.selectedTab,
                        onSelectTab = { viewModel.selectTab(it) },
                        familyEntryOnlyMode = state.settings.familyEntryOnlyMode,
                        iconStyle = state.settings.iconStyle,
                        language = state.settings.language,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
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
                        MainNavTab.HOME -> FintechDashboardScreen(state = state, viewModel = viewModel)
                        MainNavTab.TREASURY -> TreasuryScreen(state = state, viewModel = viewModel)
                        MainNavTab.EXPENSES -> TransactionsHub(state = state, viewModel = viewModel)
                        MainNavTab.DEBTS -> DebtsScreen(state = state, viewModel = viewModel)
                        MainNavTab.BUDGET -> BudgetScreen(state = state, viewModel = viewModel)
                        MainNavTab.SEWING -> SewingScreen(state = state, viewModel = viewModel)
                        MainNavTab.REPORTS -> ReportsScreen(state = state, viewModel = viewModel)
                            MainNavTab.TOOLS -> ToolsScreen(state = state, viewModel = viewModel)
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
    val accent = when (tab) {
        MainNavTab.HOME -> Color(0xFF087B59)
        MainNavTab.TREASURY -> Color(0xFF006BFF)
        MainNavTab.EXPENSES -> Color(0xFF006BFF)
        MainNavTab.DEBTS -> Color(0xFF006BFF)
        MainNavTab.BUDGET -> Color(0xFF12BFA0)
        MainNavTab.SEWING -> Color(0xFF8B5CF6)
        MainNavTab.REPORTS -> Color(0xFFFFB000)
        MainNavTab.TOOLS -> Color(0xFF64748B)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        accent.copy(alpha = if (darkMode) 0.055f else 0.035f)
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
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                MainNavTab.TREASURY to "الخزينة",
                MainNavTab.EXPENSES to "المصاريف",
                MainNavTab.DEBTS to "الديون",
                MainNavTab.BUDGET to "تنظيم الميزانية"
            ).forEach { (tab, label) ->
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    label = { Text(label, fontWeight = FontWeight.Medium, maxLines = 1) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                )
            }
        }
        when (state.selectedTab) {
            MainNavTab.DEBTS -> DebtsScreen(state = state, viewModel = viewModel)
            else -> ExpensesScreen(state = state, viewModel = viewModel)
        }
    }
}
