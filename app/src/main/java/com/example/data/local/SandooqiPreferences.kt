package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.BudgetEnvelopeItem
import com.example.domain.CatalogDefaults
import com.example.domain.CatalogProduct
import com.example.domain.QuickExpensePreset
import com.example.domain.SewingMachine
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.CancellationException

private val Context.sandooqiDataStore by preferencesDataStore(name = "sandooqi_prefs")

data class SandooqiSettings(
    val darkMode: Boolean = true,
    val language: String = "ar",
    val privacyMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val monthlyFamilyBudgetCents: Long = 40_000_00L,
    val weeklyFamilyBudgetCents: Long = 0L,
    val marketBudgetCents: Long = 15_000_00L,
    val meterPriceCents: Long = 300_00L,
    val threadPriceCents: Long = 100_00L,
    val personalOpeningCents: Long = 0L,
    val sewingOpeningCents: Long = 0L,
    val appPin: String = "1234",
    val appLockEnabled: Boolean = false,
    val familyEntryOnlyMode: Boolean = false,
    val activeFamilyMember: String = "إسلام",
    val familyMembers: List<String> = listOf("إسلام", "محمد", "يوسف", "نعيمة"),
    val quickExpenses: List<QuickExpensePreset> = CatalogDefaults.defaultQuickExpenses,
    val customProducts: List<CatalogProduct> = emptyList(),
    val budgetEnvelopes: List<BudgetEnvelopeItem> = CatalogDefaults.defaultBudgetEnvelopes,
    val sewingMachines: List<SewingMachine> = emptyList(),
    val customDebtActivities: List<String> = emptyList(),
    val customFamilyExpensePurposes: List<String> = emptyList(),
    val themeStyle: String = "emerald",
    val fontFamily: String = "cairo",
    val iconStyle: String = "modern",
    val appearanceStyle: String = "modern",
    val homeLayoutStyle: String = "modern"
)

class SandooqiPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTOMATIC_DRIVE_BACKUP_ENABLED = booleanPreferencesKey("automatic_drive_backup_enabled")
        val AUTOMATIC_DRIVE_BACKUP_STATUS = stringPreferencesKey("automatic_drive_backup_status")
        val AUTOMATIC_DRIVE_BACKUP_LAST_SUCCESS = longPreferencesKey("automatic_drive_backup_last_success")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_STYLE = stringPreferencesKey("theme_style_v2")
        val THEME_TEAL_MIGRATED = booleanPreferencesKey("theme_teal_legacy_migrated")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_ALEXANDRIA_MIGRATED = booleanPreferencesKey("font_alexandria_default_migrated")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val APPEARANCE_STYLE = stringPreferencesKey("appearance_style")
        val HOME_LAYOUT_STYLE = stringPreferencesKey("home_layout_style")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MONTHLY_FAMILY_BUDGET = longPreferencesKey("monthly_family_budget_cents")
        val WEEKLY_FAMILY_BUDGET = longPreferencesKey("weekly_family_budget_cents")
        val MARKET_BUDGET = longPreferencesKey("market_budget_cents")
        val METER_PRICE = longPreferencesKey("meter_price_cents")
        val THREAD_PRICE = longPreferencesKey("thread_price_cents")
        val PERSONAL_OPENING = longPreferencesKey("personal_opening_cents")
        val SEWING_OPENING = longPreferencesKey("sewing_opening_cents")
        val APP_PIN = stringPreferencesKey("app_pin")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val FAMILY_ENTRY_ONLY = booleanPreferencesKey("family_entry_only")
        val ACTIVE_FAMILY_MEMBER = stringPreferencesKey("active_family_member")
        val FAMILY_MEMBERS = stringPreferencesKey("family_members_csv")
        val QUICK_EXPENSES_JSON = stringPreferencesKey("quick_expenses_json")
        val CUSTOM_PRODUCTS_JSON = stringPreferencesKey("custom_products_json")
        val BUDGET_ENVELOPES_JSON = stringPreferencesKey("budget_envelopes_json")
        val SEWING_MACHINES_JSON = stringPreferencesKey("sewing_machines_json")
        val CUSTOM_DEBT_ACTIVITIES = stringPreferencesKey("custom_debt_activities_csv")
        val CUSTOM_FAMILY_EXPENSE_PURPOSES_JSON = stringPreferencesKey("custom_family_expense_purposes_json")
    }

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val quickAdapter = moshi.adapter<List<QuickExpensePreset>>(
        Types.newParameterizedType(List::class.java, QuickExpensePreset::class.java)
    )
    private val productsAdapter = moshi.adapter<List<CatalogProduct>>(
        Types.newParameterizedType(List::class.java, CatalogProduct::class.java)
    )
    private val envelopesAdapter = moshi.adapter<List<BudgetEnvelopeItem>>(
        Types.newParameterizedType(List::class.java, BudgetEnvelopeItem::class.java)
    )

    private val sewingMachinesAdapter = moshi.adapter<List<SewingMachine>>(Types.newParameterizedType(List::class.java, SewingMachine::class.java))
    private val familyPurposesAdapter = moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    val settingsFlow: Flow<SandooqiSettings> = context.sandooqiDataStore.data
        .onStart {
            context.sandooqiDataStore.edit { prefs ->
                if (prefs[Keys.FONT_ALEXANDRIA_MIGRATED] != true) {
                    prefs[Keys.FONT_FAMILY] = "alexandria"
                    prefs[Keys.FONT_ALEXANDRIA_MIGRATED] = true
                }
                // "teal" previously stored a gold/charcoal palette. Preserve that
                // appearance under a legacy key before assigning "teal" its new identity.
                if (prefs[Keys.THEME_TEAL_MIGRATED] != true) {
                    if (prefs[Keys.THEME_STYLE] == "teal") {
                        prefs[Keys.THEME_STYLE] = "legacy_gold_charcoal"
                    }
                    prefs[Keys.THEME_TEAL_MIGRATED] = true
                }
            }
        }
        .map { prefs ->
        val rawMembers = prefs[Keys.FAMILY_MEMBERS] ?: "إسلام,محمد,يوسف,نعيمة"
        val members = rawMembers.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("إسلام", "محمد", "يوسف", "نعيمة") }

        val quickList = prefs[Keys.QUICK_EXPENSES_JSON]?.let { raw ->
            runCatching { quickAdapter.fromJson(raw) }.getOrNull()
        } ?: CatalogDefaults.defaultQuickExpenses

        val customList = prefs[Keys.CUSTOM_PRODUCTS_JSON]?.let { raw ->
            runCatching { productsAdapter.fromJson(raw) }.getOrNull()
        } ?: emptyList()

        val envelopesList = prefs[Keys.BUDGET_ENVELOPES_JSON]?.let { raw ->
            runCatching { envelopesAdapter.fromJson(raw) }.getOrNull()
        } ?: CatalogDefaults.defaultBudgetEnvelopes

        val machinesList = prefs[Keys.SEWING_MACHINES_JSON]?.let { raw -> runCatching { sewingMachinesAdapter.fromJson(raw) }.getOrNull() } ?: emptyList()
        val customDebtActs = (prefs[Keys.CUSTOM_DEBT_ACTIVITIES] ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val customFamilyPurposes = (prefs[Keys.CUSTOM_FAMILY_EXPENSE_PURPOSES_JSON]?.let { raw ->
            runCatching { familyPurposesAdapter.fromJson(raw) }.getOrNull()
        } ?: emptyList()).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        SandooqiSettings(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            language = (prefs[Keys.LANGUAGE] ?: "ar").takeIf { it in setOf("ar", "fr", "en") } ?: "ar",
            privacyMode = prefs[Keys.PRIVACY_MODE] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            monthlyFamilyBudgetCents = prefs[Keys.MONTHLY_FAMILY_BUDGET] ?: 40_000_00L,
            weeklyFamilyBudgetCents = prefs[Keys.WEEKLY_FAMILY_BUDGET] ?: 0L,
            marketBudgetCents = prefs[Keys.MARKET_BUDGET] ?: 15_000_00L,
            meterPriceCents = prefs[Keys.METER_PRICE] ?: 300_00L,
            threadPriceCents = prefs[Keys.THREAD_PRICE] ?: 100_00L,
            personalOpeningCents = prefs[Keys.PERSONAL_OPENING] ?: 0L,
            sewingOpeningCents = prefs[Keys.SEWING_OPENING] ?: 0L,
            appPin = prefs[Keys.APP_PIN] ?: "1234",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            familyEntryOnlyMode = prefs[Keys.FAMILY_ENTRY_ONLY] ?: false,
            activeFamilyMember = prefs[Keys.ACTIVE_FAMILY_MEMBER] ?: members.first(),
            familyMembers = members,
            quickExpenses = quickList,
            customProducts = customList,
            budgetEnvelopes = envelopesList,
            customDebtActivities = customDebtActs,
            customFamilyExpensePurposes = customFamilyPurposes,
            sewingMachines = machinesList,
            fontFamily = prefs[Keys.FONT_FAMILY] ?: "cairo",
            iconStyle = prefs[Keys.ICON_STYLE] ?: "modern",
            appearanceStyle = prefs[Keys.APPEARANCE_STYLE] ?: "modern",
            homeLayoutStyle = (prefs[Keys.HOME_LAYOUT_STYLE] ?: "modern").takeIf { it in setOf("modern", "circular") } ?: "modern",
            // Use the approved emerald + electric-blue identity. The previous default
            // was violet; migrate that legacy value to the user's requested palette.
            themeStyle = when (val savedTheme = prefs[Keys.THEME_STYLE]) {
                null, "violet" -> "emerald"
                else -> savedTheme
            }
        )
    }

    suspend fun isAutomaticDriveBackupEnabled(): Boolean =
        context.sandooqiDataStore.data.map { it[Keys.AUTOMATIC_DRIVE_BACKUP_ENABLED] ?: false }.first()

    suspend fun setAutomaticDriveBackupEnabled(enabled: Boolean) {
        context.sandooqiDataStore.edit { it[Keys.AUTOMATIC_DRIVE_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutomaticDriveBackupStatus(status: String) {
        context.sandooqiDataStore.edit { it[Keys.AUTOMATIC_DRIVE_BACKUP_STATUS] = status }
    }

    suspend fun setAutomaticDriveBackupSuccess(timestamp: Long) {
        context.sandooqiDataStore.edit {
            it[Keys.AUTOMATIC_DRIVE_BACKUP_LAST_SUCCESS] = timestamp
            it[Keys.AUTOMATIC_DRIVE_BACKUP_STATUS] = "ready"
        }
    }

    suspend fun getAutomaticDriveBackupStatus(): String =
        context.sandooqiDataStore.data.map { it[Keys.AUTOMATIC_DRIVE_BACKUP_STATUS] ?: "off" }.first()

    suspend fun getAutomaticDriveBackupLastSuccess(): Long? =
        context.sandooqiDataStore.data.map { it[Keys.AUTOMATIC_DRIVE_BACKUP_LAST_SUCCESS] }.first()

    suspend fun setLanguage(language: String) {
        val safeLanguage = language.takeIf { it in setOf("ar", "fr", "en") } ?: "ar"
        context.sandooqiDataStore.edit { it[Keys.LANGUAGE] = safeLanguage }
    }

    suspend fun toggleDarkMode() {
        context.sandooqiDataStore.edit { it[Keys.DARK_MODE] = !(it[Keys.DARK_MODE] ?: false) }
    }

    suspend fun setThemeStyle(style: String) {
        context.sandooqiDataStore.edit { it[Keys.THEME_STYLE] = style }
    }

    suspend fun setIconStyle(style: String) {
        val safeStyle = style.takeIf { it in setOf("modern", "dynamic", "rounded", "outlined") } ?: "modern"
        context.sandooqiDataStore.edit { it[Keys.ICON_STYLE] = safeStyle }
    }

    suspend fun setHomeLayoutStyle(style: String) {
        val safeStyle = style.takeIf { it in setOf("modern", "circular") } ?: "modern"
        context.sandooqiDataStore.edit { it[Keys.HOME_LAYOUT_STYLE] = safeStyle }
    }

    suspend fun setAppearanceStyle(style: String) {
        val safeStyle = style.takeIf { it in setOf("modern", "soft", "compact") } ?: "modern"
        context.sandooqiDataStore.edit { it[Keys.APPEARANCE_STYLE] = safeStyle }
    }

    suspend fun setFontFamily(font: String) {
        val safeFont = font.takeIf { it in setOf("ibm_plex", "cairo", "tajawal", "alexandria", "andalus") } ?: "cairo"
        context.sandooqiDataStore.edit { it[Keys.FONT_FAMILY] = safeFont }
    }

    suspend fun togglePrivacyMode() {
        context.sandooqiDataStore.edit { it[Keys.PRIVACY_MODE] = !(it[Keys.PRIVACY_MODE] ?: false) }
    }

    suspend fun toggleSound() {
        context.sandooqiDataStore.edit { it[Keys.SOUND_ENABLED] = !(it[Keys.SOUND_ENABLED] ?: true) }
    }

    suspend fun setMonthlyFamilyBudget(cents: Long) {
        context.sandooqiDataStore.edit { it[Keys.MONTHLY_FAMILY_BUDGET] = cents.coerceAtLeast(0L) }
    }

    suspend fun setWeeklyFamilyBudget(cents: Long) {
        context.sandooqiDataStore.edit { it[Keys.WEEKLY_FAMILY_BUDGET] = cents.coerceAtLeast(0L) }
    }

    suspend fun setMarketBudget(cents: Long) {
        context.sandooqiDataStore.edit { it[Keys.MARKET_BUDGET] = cents.coerceAtLeast(0L) }
    }

    suspend fun setSewingRates(meterCents: Long, threadCents: Long) {
        context.sandooqiDataStore.edit {
            it[Keys.METER_PRICE] = meterCents.coerceAtLeast(100L)
            it[Keys.THREAD_PRICE] = threadCents.coerceAtLeast(100L)
        }
    }

    suspend fun setAccountOpenings(personalCents: Long, sewingCents: Long) {
        context.sandooqiDataStore.edit {
            it[Keys.PERSONAL_OPENING] = personalCents.coerceAtLeast(0L)
            it[Keys.SEWING_OPENING] = sewingCents.coerceAtLeast(0L)
        }
    }

    suspend fun setPin(pin: String, lockEnabled: Boolean) {
        context.sandooqiDataStore.edit {
            it[Keys.APP_PIN] = pin
            it[Keys.APP_LOCK_ENABLED] = lockEnabled
        }
    }

    suspend fun setFamilyEntryOnlyMode(enabled: Boolean, activeMember: String? = null) {
        context.sandooqiDataStore.edit {
            it[Keys.FAMILY_ENTRY_ONLY] = enabled
            if (activeMember != null) it[Keys.ACTIVE_FAMILY_MEMBER] = activeMember
        }
    }

    suspend fun setActiveFamilyMember(name: String) {
        context.sandooqiDataStore.edit { it[Keys.ACTIVE_FAMILY_MEMBER] = name }
    }

    suspend fun updateFamilyMembers(members: List<String>) {
        val cleaned = members.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isNotEmpty()) {
            context.sandooqiDataStore.edit {
                it[Keys.FAMILY_MEMBERS] = cleaned.joinToString(",")
            }
        }
    }

    suspend fun updateQuickExpenses(items: List<QuickExpensePreset>) {
        context.sandooqiDataStore.edit {
            it[Keys.QUICK_EXPENSES_JSON] = quickAdapter.toJson(items)
        }
    }

    suspend fun updateCustomProducts(items: List<CatalogProduct>) {
        context.sandooqiDataStore.edit {
            it[Keys.CUSTOM_PRODUCTS_JSON] = productsAdapter.toJson(items)
        }
    }

    suspend fun updateBudgetEnvelopes(items: List<BudgetEnvelopeItem>) {
        context.sandooqiDataStore.edit {
            it[Keys.BUDGET_ENVELOPES_JSON] = envelopesAdapter.toJson(items)
        }
    }

    suspend fun updateSewingMachines(transform: (List<SewingMachine>) -> List<SewingMachine>): Boolean {
        return try {
            context.sandooqiDataStore.edit { prefs ->
                val raw = prefs[Keys.SEWING_MACHINES_JSON]
                val current = if (raw == null) emptyList() else sewingMachinesAdapter.fromJson(raw) ?: error("تعذر قراءة بيانات الماكينات")
                prefs[Keys.SEWING_MACHINES_JSON] = sewingMachinesAdapter.toJson(transform(current))
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
    suspend fun updateCustomDebtActivities(items: List<String>) {
        val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        context.sandooqiDataStore.edit {
            it[Keys.CUSTOM_DEBT_ACTIVITIES] = cleaned.joinToString(",")
        }
    }

    suspend fun updateCustomFamilyExpensePurposes(items: List<String>) {
        val cleaned = items.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        context.sandooqiDataStore.edit {
            it[Keys.CUSTOM_FAMILY_EXPENSE_PURPOSES_JSON] = familyPurposesAdapter.toJson(cleaned)
        }
    }

    suspend fun applySettings(settings: SandooqiSettings) {
        context.sandooqiDataStore.edit {
            it[Keys.DARK_MODE] = settings.darkMode
            it[Keys.PRIVACY_MODE] = settings.privacyMode
            it[Keys.SOUND_ENABLED] = settings.soundEnabled
            it[Keys.MONTHLY_FAMILY_BUDGET] = settings.monthlyFamilyBudgetCents
            it[Keys.WEEKLY_FAMILY_BUDGET] = settings.weeklyFamilyBudgetCents
            it[Keys.MARKET_BUDGET] = settings.marketBudgetCents
            it[Keys.METER_PRICE] = settings.meterPriceCents
            it[Keys.THREAD_PRICE] = settings.threadPriceCents
            it[Keys.PERSONAL_OPENING] = settings.personalOpeningCents
            it[Keys.SEWING_OPENING] = settings.sewingOpeningCents
            it[Keys.APP_PIN] = settings.appPin
            it[Keys.APP_LOCK_ENABLED] = settings.appLockEnabled
            it[Keys.FAMILY_ENTRY_ONLY] = settings.familyEntryOnlyMode
            it[Keys.ACTIVE_FAMILY_MEMBER] = settings.activeFamilyMember
            it[Keys.FAMILY_MEMBERS] = settings.familyMembers.joinToString(",")
            it[Keys.QUICK_EXPENSES_JSON] = quickAdapter.toJson(settings.quickExpenses)
            it[Keys.CUSTOM_PRODUCTS_JSON] = productsAdapter.toJson(settings.customProducts)
            it[Keys.BUDGET_ENVELOPES_JSON] = envelopesAdapter.toJson(settings.budgetEnvelopes)
            it[Keys.SEWING_MACHINES_JSON] = sewingMachinesAdapter.toJson(settings.sewingMachines)
            it[Keys.CUSTOM_DEBT_ACTIVITIES] = settings.customDebtActivities.joinToString(",")
            it[Keys.CUSTOM_FAMILY_EXPENSE_PURPOSES_JSON] = familyPurposesAdapter.toJson(settings.customFamilyExpensePurposes)
            it[Keys.THEME_STYLE] = settings.themeStyle
            it[Keys.FONT_FAMILY] = settings.fontFamily
            it[Keys.ICON_STYLE] = settings.iconStyle
            it[Keys.APPEARANCE_STYLE] = settings.appearanceStyle
            it[Keys.HOME_LAYOUT_STYLE] = settings.homeLayoutStyle
        }
    }
}
