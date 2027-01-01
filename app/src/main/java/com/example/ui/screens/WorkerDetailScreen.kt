package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MistriCatalog
import com.example.data.model.ReportReason
import com.example.data.model.UiState
import com.example.data.model.WorkerProfile
import com.example.data.model.WorkerReview
import com.example.localization.AppLanguage
import com.example.localization.formatRating
import com.example.localization.stringsFor
import com.example.localization.toBanglaDigits
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.WorkerAvatar
import com.example.ui.components.WorkerStatusBadge
import com.example.ui.theme.MistriMotion
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.performLightTap
import com.example.ui.theme.pressScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailScreen(
    worker: WorkerProfile,
    bitmap: Bitmap?,
    language: AppLanguage,
    currentUserId: String?,
    reviewsState: UiState<List<WorkerReview>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onRequireSignIn: () -> Unit,
    onSubmitReview: (rating: Int, comment: String, onDone: () -> Unit) -> Unit,
    onSubmitReport: (reason: ReportReason, details: String, onDone: () -> Unit) -> Unit,
    onEnsurePhoto: () -> Unit,
    avatarModifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val swipe = remember { Animatable(0f) }

    PredictiveBackHandler { events ->
        try {
            events.collect { swipe.snapTo(it.progress) }
            onBack()
        } catch (e: CancellationException) {
            scope.launch { swipe.animateTo(0f, MistriMotion.SwipeSnapBackSpring) }
            throw e
        }
    }
    LaunchedEffect(worker.id, worker.hasPhoto) { onEnsurePhoto() }

    val s = stringsFor(language)
    val cat = remember(worker.categoryId) { MistriCatalog.categoryById(worker.categoryId) }
    val area = remember(worker.areaId) { MistriCatalog.areaById(worker.areaId) }
    val isSignedIn = !currentUserId.isNullOrBlank()
    val isOwner = isSignedIn && worker.ownerUid == currentUserId

    val reviewsList = (reviewsState as? UiState.Success)?.data.orEmpty()
    val myReview = remember(reviewsList, currentUserId) {
        if (currentUserId == null) null else reviewsList.firstOrNull { it.reviewerUid == currentUserId }
    }
    val liveAverage = remember(reviewsList, worker.avgRating) {
        if (reviewsList.isNotEmpty()) reviewsList.map { it.rating.toDouble() }.average() else worker.avgRating
    }

    var showReviewDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.graphicsLayer { translationX = swipe.value * size.width },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(cat.label(language), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isOwner) {
                        IconButton(
                            onClick = {
                                if (!isSignedIn) onRequireSignIn() else showReportDialog = true
                            },
                            modifier = Modifier.testTag("report_profile_button")
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = s.reportProfile)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    val callInteraction = remember { MutableInteractionSource() }
                    val whatsappInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            view.performLightTap()
                            onCall()
                        },
                        interactionSource = callInteraction,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .pressScale(callInteraction)
                            .testTag("detail_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = s.callBtn)
                        Spacer(Modifier.width(8.dp))
                        Text(s.callBtn, style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = {
                            view.performLightTap()
                            onWhatsApp()
                        },
                        interactionSource = whatsappInteraction,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .pressScale(whatsappInteraction)
                            .testTag("detail_whatsapp_button")
                    ) {
                        Icon(Icons.Rounded.Message, contentDescription = s.whatsappBtn)
                        Spacer(Modifier.width(8.dp))
                        Text(s.whatsappBtn, style = MaterialTheme.typography.titleMedium)
                    }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WorkerAvatar(
                            worker = worker,
                            bitmap = bitmap,
                            size = 104.dp,
                            modifier = avatarModifier
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = worker.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationCity,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${cat.label(language)} • ${area.label(language)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WorkerStatusBadge(
                                status = worker.workerStatus,
                                language = language,
                                rating = liveAverage
                            )
                            AvailabilityBadge(availableToday = worker.availableToday, language = language)
                        }

                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = if (language == AppLanguage.BN) "ভিজিট চার্জ" else "Visit",
                                value = worker.rateText,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            MetricTile(
                                label = if (language == AppLanguage.BN) "অভিজ্ঞতা" else "Experience",
                                value = if (language == AppLanguage.BN) {
                                    "${worker.experienceYears.toInt().toBanglaDigits()} বছর"
                                } else {
                                    "${worker.experienceYears.toInt()} yrs"
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            MetricTile(
                                label = if (language == AppLanguage.BN) "রেটিং" else "Rating",
                                value = if (liveAverage > 0.0) liveAverage.formatRating(language) else "—",
                                showStar = liveAverage > 0.0,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // Bio Card
            if (worker.bio.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WorkHistory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(s.aboutWorker, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = worker.bio,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Reviews Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.reviewsTitle} (${if (language == AppLanguage.BN) reviewsList.size.toBanglaDigits() else reviewsList.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (!isOwner) {
                        OutlinedButton(
                            onClick = {
                                if (!isSignedIn) onRequireSignIn() else showReviewDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp).testTag("write_review_button")
                        ) {
                            Icon(
                                if (myReview != null) Icons.Rounded.Edit else Icons.Rounded.RateReview,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (myReview != null) s.editYourReview else s.writeReview)
                        }
                    }
                }
                if (isOwner) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.selfReviewBlocked,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Reviews Content
            when (reviewsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            reviewsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    if (reviewsState.data.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.noReviewsYet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(reviewsState.data, key = { it.id }) { rev ->
                            ReviewCard(review = rev, language = language)
                        }
                    }
                }
            }

            if (!isOwner) {
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    TextButton(
                        onClick = { if (!isSignedIn) onRequireSignIn() else showReportDialog = true },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(s.reportProfile, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showReviewDialog) {
        ReviewDialog(
            language = language,
            initialRating = myReview?.rating?.toInt() ?: 5,
            initialComment = myReview?.comment.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showReviewDialog = false },
            onSubmit = { rating, comment ->
                onSubmitReview(rating, comment) {
                    showReviewDialog = false
                }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            language = language,
            isBusy = isBusy,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details) {
                    showReportDialog = false
                }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    showStar: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (showStar) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReviewCard(review: WorkerReview, language: AppLanguage) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(review.reviewerName, style = MaterialTheme.typography.titleSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (language == AppLanguage.BN) review.rating.toInt().toBanglaDigits() else review.rating.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(review.comment, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReviewDialog(
    language: AppLanguage,
    initialRating: Int,
    initialComment: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    val s = stringsFor(language)
    var rating by remember { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var comment by remember { mutableStateOf(initialComment) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.reviewDialogTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.yourRating, style = MaterialTheme.typography.labelLarge)
                StarRatingSelector(rating = rating, onRatingSelected = { rating = it })
                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 400) { comment = it; errorText = null } },
                    placeholder = { Text(s.commentHint) },
                    minLines = 3,
                    maxLines = 5,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("review_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (comment.trim().isEmpty()) {
                        errorText = s.validationReview
                    } else {
                        onSubmit(rating, comment.trim())
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.height(48.dp).testTag("submit_review_button")
            ) {
                Text(s.submitBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(s.cancelBtn)
            }
        }
    )
}

@Composable
private fun ReportDialog(
    language: AppLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ReportReason, String) -> Unit
) {
    val s = stringsFor(language)
    var selectedReason by remember { mutableStateOf(ReportReason.FAKE_INFO) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.reportDialogTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.reportReasonLabel, style = MaterialTheme.typography.labelLarge)
                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Text(reason.label(language), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 300) details = it },
                    placeholder = { Text(s.reportDetailsHint) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("report_details_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details.trim()) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.height(48.dp).testTag("submit_report_button")
            ) {
                Text(s.submitBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(s.cancelBtn)
            }
        }
    )
}
