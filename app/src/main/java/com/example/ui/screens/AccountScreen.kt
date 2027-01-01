package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import coil.request.ImageRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.performLightTap
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.auth.performSignOut
import com.example.data.auth.resolveFirebasePhotoUrl
import com.example.data.model.AppFeedback
import com.example.data.model.FeedbackStatus
import com.example.data.model.FeedbackType
import com.example.data.model.MistriCatalog
import com.example.data.model.UiState
import com.example.data.model.WorkerProfile
import com.example.data.model.WorkerStatus
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.ui.components.GoogleSignInActionButton
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.ReportBugDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.WorkerAvatar
import com.example.ui.components.WorkerStatusBadge
import com.example.util.AppLinks
import com.example.util.fetchLatestApkDownloadUrl
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AccountScreen(
    language: AppLanguage,
    currentUser: FirebaseUser?,
    userDisplayName: String?,
    isDemoMode: Boolean,
    isAdmin: Boolean,
    myWorkerState: UiState<WorkerProfile?>,
    pendingAdminState: UiState<List<WorkerProfile>>,
    adminFeedbackState: UiState<List<AppFeedback>>,
    photoFor: (String) -> MutableState<Bitmap?>,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    onExploreDemo: () -> Unit,
    onUpdateDisplayName: (String, () -> Unit) -> Unit,
    onOpenCreateForm: () -> Unit,
    onOpenEditForm: (WorkerProfile) -> Unit,
    onToggleAvailability: (workerId: String, available: Boolean) -> Unit,
    onUploadPhoto: (workerId: String, uri: Uri) -> Unit,
    onRemovePhoto: (workerId: String) -> Unit,
    onDeleteWorker: (workerId: String) -> Unit,
    onModerateWorker: (WorkerProfile, WorkerStatus) -> Unit,
    onSubmitFeedback: (FeedbackType, String, String, () -> Unit) -> Unit,
    onUpdateFeedbackStatus: (AppFeedback, FeedbackStatus) -> Unit,
    onEnsurePhoto: (WorkerProfile) -> Unit,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    notificationsEnabled: Boolean = true,
    onToggleNotifications: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val s = stringsFor(language)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var pendingDeleteWorkerId by remember { mutableStateOf<String?>(null) }
    var pendingRemovePhotoWorkerId by remember { mutableStateOf<String?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showReportBugDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isSharingApp by remember { mutableStateOf(false) }

    val resolvedName = remember(userDisplayName, currentUser?.displayName) {
        userDisplayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "Mistri User"
    }

    var resolvedPhotoUrl by remember(currentUser?.uid) {
        mutableStateOf(resolveFirebasePhotoUrl(currentUser))
    }
    LaunchedEffect(currentUser?.uid, currentUser?.photoUrl) {
        val user = currentUser ?: run {
            resolvedPhotoUrl = null
            return@LaunchedEffect
        }
        val immediate = resolveFirebasePhotoUrl(user)
        if (immediate != null) {
            resolvedPhotoUrl = immediate
            if (user.photoUrl == null) {
                try {
                    user.updateProfile(
                        userProfileChangeRequest { photoUri = Uri.parse(immediate) }
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Display still works using providerData URL even if sync fails offline
                }
            }
            return@LaunchedEffect
        }
        try {
            user.reload().await()
            val refreshedUser = Firebase.auth.currentUser
            val refreshedUrl = resolveFirebasePhotoUrl(refreshedUser)
            if (refreshedUrl != null) {
                resolvedPhotoUrl = refreshedUrl
                if (refreshedUser != null && refreshedUser.photoUrl == null) {
                    try {
                        refreshedUser.updateProfile(
                            userProfileChangeRequest { photoUri = Uri.parse(refreshedUrl) }
                        ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Display still works using refreshed URL
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AccountScreen", "Failed to reload FirebaseUser for photoUrl: ${e.message}")
        }
    }

    // Zero-permission Android Photo Picker
    val currentWorkerForPhoto = (myWorkerState as? UiState.Success)?.data
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val wId = currentWorkerForPhoto?.id
        if (uri != null && !wId.isNullOrBlank()) {
            onUploadPhoto(wId, uri)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(s.accountTitle, style = MaterialTheme.typography.headlineMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (!isSharingApp) {
                                isSharingApp = true
                                scope.launch {
                                    try {
                                        val latestUrl = fetchLatestApkDownloadUrl()
                                        AppLinks.shareAppDownloadLink(
                                            context = context,
                                            downloadUrl = latestUrl,
                                            isBn = language == AppLanguage.BN
                                        )
                                    } finally {
                                        isSharingApp = false
                                    }
                                }
                            }
                        },
                        enabled = !isSharingApp,
                        modifier = Modifier.testTag("share_app_button")
                    ) {
                        if (isSharingApp) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = if (language == AppLanguage.BN) {
                                    "অ্যাপ ডাউনলোড লিংক শেয়ার করুন"
                                } else {
                                    "Share app download link"
                                },
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    NotificationBellButton(
                        unreadCount = unreadNotificationsCount,
                        onClick = onOpenNotifications,
                        testTag = "account_notification_bell_button"
                    )
                }
            }
        }

        if (currentUser == null) {
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_mistri_welcome)
                } else null

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_mistri_welcome,
                            contentDescription = s.appTitle,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(22.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(s.signInForFeatureTitle, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            s.signInForFeatureDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(18.dp))
                        GoogleSignInActionButton(
                            text = s.signInBtn,
                            onAuthSuccess = onAuthSuccess,
                            onAuthError = onAuthError,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!isDemoMode) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onExploreDemo,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("account_explore_demo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(s.exploreDemoBtn, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            // Signed-in User Card with Google profile photo, editable display name & red logout button
            item {
                val googlePhotoRequest = remember(context, resolvedPhotoUrl) {
                    resolvedPhotoUrl?.let { url ->
                        ImageRequest.Builder(context)
                            .data(url)
                            .size(256)
                            .crossfade(160)
                            .build()
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (resolvedName.firstOrNull() ?: 'M').uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    if (googlePhotoRequest != null) {
                                        AsyncImage(
                                            model = googlePhotoRequest,
                                            contentDescription = resolvedName,
                                            contentScale = ContentScale.Crop,
                                            onError = { state ->
                                                Log.w(
                                                    "AccountScreen",
                                                    "Failed to load Google profile picture: ${state.result.throwable.message}"
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = resolvedName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(
                                        onClick = { showEditNameDialog = true },
                                        modifier = Modifier.testTag("edit_user_name_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = s.editNameTitle,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = currentUser.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showSignOutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = s.signOutBtn,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.signOutBtn,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Worker Profile Studio Section
            item {
                Text(s.workerStudioTitle, style = MaterialTheme.typography.headlineSmall)
            }

            when (myWorkerState) {
                is UiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            myWorkerState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    val worker = myWorkerState.data
                    if (worker == null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(s.workerStudioSubtitle, style = MaterialTheme.typography.bodyMedium)
                                    Button(
                                        onClick = onOpenCreateForm,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("create_worker_profile_button")
                                    ) {
                                        Icon(Icons.Rounded.AddBusiness, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(s.createWorkerProfile, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            LaunchedEffect(worker.id, worker.hasPhoto) { onEnsurePhoto(worker) }
                            val cat = MistriCatalog.categoryById(worker.categoryId)
                            val area = MistriCatalog.areaById(worker.areaId)

                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        val myBitmap by photoFor(worker.id)
                                        WorkerAvatar(
                                            worker = worker,
                                            bitmap = myBitmap,
                                            size = 76.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = worker.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                "${cat.label(language)} • ${area.label(language)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            WorkerStatusBadge(
                                                status = worker.workerStatus,
                                                language = language,
                                                rating = worker.avgRating
                                            )
                                        }
                                    }

                                    // Status Explanation
                                    val statusNotice = when (worker.workerStatus) {
                                        WorkerStatus.PENDING -> s.pendingApprovalNotice
                                        WorkerStatus.APPROVED -> s.approvedNotice
                                        WorkerStatus.SUSPENDED -> s.suspendedNotice
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = when (worker.workerStatus) {
                                            WorkerStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
                                            WorkerStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
                                            WorkerStatus.SUSPENDED -> MaterialTheme.colorScheme.errorContainer
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = statusNotice,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }

                                    // Available Today Big Switch
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(s.availableToggleTitle, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    s.availableToggleSubtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = worker.availableToday,
                                                onCheckedChange = {
                                                    view.performLightTap()
                                                    onToggleAvailability(worker.id, it)
                                                },
                                                modifier = Modifier.testTag("my_available_switch")
                                            )
                                        }
                                    }

                                    // Photo Upload / Replace + Remove Buttons (Zero-permission Photo Picker)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("upload_worker_photo_button")
                                        ) {
                                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (worker.hasPhoto) s.replacePhotoBtn else s.uploadPhotoBtn,
                                                maxLines = 1
                                            )
                                        }
                                        if (worker.hasPhoto) {
                                            OutlinedButton(
                                                onClick = { pendingRemovePhotoWorkerId = worker.id },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.error
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("remove_worker_photo_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = s.removePhotoBtn,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.removePhotoBtn, maxLines = 1)
                                            }
                                        }
                                    }
                                    Text(
                                        text = s.photoHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onOpenEditForm(worker) },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("edit_worker_profile_button")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(s.editWorkerProfile)
                                        }
                                        OutlinedButton(
                                            onClick = { pendingDeleteWorkerId = worker.id },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("delete_worker_profile_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = s.deleteProfileBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Admin Approval Queue (visible only to verified admin)
            if (isAdmin) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(s.adminQueueTitle, style = MaterialTheme.typography.headlineSmall)
                    }
                }
                when (pendingAdminState) {
                    is UiState.Loading -> {
                        item { CircularProgressIndicator() }
                    }
                    is UiState.Error -> {
                        item { Text(pendingAdminState.message, color = MaterialTheme.colorScheme.error) }
                    }
                    is UiState.Success -> {
                        if (pendingAdminState.data.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        s.adminQueueEmpty,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(pendingAdminState.data, key = { "adm_${it.id}" }) { pending ->
                                val cat = MistriCatalog.categoryById(pending.categoryId)
                                val area = MistriCatalog.areaById(pending.areaId)
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(pending.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${cat.label(language)} • ${area.label(language)} • ${pending.phone} • ${pending.rateText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (pending.bio.isNotBlank()) {
                                            Text(pending.bio, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { onModerateWorker(pending, WorkerStatus.APPROVED) },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.approveBtn)
                                            }
                                            OutlinedButton(
                                                onClick = { onModerateWorker(pending, WorkerStatus.SUSPENDED) },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.suspendBtn)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin Bug Reports & Feature Suggestions Inbox
                item {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(s.adminFeedbackTitle, style = MaterialTheme.typography.headlineSmall)
                    }
                }
                when (adminFeedbackState) {
                    is UiState.Loading -> {
                        item { CircularProgressIndicator() }
                    }
                    is UiState.Error -> {
                        item { Text(adminFeedbackState.message, color = MaterialTheme.colorScheme.error) }
                    }
                    is UiState.Success -> {
                        if (adminFeedbackState.data.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        s.adminFeedbackEmpty,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(adminFeedbackState.data, key = { "fb_${it.id}" }) { item ->
                                val isBug = item.feedbackType == FeedbackType.BUG
                                val isResolved = item.feedbackStatus == FeedbackStatus.RESOLVED
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isResolved) MaterialTheme.colorScheme.outlineVariant
                                        else if (isBug) MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isBug) Icons.Rounded.BugReport else Icons.Rounded.Lightbulb,
                                                    contentDescription = null,
                                                    tint = if (isBug) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (isBug) s.feedbackTypeBug else s.feedbackTypeFeature,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isResolved) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = if (isResolved) s.statusResolvedBadge else s.statusOpenBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isResolved) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(item.message, style = MaterialTheme.typography.bodyMedium)
                                        if (item.deviceInfo.isNotBlank()) {
                                            Text(
                                                text = item.deviceInfo,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isResolved) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                TextButton(
                                                    onClick = { onUpdateFeedbackStatus(item, FeedbackStatus.RESOLVED) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(s.markResolvedBtn)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings Button Card (high contrast: updates, language, about, bug report)
        item {
            val isBn = language == AppLanguage.BN
            Surface(
                onClick = { showSettingsSheet = true },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_button")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = if (isBn) "সেটিংস" else "Settings",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "সেটিংস" else "Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isBn) {
                                "ভাষা, অ্যাপ সম্পর্কে ও বাগ রিপোর্ট"
                            } else {
                                "Language, about & bug report"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Privacy Footer
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(s.privacyCardTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            s.privacyCardDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    pendingDeleteWorkerId?.let { workerId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWorkerId = null },
            title = { Text(s.deleteConfirmTitle) },
            text = { Text(s.deleteConfirmDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWorker(workerId)
                        pendingDeleteWorkerId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp)
                ) { Text(s.deleteBtn) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWorkerId = null }, modifier = Modifier.height(48.dp)) {
                    Text(s.cancelBtn)
                }
            }
        )
    }

    pendingRemovePhotoWorkerId?.let { workerId ->
        AlertDialog(
            onDismissRequest = { pendingRemovePhotoWorkerId = null },
            title = { Text(s.removePhotoConfirmTitle) },
            text = { Text(s.removePhotoConfirmDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemovePhoto(workerId)
                        pendingRemovePhotoWorkerId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp)
                ) { Text(s.deleteBtn) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemovePhotoWorkerId = null }, modifier = Modifier.height(48.dp)) {
                    Text(s.cancelBtn)
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(s.signOutConfirmTitle) },
            text = { Text(s.signOutConfirmDesc) },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        performSignOut(credentialManager, scope)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.height(48.dp).testTag("confirm_sign_out_button")
                ) { Text(s.signOutConfirmBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text(s.cancelBtn)
                }
            }
        )
    }

    if (showEditNameDialog) {
        var nameInput by remember(resolvedName) { mutableStateOf(resolvedName) }
        var nameError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(s.editNameTitle) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        if (it.length <= 80) {
                            nameInput = it
                            nameError = null
                        }
                    },
                    label = { Text(s.editNameHint) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = nameInput.trim()
                        if (trimmed.length < 2) {
                            nameError = s.validationName
                        } else {
                            onUpdateDisplayName(trimmed) { showEditNameDialog = false }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp).testTag("save_user_name_button")
                ) { Text(s.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text(s.cancelBtn)
                }
            }
        )
    }

    if (showReportBugDialog) {
        ReportBugDialog(
            language = language,
            isBusy = isBusy,
            onDismiss = { showReportBugDialog = false },
            onSubmit = { type, message, deviceInfo ->
                onSubmitFeedback(type, message, deviceInfo) {
                    showReportBugDialog = false
                }
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            language = language,
            notificationsEnabled = notificationsEnabled,
            onToggleLanguage = onToggleLanguage,
            onToggleNotifications = onToggleNotifications,
            onOpenReportBug = {
                if (currentUser == null) onRequireSignIn() else showReportBugDialog = true
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
}

