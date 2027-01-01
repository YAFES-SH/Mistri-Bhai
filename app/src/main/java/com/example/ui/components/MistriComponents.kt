package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.model.BangladeshLocations
import com.example.data.model.MistriCatalog
import com.example.data.model.WorkerProfile
import com.example.data.model.WorkerStatus
import com.example.localization.AppLanguage
import com.example.localization.formatRating
import com.example.localization.stringsFor
import com.example.localization.toBanglaDigits
import com.example.ui.theme.AvailableGreenBg
import com.example.ui.theme.AvailableGreenText
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.performLightTap
import com.example.ui.theme.pressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LanguageTogglePill(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "বাং",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (language == AppLanguage.BN) FontWeight.Bold else FontWeight.Medium,
                color = if (language == AppLanguage.BN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "⇄",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "EN",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (language == AppLanguage.EN) FontWeight.Bold else FontWeight.Medium,
                color = if (language == AppLanguage.EN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WorkerAvatar(
    worker: WorkerProfile,
    bitmap: Bitmap?,
    size: Dp = 68.dp,
    showStatusDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cat = remember(worker.categoryId) { MistriCatalog.categoryById(worker.categoryId) }
    val bgBrush = remember(cat.accent) {
        Brush.linearGradient(
            listOf(
                cat.accent.copy(alpha = 0.22f),
                cat.accent.copy(alpha = 0.08f)
            )
        )
    }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(bgBrush)
                .border(1.5.dp, cat.accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = bitmap,
                animationSpec = tween(220),
                label = "avatar_crossfade"
            ) { currentBitmap ->
                if (currentBitmap != null) {
                    Image(
                        bitmap = currentBitmap.asImageBitmap(),
                        contentDescription = worker.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_mistri_avatar_placeholder)
                    } else {
                        null
                    }
                    AsyncImage(
                        model = R.drawable.img_mistri_avatar_placeholder,
                        contentDescription = worker.name,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (showStatusDot) {
            val dotColor = if (worker.availableToday) WhatsAppGreen else MaterialTheme.colorScheme.secondary
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(2.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
fun AvailabilityBadge(
    availableToday: Boolean,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val s = stringsFor(language)
    val bg = if (availableToday) AvailableGreenBg else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (availableToday) AvailableGreenText else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = if (availableToday) s.availableToday else s.unavailableToday,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun WorkerStatusBadge(
    status: WorkerStatus,
    language: AppLanguage,
    rating: Double = 0.0
) {
    val s = stringsFor(language)
    val ratingText = if (rating > 0.0) {
        "${s.approvedBadge} ${rating.formatRating(language)}"
    } else {
        s.approvedBadge
    }
    val (bg, fg, icon, text) = when (status) {
        WorkerStatus.APPROVED -> Quad(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Star,
            ratingText
        )
        WorkerStatus.PENDING -> Quad(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Schedule,
            s.pendingBadge
        )
        WorkerStatus.SUSPENDED -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.WarningAmber,
            s.suspendedBadge
        )
    }
    Surface(shape = CircleShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = text, tint = fg, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * Handcrafted Craftsman Ticket Card — trade-colored top accent strip, status-badged avatar,
 * high-contrast rate ticket badge, crisp info hairline, and full-width Call/WhatsApp actions.
 */
@Composable
fun WorkerCard(
    worker: WorkerProfile,
    bitmap: Bitmap?,
    language: AppLanguage,
    onOpenDetail: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier
) {
    val s = stringsFor(language)
    val view = LocalView.current
    val cat = remember(worker.categoryId) { MistriCatalog.categoryById(worker.categoryId) }
    val area = remember(worker.areaId) { MistriCatalog.areaById(worker.areaId) }
    val cardInteraction = remember { MutableInteractionSource() }
    val callInteraction = remember { MutableInteractionSource() }
    val whatsappInteraction = remember { MutableInteractionSource() }

    Surface(
        onClick = onOpenDetail,
        interactionSource = cardInteraction,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .pressScale(cardInteraction)
            .testTag("worker_card_${worker.id}")
    ) {
        Column {
            // Trade-colored high-contrast header ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cat.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(cat.icon, contentDescription = null, tint = cat.accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = cat.label(language),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cat.accent
                    )
                }
                AvailabilityBadge(availableToday = worker.availableToday, language = language)
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WorkerAvatar(
                        worker = worker,
                        bitmap = bitmap,
                        size = 64.dp,
                        showStatusDot = true,
                        modifier = avatarModifier
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = worker.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationCity,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                val dist = remember(area.districtId) { BangladeshLocations.districtById(area.districtId) }
                                val areaDisplay = remember(area, dist, language) {
                                    val a = area.label(language)
                                    val d = dist.label(language)
                                    if (a.contains(d)) a else "$a, $d"
                                }
                                Text(
                                    text = areaDisplay,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WorkHistory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.experienceYears(worker.experienceYears.toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Rating",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (worker.avgRating > 0.0) worker.avgRating.formatRating(language) else "—",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // High-contrast Rate Ticket Pill with full room in stats row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = worker.rateText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            view.performLightTap()
                            onCall()
                        },
                        interactionSource = callInteraction,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pressScale(callInteraction)
                            .testTag("call_button_${worker.id}")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = s.callBtn, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.callBtn, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            view.performLightTap()
                            onWhatsApp()
                        },
                        interactionSource = whatsappInteraction,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pressScale(whatsappInteraction)
                            .testTag("whatsapp_button_${worker.id}")
                    ) {
                        Icon(Icons.Rounded.Message, contentDescription = s.whatsappBtn, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.whatsappBtn, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Lightweight card-shaped loading skeleton pulsing smoothly on alpha only (GPU-composited).
 */
@Composable
fun WorkerCardPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "placeholder_pulse")
    val pulseAlpha = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "placeholder_alpha"
    )
    val barColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = pulseAlpha.value }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(barColor.copy(alpha = 0.6f))
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(barColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(barColor)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(barColor.copy(alpha = 0.75f))
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(barColor.copy(alpha = 0.8f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(barColor.copy(alpha = 0.8f))
                    )
                }
            }
        }
    }
}

@Composable
fun StarRatingSelector(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onRatingSelected(star) }
                    .padding(6.dp)
                    .testTag("star_$star"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
fun GoogleSignInActionButton(
    text: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (!isLoading) {
                isLoading = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        onAuthError(msg)
                    },
                    onAuthCancelled = {
                        isLoading = false
                    }
                )
            }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(54.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * Searchable All-Bangladesh 3-level location picker:
 * 8 Divisions -> 64 Districts -> all Upazilas & key metropolitan thanas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaSelectorSheet(
    language: AppLanguage,
    selectedAreaId: String?,
    allowAllOption: Boolean = true,
    onSelectArea: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = stringsFor(language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedDivisionId by remember { mutableStateOf<String?>(null) }
    var selectedDistrictId by remember { mutableStateOf<String?>(null) }

    val districtsInDivision = remember(selectedDivisionId) {
        BangladeshLocations.districtsByDivision(selectedDivisionId)
    }

    val matchingAreas by produceState(
        initialValue = BangladeshLocations.allAreas.take(80),
        key1 = searchQuery,
        key2 = selectedDivisionId,
        key3 = selectedDistrictId
    ) {
        value = withContext(Dispatchers.Default) {
            BangladeshLocations.search(searchQuery, selectedDivisionId, selectedDistrictId)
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
                .heightIn(min = 420.dp, max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(s.chooseAreaTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.LocationOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    s.noGpsNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(14.dp))

            // Instant Bangla/English search field across division, district & upazila
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(s.searchLocationHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_search_input")
            )

            Spacer(Modifier.height(10.dp))

            // Level 1: 8 Divisions filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedDivisionId == null,
                        onClick = {
                            selectedDivisionId = null
                            selectedDistrictId = null
                        },
                        label = { Text(s.allDivisions) },
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(BangladeshLocations.divisions, key = { it.id }) { div ->
                    FilterChip(
                        selected = selectedDivisionId == div.id,
                        onClick = {
                            if (selectedDivisionId == div.id) {
                                selectedDivisionId = null
                                selectedDistrictId = null
                            } else {
                                selectedDivisionId = div.id
                                selectedDistrictId = null
                            }
                        },
                        label = { Text(div.label(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            // Level 2: District chips inside selected division
            if (districtsInDivision.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedDistrictId == null,
                            onClick = { selectedDistrictId = null },
                            label = { Text(s.allDistricts) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    items(districtsInDivision, key = { it.id }) { dist ->
                        FilterChip(
                            selected = selectedDistrictId == dist.id,
                            onClick = {
                                selectedDistrictId = if (selectedDistrictId == dist.id) null else dist.id
                            },
                            label = { Text(dist.label(language)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Level 3: Upazilas / Metropolitan areas
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (allowAllOption && searchQuery.isBlank() && selectedDivisionId == null) {
                    item {
                        LocationRowItem(
                            label = s.allAreas,
                            subtitle = if (language == AppLanguage.BN) {
                                "সমগ্র বাংলাদেশ (৮ বিভাগ • ৬৪ জেলা)"
                            } else {
                                "All Bangladesh (8 divisions • 64 districts)"
                            },
                            selected = selectedAreaId == null,
                            onClick = { onSelectArea(null); onDismiss() }
                        )
                    }
                }
                if (matchingAreas.isEmpty()) {
                    item {
                        Text(
                            text = s.noLocationFound,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp)
                        )
                    }
                } else {
                    items(
                        items = matchingAreas,
                        key = { it.id },
                        contentType = { "area_row" }
                    ) { area ->
                        val div = BangladeshLocations.divisionById(area.divisionId)
                        val dist = BangladeshLocations.districtById(area.districtId)
                        LocationRowItem(
                            label = area.label(language),
                            subtitle = if (language == AppLanguage.BN) {
                                "${dist.bn} জেলা • ${div.bn} বিভাগ"
                            } else {
                                "${dist.en} District • ${div.en} Division"
                            },
                            selected = selectedAreaId == area.id,
                            onClick = { onSelectArea(area.id); onDismiss() },
                            modifier = Modifier.testTag("area_row_${area.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationRowItem(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInPromptSheet(
    language: AppLanguage,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = stringsFor(language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(s.signInForFeatureTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                s.signInForFeatureDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(22.dp))
            GoogleSignInActionButton(
                text = s.signInBtn,
                onAuthSuccess = {
                    onDismiss()
                    onAuthSuccess()
                },
                onAuthError = onAuthError,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BanglaCountBadge(count: Int, language: AppLanguage) {
    val text = if (language == AppLanguage.BN) count.toBanglaDigits() else count.toString()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
