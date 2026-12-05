package com.skypass.skytrack.ui.profile

import com.skypass.skytrack.data.settings.ThemeMode
import com.skypass.skytrack.ui.components.SkySegmented
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.skypass.skytrack.BuildConfig
import com.skypass.skytrack.data.auth.BiometricAuth
import com.skypass.skytrack.data.auth.findFragmentActivity
import com.skypass.skytrack.data.local.Session
import com.skypass.skytrack.data.notifications.PushNotifier
import com.skypass.skytrack.ui.components.HeroBadge
import com.skypass.skytrack.ui.components.HeroCard
import com.skypass.skytrack.ui.components.HeroGlassButton
import com.skypass.skytrack.ui.components.IconCircle
import com.skypass.skytrack.ui.components.SkyAvatar
import com.skypass.skytrack.ui.components.SkyBottomSheet
import com.skypass.skytrack.ui.components.SkyCard
import com.skypass.skytrack.ui.components.SkyDivider
import com.skypass.skytrack.ui.components.SkyIcon
import com.skypass.skytrack.ui.components.SkyIcons
import com.skypass.skytrack.ui.components.SkyInfoRow
import com.skypass.skytrack.ui.components.SkyOutlineButton
import com.skypass.skytrack.ui.components.SkyPermissionPrompt
import com.skypass.skytrack.ui.components.SkyScreenTitle
import com.skypass.skytrack.ui.components.SkyToggle
import com.skypass.skytrack.ui.components.SkyTrackBottomNavigationDock
import com.skypass.skytrack.ui.components.SkyTrackDialog
import com.skypass.skytrack.ui.components.SkyTrackNavTab
import com.skypass.skytrack.ui.components.SoftPanel
import com.skypass.skytrack.ui.components.StatRow
import com.skypass.skytrack.ui.components.StatTile
import com.skypass.skytrack.ui.home.ShiftInfo
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType
import com.skypass.skytrack.util.ImageCompressor
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProfileScreen(
    session: Session,
    onLogout: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateLeaves: () -> Unit,
    onNavigateStatistics: () -> Unit,
    onChangePasswordClick: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val profileUiState by viewModel.uiState.collectAsState()

    LaunchedEffect(session.token) {
        viewModel.loadProfileData(session)
    }

    // Notifications show only when this switch is on and Android allows SkyTrack to post them
    val notificationsPreferred by viewModel.notificationsEnabled.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    var systemAllowsNotifications by remember { mutableStateOf(PushNotifier.canShow(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemAllowsNotifications = PushNotifier.canShow(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val openNotificationSettings = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Toast.makeText(context, "Allow notifications for SkyTrack to receive alerts.", Toast.LENGTH_LONG).show()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemAllowsNotifications = PushNotifier.canShow(context)
        if (!granted) openNotificationSettings()
    }
    var showNotificationPrompt by remember { mutableStateOf(false) }
    var showCameraPrompt by remember { mutableStateOf(false) }
    val punchInAlertsEnabled = notificationsPreferred && systemAllowsNotifications
    val onTogglePunchInAlerts = {
        if (punchInAlertsEnabled) {
            viewModel.setNotificationsEnabled(false)
        } else {
            viewModel.setNotificationsEnabled(true)
            if (!systemAllowsNotifications) {
                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (canAsk) {
                    showNotificationPrompt = true
                } else {
                    openNotificationSettings()
                }
            }
        }
    }
    // Fingerprint sign-in: on when it is set up for this employee on this phone
    val biometricAccount by viewModel.biometricAccount.collectAsState()
    var biometricAvailability by remember { mutableStateOf(BiometricAuth.availability(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) biometricAvailability = BiometricAuth.availability(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val biometricEnabled = biometricAvailability == BiometricAuth.Availability.AVAILABLE &&
        biometricAccount?.employeeId.equals(session.employeeId, ignoreCase = true)
    var showBiometricSetup by remember { mutableStateOf(false) }
    var biometricSetupBusy by remember { mutableStateOf(false) }
    var biometricSetupError by remember { mutableStateOf<String?>(null) }
    val biometricScope = rememberCoroutineScope()
    val onToggleBiometric: () -> Unit = {
        when {
            biometricEnabled -> {
                viewModel.disableBiometricLogin()
                Toast.makeText(context, "Fingerprint sign-in turned off", Toast.LENGTH_SHORT).show()
            }
            biometricAvailability == BiometricAuth.Availability.NOT_ENROLLED -> {
                Toast.makeText(context, "Add a fingerprint in your phone's settings first.", Toast.LENGTH_LONG).show()
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                    )
                } else {
                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                }
                runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                Unit
            }
            else -> {
                biometricSetupError = null
                showBiometricSetup = true
            }
        }
    }
    if (showBiometricSetup) {
        BiometricSetupDialog(
            busy = biometricSetupBusy,
            error = biometricSetupError,
            onPasswordEdited = { biometricSetupError = null },
            onDismiss = { showBiometricSetup = false },
            onConfirm = { password ->
                val activity = context.findFragmentActivity()
                if (activity == null) {
                    biometricSetupError = "Fingerprint sign-in is not available here."
                } else {
                    biometricSetupBusy = true
                    biometricScope.launch {
                        val result = viewModel.enableBiometricLogin(activity, session.employeeId, password)
                        biometricSetupBusy = false
                        when (result) {
                            is ProfileViewModel.BiometricSetupResult.Enabled -> {
                                showBiometricSetup = false
                                Toast.makeText(context, "Fingerprint sign-in is on", Toast.LENGTH_SHORT).show()
                            }
                            is ProfileViewModel.BiometricSetupResult.Cancelled -> Unit
                            is ProfileViewModel.BiometricSetupResult.Error -> biometricSetupError = result.message
                        }
                    }
                }
            }
        )
    }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }

    // Active photo URL from live UI state or session fallback
    val currentPhotoUrl = profileUiState.profilePhotoUrl.ifBlank { session.profilePhotoUrl }
    var showSignOut by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val c = SkyTheme.colors

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            showPhotoSourceSheet = false
            Toast.makeText(context, "Compressing & saving photo...", Toast.LENGTH_SHORT).show()
            viewModel.updateProfilePhoto(
                session = session,
                bitmap = bitmap,
                onSuccess = {
                    Toast.makeText(context, "Profile photo saved to database", Toast.LENGTH_SHORT).show()
                },
                onError = { err ->
                    Toast.makeText(context, "Failed to save photo: $err", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission is required to capture photo", Toast.LENGTH_SHORT).show()
        }
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            showPhotoSourceSheet = false
            val bmp = ImageCompressor.decodeSampledBitmapFromUri(context, uri, reqSize = 512)
            if (bmp != null) {
                Toast.makeText(context, "Compressing & saving photo...", Toast.LENGTH_SHORT).show()
                viewModel.updateProfilePhoto(
                    session = session,
                    bitmap = bmp,
                    onSuccess = {
                        Toast.makeText(context, "Profile photo saved to database", Toast.LENGTH_SHORT).show()
                    },
                    onError = { err ->
                        Toast.makeText(context, "Failed to save photo: $err", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Toast.makeText(context, "Failed to read image from gallery", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SkyScreenTitle("Profile")

            IdentityCard(
                name = session.name,
                employeeId = session.employeeId,
                role = session.role.replaceFirstChar { it.titlecase(Locale.ENGLISH) },
                photoUrl = currentPhotoUrl,
                isUpdatingPhoto = profileUiState.isUpdatingPhoto,
                onChangePhoto = { showPhotoSourceSheet = true }
            )

            SoftPanel("This month") {
                StatRow {
                    StatTile("Attendance rate", profileUiState.attendancePercent, Modifier.weight(1f), SkyIcons.chart)
                    StatTile("Leave available", profileUiState.leaveQuota.lowercase(Locale.ENGLISH), Modifier.weight(1f), SkyIcons.umbrella)
                }
                StatRow {
                    StatTile("Overtime this year", profileUiState.overtimeWork, Modifier.weight(1f), SkyIcons.timer)
                }
            }

            EmploymentDetails(session, profileUiState)

            SkyCard(verticalSpacing = 4.dp) {
                Text("Settings", style = SkyType.sectionTitle, color = c.text)
                AppearanceRow(themeMode, onSelect = viewModel::setThemeMode)
                SkyDivider()
                SettingRow(
                    icon = SkyIcons.bell,
                    title = "Notifications",
                    subtitle = "Shift reminders, late marks, leave and payslip updates.",
                    checked = punchInAlertsEnabled,
                    onToggle = { onTogglePunchInAlerts() }
                )
                if (biometricAvailability != BiometricAuth.Availability.UNAVAILABLE) {
                    SkyDivider()
                    SettingRow(
                        icon = SkyIcons.finger,
                        title = "Fingerprint sign-in",
                        subtitle = if (biometricAvailability == BiometricAuth.Availability.NOT_ENROLLED)
                            "Add a fingerprint in your phone's settings first."
                        else "Sign in without your password.",
                        checked = biometricEnabled,
                        onToggle = { onToggleBiometric() }
                    )
                }
            }

            SkyCard(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalSpacing = 0.dp) {
                LinkRow(SkyIcons.lock, "Change password", null, onChangePasswordClick)
                SkyDivider()
                LinkRow(SkyIcons.help, "Help", "How to reach your administrator") { showHelp = true }
            }

            SignOutButton { showSignOut = true }

            Text(
                "To change your details, contact your administrator.",
                style = SkyType.caption,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "SkyTrack · Version ${BuildConfig.VERSION_NAME} · Check for updates",
                style = SkyType.caption,
                color = c.text3,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        viewModel.checkForUpdatesManual { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                    }
                    .padding(vertical = 6.dp)
            )
        }

        SkyTrackBottomNavigationDock(
            currentTab = SkyTrackNavTab.PROFILE,
            modifier = Modifier.align(Alignment.BottomCenter),
            onHomeClick = onNavigateHome,
            onLeavesClick = onNavigateLeaves,
            onAnalyticsClick = onNavigateStatistics,
            onProfileClick = { }
        )
    }

    if (showPhotoSourceSheet) {
        ChangePhotoSheet(
            hasPhoto = currentPhotoUrl.isNotBlank(),
            onDismiss = { showPhotoSourceSheet = false },
            onCamera = {
                val hasCamPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasCamPermission) cameraLauncher.launch(null) else showCameraPrompt = true
            },
            onGallery = { galleryLauncher.launch("image/*") },
            onRemove = {
                showPhotoSourceSheet = false
                viewModel.removeProfilePhoto(
                    session = session,
                    onSuccess = { Toast.makeText(context, "Profile photo removed", Toast.LENGTH_SHORT).show() },
                    onError = { err -> Toast.makeText(context, "Failed to remove photo: $err", Toast.LENGTH_SHORT).show() }
                )
            }
        )
    }

    if (showNotificationPrompt) {
        SkyPermissionPrompt(
            icon = SkyIcons.bell,
            title = "Notifications",
            message = "Get a reminder before your shift and know when leave is decided or a payslip is ready.",
            onContinue = {
                showNotificationPrompt = false
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onNotNow = {
                showNotificationPrompt = false
                viewModel.setNotificationsEnabled(false)
            }
        )
    }

    if (showCameraPrompt) {
        SkyPermissionPrompt(
            icon = SkyIcons.camera,
            title = "Camera / Photos",
            message = "To take or choose your profile photo.",
            onContinue = {
                showCameraPrompt = false
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onNotNow = { showCameraPrompt = false }
        )
    }

    if (showHelp) {
        HelpSheet(managerName = profileUiState.reportingManager.ifBlank { session.managerName }, onDismiss = { showHelp = false })
    }

    if (showSignOut) {
        SkyTrackDialog(
            title = "Sign out of SkyTrack?",
            message = "You'll need your Employee ID and password to sign in again.",
            confirmText = "Sign out",
            dismissText = "Cancel",
            onConfirm = {
                showSignOut = false
                onLogout()
            },
            onDismiss = { showSignOut = false }
        )
    }
}

@Composable
private fun IdentityCard(
    name: String,
    employeeId: String,
    role: String,
    photoUrl: String,
    isUpdatingPhoto: Boolean,
    onChangePhoto: () -> Unit
) {
    val h = HeroColors
    HeroCard(horizontalAlignment = Alignment.CenterHorizontally, verticalSpacing = 8.dp, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 28.dp)) {
        Box(contentAlignment = Alignment.Center) {
            SkyAvatar(name, photoUrl, size = 88.dp, initialsStyle = SkyType.amount.copy(fontSize = 30.sp))
            if (isUpdatingPhoto) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(Color(0x80000000)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 2.dp)
                }
            }
        }
        Text(
            name.ifBlank { "Employee" },
            style = SkyType.greetingName,
            color = h.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            listOf(employeeId, role).filter { it.isNotBlank() }.joinToString(" · "),
            style = SkyType.subtitleMedium,
            color = h.text2,
            textAlign = TextAlign.Center
        )
        HeroBadge("Active", h.success)
        HeroGlassButton(
            "Change photo",
            onClick = onChangePhoto,
            icon = SkyIcons.camera,
            enabled = !isUpdatingPhoto,
            height = 36.dp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun EmploymentDetails(session: Session, state: ProfileUiState) {
    val c = SkyTheme.colors
    val shift = remember(state.workShift, session.workShiftName) {
        val raw = session.workShiftName.ifBlank { state.workShift }
        val info = ShiftInfo.parse(raw)
        info.timesLabel?.let { "${info.name} · $it" } ?: raw
    }
    val joined = remember(session.joiningDate, session.createdAt) {
        val raw = session.joiningDate.ifBlank { session.createdAt }.take(10)
        runCatching { LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)) }.getOrNull()
    }
    SkyCard(verticalSpacing = 14.dp) {
        Text("Employment details", style = SkyType.sectionTitle, color = c.text)
        SkyInfoRow(SkyIcons.users, "Department", state.department.ifBlank { session.departmentName.ifBlank { "—" } })
        if (session.role.isNotBlank()) SkyInfoRow(SkyIcons.briefcase, "Designation", session.role.replaceFirstChar { it.titlecase(Locale.ENGLISH) })
        SkyInfoRow(SkyIcons.clock, "Work shift", shift.ifBlank { "—" })
        SkyInfoRow(SkyIcons.user, "Reporting manager", state.reportingManager.ifBlank { session.managerName.ifBlank { "Not assigned" } })
        if (joined != null) SkyInfoRow(SkyIcons.calendar, "Joining date", joined)
    }
}

/** Light / Dark / Auto: the app's theme, saved on this phone */
@Composable
private fun AppearanceRow(mode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val c = SkyTheme.colors
    val modes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconCircle(if (c.isDark) SkyIcons.moon else SkyIcons.sun, c.surface2, c.text)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Appearance", style = SkyType.bodyMedium.copy(fontSize = 15.sp), color = c.text)
                Text(
                    when (mode) {
                        ThemeMode.LIGHT -> "SkyTrack always uses light mode."
                        ThemeMode.DARK -> "SkyTrack always uses dark mode."
                        ThemeMode.SYSTEM -> "Auto follows your phone's light or dark setting."
                    },
                    style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal),
                    color = c.text2
                )
            }
        }
        SkySegmented(
            options = listOf("Light", "Dark", "Auto"),
            selected = modes.indexOf(mode),
            onSelect = { onSelect(modes[it]) }
        )
    }
}

@Composable
private fun SettingRow(@DrawableRes icon: Int, title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    val c = SkyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconCircle(icon, c.surface2, c.text)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SkyType.bodyMedium.copy(fontSize = 15.sp), color = c.text)
            Text(subtitle, style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
        }
        SkyToggle(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun LinkRow(@DrawableRes icon: Int, title: String, subtitle: String?, onClick: () -> Unit) {
    val c = SkyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconCircle(icon, c.surface2, c.text)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SkyType.bodyMedium.copy(fontSize = 15.sp), color = c.text)
            if (subtitle != null) Text(subtitle, style = SkyType.subtitleMedium.copy(fontWeight = FontWeight.Normal), color = c.text2)
        }
        SkyIcon(SkyIcons.chevRight, c.text2, size = 18.dp)
    }
}

@Composable
private fun SignOutButton(onClick: () -> Unit) {
    val c = SkyTheme.colors
    val error = if (c.isDark) Color(0xFFEF5350) else Color(0xFFC62828)
    SkyOutlineButton("Sign out", onClick = onClick, modifier = Modifier.fillMaxWidth(), icon = SkyIcons.logout, height = 54.dp, textColor = error)
}

@Composable
private fun ChangePhotoSheet(hasPhoto: Boolean, onDismiss: () -> Unit, onCamera: () -> Unit, onGallery: () -> Unit, onRemove: () -> Unit) {
    SkyBottomSheet(onDismiss = onDismiss, title = "Change photo") {
        Column {
            SheetOption(SkyIcons.camera, "Take a photo", onCamera)
            SkyDivider()
            SheetOption(SkyIcons.image, "Choose from gallery", onGallery)
            if (hasPhoto) {
                SkyDivider()
                SheetOption(SkyIcons.trash, "Remove photo", onRemove)
            }
        }
    }
}

@Composable
private fun SheetOption(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    val c = SkyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surface2), contentAlignment = Alignment.Center) {
            SkyIcon(icon, c.text)
        }
        Text(label, style = SkyType.bodyMedium.copy(fontSize = 15.sp), color = c.text)
    }
}

@Composable
private fun HelpSheet(managerName: String, onDismiss: () -> Unit) {
    val c = SkyTheme.colors
    SkyBottomSheet(
        onDismiss = onDismiss,
        title = "Help",
        subtitle = "For attendance corrections, leave or salary questions, contact your administrator."
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface2)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            HelpRow(SkyIcons.users, "Your administrator", "Skypass Office · admin desk")
            if (managerName.isNotBlank() && !managerName.equals("Not Assigned", ignoreCase = true)) {
                SkyDivider()
                HelpRow(SkyIcons.user, "Your reporting manager", managerName)
            }
        }
        SkyOutlineButton("Close", onClick = onDismiss, height = 52.dp)
    }
}

@Composable
private fun HelpRow(@DrawableRes icon: Int, title: String, subtitle: String) {
    val c = SkyTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        SkyIcon(icon, c.text)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SkyType.bodyMedium.copy(fontSize = 15.sp), color = c.text)
            Text(subtitle, style = SkyType.caption, color = c.text2)
        }
    }
}
