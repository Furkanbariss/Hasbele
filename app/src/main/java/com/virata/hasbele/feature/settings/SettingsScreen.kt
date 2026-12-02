package com.virata.hasbele.feature.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.virata.hasbele.R
import com.virata.hasbele.core.domain.model.AppSettings
import com.virata.hasbele.core.domain.model.ThemeMode
import com.virata.hasbele.core.domain.reminder.ReminderTime
import com.virata.hasbele.core.ui.BeadStyles
import com.virata.hasbele.core.ui.components.AdsConsentDialog
import com.virata.hasbele.core.ui.components.DetailTopBar
import com.virata.hasbele.core.ui.components.NativeAdSlot
import com.virata.hasbele.core.ui.components.SectionTitle
import com.virata.hasbele.core.ui.components.findActivity
import com.virata.hasbele.core.ui.components.rememberNativeAdSlot
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val settings by viewModel.settings.collectAsState()
    val privacyOptionsRequired by viewModel.privacyOptionsRequired.collectAsState()
    val view = LocalView.current
    val context = LocalContext.current
    val is24HourFormat = DateFormat.is24HourFormat(context)
    var notificationPermissionDenied by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = view.context.findActivity() as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                if (hasNotificationPermission(context)) {
                    notificationPermissionDenied = false
                }
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            notificationPermissionDenied = false
            viewModel.onReminderEnabledChange(true)
        } else {
            viewModel.onReminderEnabledChange(false)
            val activity = view.context.findActivity()
            notificationPermissionDenied =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS,
                )
        }
    }

    SettingsScreen(
        settings = settings,
        privacyOptionsRequired = privacyOptionsRequired,
        onBack = onBack,
        onSoundChange = viewModel::onSoundChange,
        onHapticsChange = viewModel::onHapticsChange,
        onVolumeKeysChange = viewModel::onVolumeKeysChange,
        onKeepScreenOnChange = viewModel::onKeepScreenOnChange,
        onThemeChange = viewModel::onThemeChange,
        onBeadStyleChange = viewModel::onBeadStyleChange,
        onAdsConsentGiven = viewModel::onAdsConsentGiven,
        onAdsConsentDenied = viewModel::onAdsConsentDenied,
        onPrivacyOptions = { viewModel.onPrivacyOptions(view.context.findActivity()) },
        onShowToursAgain = viewModel::onShowToursAgain,
        onReminderEnabledChange = { enabled ->
            if (!enabled) {
                notificationPermissionDenied = false
                viewModel.onReminderEnabledChange(false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    notificationPermissionDenied = true
                } else {
                    notificationPermissionDenied = false
                    viewModel.onReminderEnabledChange(true)
                }
            } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                notificationPermissionDenied = true
            } else {
                notificationPermissionDenied = false
                viewModel.onReminderEnabledChange(true)
            }
        },
        onReminderTimeChange = viewModel::onReminderTimeChange,
        notificationPermissionDenied = notificationPermissionDenied,
        onOpenNotificationSettings = { openNotificationSettings(context) },
        is24HourFormat = is24HourFormat,
        adSlot = rememberNativeAdSlot(
            adsController = viewModel.adsController,
            enabled = settings.adsAllowed,
            allowConsentForm = true,
        ),
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    privacyOptionsRequired: Boolean,
    onBack: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onVolumeKeysChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onBeadStyleChange: (String) -> Unit,
    onAdsConsentGiven: () -> Unit,
    onAdsConsentDenied: () -> Unit,
    onPrivacyOptions: () -> Unit,
    onShowToursAgain: () -> Unit = {},
    onReminderEnabledChange: (Boolean) -> Unit = {},
    onReminderTimeChange: (Int) -> Unit = {},
    notificationPermissionDenied: Boolean = false,
    onOpenNotificationSettings: () -> Unit = {},
    is24HourFormat: Boolean = true,
    adSlot: NativeAdSlot? = null,
) {
    var askAdsConsent by rememberSaveable { mutableStateOf(false) }
    var pickReminderTime by rememberSaveable { mutableStateOf(false) }
    val formattedReminderTime = formatReminderTime(settings.reminderMinuteOfDay, is24HourFormat)

    // Gizlilik politikası, değerlendirme ve sürüm Hakkında sayfasındadır; burada yalnız ayarlar durur.
    Scaffold(
        topBar = {
            DetailTopBar(title = stringResource(R.string.screen_settings), onBack = onBack)
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item { SectionTitle(stringResource(R.string.settings_section_feedback)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_sound),
                    checked = settings.soundEnabled,
                    onChange = onSoundChange,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_vibration),
                    checked = settings.hapticsEnabled,
                    onChange = onHapticsChange,
                )
            }
            item { SectionTitle(stringResource(R.string.settings_section_counting)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_volume_keys),
                    hint = stringResource(R.string.settings_volume_keys_hint),
                    checked = settings.volumeKeysEnabled,
                    onChange = onVolumeKeysChange,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_keep_screen_on),
                    hint = stringResource(R.string.settings_keep_screen_on_hint),
                    checked = settings.keepScreenOn,
                    onChange = onKeepScreenOnChange,
                )
            }
            item { SectionTitle(stringResource(R.string.settings_section_appearance)) }
            item {
                ChoiceRow(
                    title = stringResource(R.string.settings_theme),
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                    ),
                    selected = settings.theme,
                    onSelect = onThemeChange,
                )
            }
            item {
                ChoiceRow(
                    title = stringResource(R.string.settings_bead_style),
                    options = BeadStyles.all.map { it.id to stringResource(it.nameRes) },
                    selected = BeadStyles.find(settings.beadStyleId).id,
                    onSelect = onBeadStyleChange,
                )
            }
            item { SectionTitle(stringResource(R.string.settings_section_reminder)) }
            item {
                SwitchRow(
                    title = stringResource(R.string.settings_reminder),
                    hint = formattedReminderTime,
                    checked = settings.reminderEnabled,
                    onChange = onReminderEnabledChange,
                )
            }
            if (settings.reminderEnabled) {
                item {
                    ListItem(
                        modifier = Modifier.clickable { pickReminderTime = true },
                        headlineContent = { Text(stringResource(R.string.settings_reminder_time)) },
                        supportingContent = { Text(formattedReminderTime) },
                    )
                }
            }
            if (notificationPermissionDenied) {
                item {
                    ListItem(
                        modifier = Modifier.clickable(onClick = onOpenNotificationSettings),
                        headlineContent = {
                            Text(stringResource(R.string.settings_reminder_permission_denied))
                        },
                        supportingContent = {
                            Text(stringResource(R.string.settings_reminder_open_settings))
                        },
                    )
                }
            }
            item { SectionTitle(stringResource(R.string.settings_section_help)) }
            item {
                ListItem(
                    modifier = Modifier.clickable(onClick = onShowToursAgain),
                    headlineContent = { Text(stringResource(R.string.settings_tours_again)) },
                    supportingContent = {
                        Text(
                            stringResource(
                                if (settings.toursSeen.isEmpty()) {
                                    R.string.settings_tours_pending
                                } else {
                                    R.string.settings_tours_again_hint
                                },
                            ),
                        )
                    },
                )
            }
            item { SectionTitle(stringResource(R.string.settings_section_ads)) }
            item {
                // Açma-kapama anahtarı yoktur: reklam uygulamanın parçasıdır. Satır yalnız KVKK
                // rızasını gösterir ve aynı diyalogla verdirir ya da geri aldırır.
                ListItem(
                    modifier = Modifier.clickable { askAdsConsent = true },
                    headlineContent = { Text(stringResource(R.string.settings_ads_preference)) },
                    supportingContent = {
                        Column {
                            Text(
                                stringResource(
                                    if (settings.adsAllowed) {
                                        R.string.settings_ads_consent_given
                                    } else {
                                        R.string.settings_ads_consent_not_given
                                    },
                                ),
                            )
                            Text(stringResource(R.string.settings_ads_hint))
                        }
                    },
                )
            }
            // Rıza yokken Google onayı hiçbir şey için kullanılmadığından giriş gizlenir.
            if (privacyOptionsRequired && settings.adsAllowed) {
                item {
                    ListItem(
                        modifier = Modifier.clickable(onClick = onPrivacyOptions),
                        headlineContent = {
                            Text(stringResource(R.string.settings_privacy_options))
                        },
                    )
                }
            }
            // Tek reklam listenin sonunda, anahtarlardan boşlukla ayrılmış durur; yanlışlıkla
            // tıklanmasın diye bir anahtarın ya da seçim düğmesinin hemen yanına konmaz.
            if (adSlot != null) {
                item(key = SETTINGS_AD_KEY, contentType = SETTINGS_AD_KEY) {
                    Box(modifier = Modifier.padding(top = 24.dp)) { adSlot(0) }
                }
            }
        }
    }
    if (askAdsConsent) {
        AdsConsentDialog(
            onAccept = {
                askAdsConsent = false
                onAdsConsentGiven()
            },
            // Rıza verilmişse ret onu geri almaktır.
            onDecline = {
                askAdsConsent = false
                onAdsConsentDenied()
            },
            onDismiss = { askAdsConsent = false },
        )
    }
    if (pickReminderTime) {
        ReminderTimeDialog(
            initialMinuteOfDay = settings.reminderMinuteOfDay,
            is24Hour = is24HourFormat,
            onConfirm = { minuteOfDay ->
                pickReminderTime = false
                onReminderTimeChange(minuteOfDay)
            },
            onDismiss = { pickReminderTime = false },
        )
    }
}

private const val SETTINGS_AD_KEY = "ad"
private const val TAG = "SettingsScreen"

private fun hasNotificationPermission(context: Context): Boolean {
    val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    try {
        context.startActivity(intent)
    } catch (exception: ActivityNotFoundException) {
        Log.e(TAG, "Bildirim ayarları açılamadı", exception)
    }
}

internal fun formatReminderTime(
    minuteOfDay: Int,
    is24Hour: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val safeMinute = minuteOfDay.coerceIn(0, ReminderTime.MINUTES_PER_DAY - 1)
    val time = LocalTime.of(ReminderTime.hourOf(safeMinute), ReminderTime.minuteOf(safeMinute))
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    return time.format(DateTimeFormatter.ofPattern(pattern, locale))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialMinuteOfDay: Int,
    is24Hour: Boolean,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val safeMinute = initialMinuteOfDay.coerceIn(0, ReminderTime.MINUTES_PER_DAY - 1)
    val state = rememberTimePickerState(
        initialHour = ReminderTime.hourOf(safeMinute),
        initialMinute = ReminderTime.minuteOf(safeMinute),
        is24Hour = is24Hour,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(ReminderTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    hint: String? = null,
) {
    ListItem(
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        headlineContent = { Text(title) },
        supportingContent = hint?.let { text -> { Text(text) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(4.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) {
                    Text(label)
                }
            }
        }
    }
}
