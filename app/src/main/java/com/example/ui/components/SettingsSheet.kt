package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.localization.AppLanguage
import com.example.util.ApkDownloadState
import com.example.util.AppLinks
import com.example.util.AppUpdateResult
import com.example.util.InstallLaunchResult
import com.example.util.checkLatestGitHubRelease
import com.example.util.downloadApkInApp
import com.example.util.installDownloadedApk
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    language: AppLanguage,
    notificationsEnabled: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenReportBug: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<AppUpdateResult?>(null) }
    var downloadState by remember { mutableStateOf<ApkDownloadState>(ApkDownloadState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var installHint by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val currentVersion = BuildConfig.VERSION_NAME

    DisposableEffect(Unit) {
        onDispose {
            downloadJob?.cancel()
            downloadJob = null
        }
    }

    fun triggerInstall(apkFile: java.io.File) {
        installHint = when (installDownloadedApk(context, apkFile)) {
            InstallLaunchResult.LAUNCHED -> null
            InstallLaunchResult.NEEDS_UNKNOWN_SOURCES_PERMISSION -> if (isBn) {
                "ইনস্টলের অনুমতি দিয়ে ফিরে এসে \"আপডেট ইনস্টল করুন\" বাটনে ট্যাপ করুন।"
            } else {
                "Allow \"Install unknown apps\" for Mistri Bhai, then return and tap Install Update."
            }
            InstallLaunchResult.FAILED -> if (isBn) {
                "ইনস্টলার চালু করা যায়নি। আবার চেষ্টা করুন।"
            } else {
                "Couldn't open the Android installer. Please try again."
            }
        }
    }

    fun startInAppDownload(result: AppUpdateResult.UpdateAvailable) {
        if (!result.isDirectApk) {
            AppLinks.openSafeHttpsUrl(context, result.releasePageUrl)
            return
        }
        downloadJob?.cancel()
        installHint = null
        downloadJob = scope.launch {
            downloadApkInApp(
                context = context,
                downloadUrl = result.downloadUrl,
                version = result.latestVersion
            ).collect { state ->
                downloadState = state
                if (state is ApkDownloadState.Completed) {
                    triggerInstall(state.apkFile)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isBn) "সেটিংস" else "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isBn) "বন্ধ করুন" else "Close"
                    )
                }
            }

            // App Version & Live Update Checker Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.ic_mistri_brand_fg)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.ic_mistri_brand_fg,
                            contentDescription = "Mistri Bhai",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "মিস্ত্রি ভাই (Mistri Bhai)" else "Mistri Bhai",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBn) {
                                    "ভার্সন v$currentVersion"
                                } else {
                                    "Version v$currentVersion"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "v$currentVersion",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Update status feedback
                    when (val result = updateResult) {
                        is AppUpdateResult.UpToDate -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "আপনি সর্বশেষ ভার্সন (v${result.currentVersion}) ব্যবহার করছেন।"
                                        } else {
                                            "You're on the latest version (v${result.currentVersion})."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        is AppUpdateResult.UpdateAvailable -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) {
                                            "নতুন আপডেট পাওয়া গেছে: v${result.latestVersion}"
                                        } else {
                                            "New update available: v${result.latestVersion}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (result.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = result.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                                            maxLines = 6
                                        )
                                    }
                                    when (val dlState = downloadState) {
                                        is ApkDownloadState.Idle -> {
                                            Button(
                                                onClick = { startInAppDownload(result) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("download_update_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Download,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    if (isBn) "ডাউনলোড ও ইনস্টল করুন (APK)" else "Download & Install (APK)"
                                                )
                                            }
                                        }

                                        is ApkDownloadState.Downloading -> {
                                            val hasTotal = dlState.totalBytes > 0L
                                            val progress = if (hasTotal) {
                                                (dlState.downloadedBytes.toFloat() / dlState.totalBytes.toFloat())
                                                    .coerceIn(0f, 1f)
                                            } else {
                                                null
                                            }
                                            val percent = if (hasTotal) (progress!! * 100).toInt() else null

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isBn) "আপডেট ডাউনলোড হচ্ছে..." else "Downloading update...",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                    if (percent != null) {
                                                        Text(
                                                            text = "$percent%",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }

                                                if (progress != null) {
                                                    LinearProgressIndicator(
                                                        progress = { progress },
                                                        color = MaterialTheme.colorScheme.primary,
                                                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        strokeCap = StrokeCap.Round,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(8.dp)
                                                            .clip(CircleShape)
                                                            .testTag("download_progress_bar")
                                                    )
                                                } else {
                                                    LinearProgressIndicator(
                                                        color = MaterialTheme.colorScheme.primary,
                                                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        strokeCap = StrokeCap.Round,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(8.dp)
                                                            .clip(CircleShape)
                                                            .testTag("download_progress_bar")
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val sizeText = if (hasTotal) {
                                                        "${formatMegabytes(dlState.downloadedBytes)} / ${formatMegabytes(dlState.totalBytes)}"
                                                    } else {
                                                        formatMegabytes(dlState.downloadedBytes)
                                                    }
                                                    Text(
                                                        text = sizeText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            downloadJob?.cancel()
                                                            downloadJob = null
                                                            downloadState = ApkDownloadState.Idle
                                                            installHint = null
                                                        },
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .testTag("cancel_download_button")
                                                    ) {
                                                        Text(
                                                            text = if (isBn) "বাতিল" else "Cancel",
                                                            color = MaterialTheme.colorScheme.error,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        is ApkDownloadState.Completed -> {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (isBn) {
                                                        "ডাউনলোড সম্পন্ন! ইনস্টল করতে নিচের বাটনে ট্যাপ করুন।"
                                                    } else {
                                                        "Download complete! Tap below to install the update."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (!installHint.isNullOrBlank()) {
                                                    Text(
                                                        text = installHint.orEmpty(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                                Button(
                                                    onClick = { triggerInstall(dlState.apkFile) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("install_update_button")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.SystemUpdate,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        if (isBn) "আপডেট ইনস্টল করুন" else "Install Update"
                                                    )
                                                }
                                            }
                                        }

                                        is ApkDownloadState.Failed -> {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (isBn) {
                                                        "ডাউনলোড ব্যর্থ হয়েছে (${dlState.reason})। আবার চেষ্টা করুন।"
                                                    } else {
                                                        "Download failed (${dlState.reason}). Please retry."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                                Button(
                                                    onClick = { startInAppDownload(result) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("retry_download_button")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Download,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        if (isBn) "আবার ডাউনলোড করুন" else "Retry Download"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is AppUpdateResult.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isBn) {
                                        "আপডেট চেক করা যায়নি (${result.reason})। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।"
                                    } else {
                                        "Couldn't check for updates (${result.reason}). Check your connection and retry."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        null -> Unit
                    }

                    OutlinedButton(
                        onClick = {
                            if (!checkingUpdate) {
                                downloadJob?.cancel()
                                downloadJob = null
                                downloadState = ApkDownloadState.Idle
                                installHint = null
                                checkingUpdate = true
                                updateResult = null
                                scope.launch {
                                    updateResult = checkLatestGitHubRelease(currentVersion)
                                    checkingUpdate = false
                                }
                            }
                        },
                        enabled = !checkingUpdate && downloadState !is ApkDownloadState.Downloading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_updates_button")
                    ) {
                        if (checkingUpdate) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "চেক করা হচ্ছে..." else "Checking...")
                        } else {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "আপডেট চেক করুন" else "Check for Updates")
                        }
                    }
                }
            }

            // Preferences Section
            Text(
                text = if (isBn) "পছন্দসমূহ" else "Preferences",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Language,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "অ্যাপের ভাষা" else "App Language",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isBn) "বাংলা (Bangla)" else "English",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LanguageTogglePill(
                            language = language,
                            onToggle = onToggleLanguage
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBox(
                            icon = Icons.Rounded.Notifications,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "নোটিফিকেশন" else "Notifications",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isBn) "নতুন মিস্ত্রি ও আপডেট অ্যালার্ট" else "New worker & status alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            modifier = Modifier.testTag("settings_notifications_switch")
                        )
                    }
                }
            }

            // About & Links Section
            Text(
                text = if (isBn) "তথ্য ও সহায়তা" else "About & Support",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsLinkRow(
                        icon = Icons.Rounded.Info,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        tint = MaterialTheme.colorScheme.primary,
                        title = if (isBn) "অ্যাপ সম্পর্কে" else "About Mistri Bhai",
                        subtitle = if (isBn) "উদ্দেশ্য, প্রাইভেসি ও লাইসেন্স তথ্য" else "Mission, privacy & license",
                        testTag = "settings_about_row",
                        onClick = { showAboutDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    SettingsLinkRow(
                        icon = Icons.Rounded.Code,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tint = MaterialTheme.colorScheme.onSurface,
                        title = if (isBn) "সোর্স কোড (GitHub)" else "Source Code (GitHub)",
                        subtitle = "Yafesh-sh/Mistri-Bhai",
                        testTag = "settings_github_row",
                        onClick = { AppLinks.openSafeHttpsUrl(context, AppLinks.GITHUB_REPO_URL) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    SettingsLinkRow(
                        icon = Icons.Rounded.History,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = if (isBn) "সব রিলিজ দেখুন" else "All Releases",
                        subtitle = if (isBn) "পুরোনো ও নতুন ভার্সন ডাউনলোড" else "Browse release notes & APKs",
                        testTag = "settings_releases_row",
                        onClick = { AppLinks.openSafeHttpsUrl(context, AppLinks.GITHUB_RELEASES_URL) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    SettingsLinkRow(
                        icon = Icons.Rounded.BugReport,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        tint = MaterialTheme.colorScheme.error,
                        title = if (isBn) "বাগ রিপোর্ট / পরামর্শ" else "Report Bug / Suggest Feature",
                        subtitle = if (isBn) "সমস্যা জানান বা নতুন ফিচার বলুন" else "Send feedback straight to the developer",
                        testTag = "settings_feedback_row",
                        onClick = {
                            onDismiss()
                            onOpenReportBug()
                        }
                    )
                }
            }

            Text(
                text = if (isBn) {
                    "MIT লাইসেন্স • বাংলাদেশের মানুষের জন্য তৈরি"
                } else {
                    "MIT License • Open-source for Bangladesh"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (isBn) "মিস্ত্রি ভাই সম্পর্কে" else "About Mistri Bhai",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) {
                            "মিস্ত্রি ভাই (Mistri Bhai) একটি সম্পূর্ণ ফ্রি ও ওপেন-সোর্স Android অ্যাপ, যা বাংলাদেশের ৮ বিভাগ, ৬৪ জেলা ও ৫০০+ উপজেলা/থানায় বিশ্বস্ত স্থানীয় মিস্ত্রি খুঁজে পেতে সাহায্য করে।"
                        } else {
                            "Mistri Bhai is a 100% free, open-source Android app connecting households across all 8 divisions, 64 districts, and 500+ upazilas of Bangladesh with trusted local tradespeople."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (isBn) {
                            "• ভার্সন: v$currentVersion\n• প্রাইভেসি: কোনো GPS ট্র্যাকিং, NID, কল বা স্টোরেজ পারমিশন নেই\n• লাইসেন্স: MIT Open Source License\n• ডেভেলপার: Yafesh (GitHub: Yafesh-sh)"
                        } else {
                            "• Version: v$currentVersion\n• Privacy: Zero GPS tracking, zero NID, zero call/storage permissions\n• License: MIT Open Source License\n• Developer: Yafesh (GitHub: Yafesh-sh)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isBn) "ঠিক আছে" else "OK")
                }
            }
        )
    }
}

@Composable
private fun SettingsIconBox(
    icon: ImageVector,
    containerColor: Color,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    containerColor: Color,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsIconBox(icon = icon, containerColor = containerColor, tint = tint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMegabytes(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes.coerceAtLeast(0L) / (1024.0 * 1024.0))
