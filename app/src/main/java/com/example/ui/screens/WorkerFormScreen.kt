package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.firebase.WorkerFormInput
import com.example.data.model.BangladeshLocations
import com.example.data.model.MistriCatalog
import com.example.data.model.WorkerProfile
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.localization.toBanglaDigits
import com.example.ui.components.AreaSelectorSheet
import com.example.ui.theme.MistriMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkerFormScreen(
    language: AppLanguage,
    existing: WorkerProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (WorkerFormInput) -> Unit
) {
    val scope = rememberCoroutineScope()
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
    val s = stringsFor(language)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var categoryId by remember(existing) { mutableStateOf(existing?.categoryId ?: "electrician") }
    var areaId by remember(existing) { mutableStateOf(existing?.areaId ?: "dhaka_mirpur") }
    var phone by remember(existing) { mutableStateOf(stripBdCountryPrefix(existing?.phone.orEmpty())) }
    var whatsapp by remember(existing) { mutableStateOf(stripBdCountryPrefix(existing?.whatsapp.orEmpty())) }
    var experienceYears by remember(existing) { mutableIntStateOf(existing?.experienceYears?.toInt() ?: 2) }
    var rateText by remember(existing) { mutableStateOf(existing?.rateText.orEmpty()) }
    var bio by remember(existing) { mutableStateOf(existing?.bio.orEmpty()) }
    var availableToday by remember(existing) { mutableStateOf(existing?.availableToday ?: true) }
    var showAreaSheet by remember { mutableStateOf(false) }
    var showExampleSheet by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val bdLocalTenDigitRegex = remember { Regex("^1[3-9][0-9]{8}$") }
    val selectedArea = remember(areaId) { BangladeshLocations.byId(areaId) }

    Scaffold(
        modifier = Modifier.graphicsLayer { translationX = swipe.value * size.width },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existing == null) s.createWorkerProfile else s.editWorkerProfile,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("form_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Helpful Example / Demo Guide Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.BN) "কীভাবে পূরণ করবেন?" else "How to fill this out?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (language == AppLanguage.BN) {
                                    "নমুনা দেখে সহজেই আপনার তথ্য লিখুন"
                                } else {
                                    "View a filled example before posting"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        OutlinedButton(
                            onClick = { showExampleSheet = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("form_see_example_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (language == AppLanguage.BN) "উদাহরণ" else "Example",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) { name = it; formError = null } },
                    label = { Text(s.fieldName) },
                    placeholder = {
                        Text(if (language == AppLanguage.BN) "যেমন: রফিকুল ইসলাম" else "e.g. Rafiqul Islam")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_name_input")
                )
            }

            item {
                Text(s.fieldCategory, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MistriCatalog.categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            leadingIcon = {
                                Icon(cat.icon, contentDescription = null, tint = cat.accent, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(cat.label(language)) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Searchable All-Bangladesh Area Selector Row
            item {
                Text(s.fieldArea, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Surface(
                    onClick = { showAreaSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("form_area_picker_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(selectedArea.label(language), style = MaterialTheme.typography.bodyLarge)
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { value ->
                        phone = stripBdCountryPrefix(value)
                        formError = null
                    },
                    label = { Text(s.fieldPhone) },
                    placeholder = { Text("1712345678") },
                    leadingIcon = {
                        Text(
                            text = "+880",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        )
                    },
                    supportingText = {
                        Text(
                            if (language == AppLanguage.BN) {
                                "+880 দেওয়া আছে—বাকি ১০টি সংখ্যা লিখুন (যেমন: 1712345678)"
                            } else {
                                "+880 is pre-filled — enter the remaining 10 digits (e.g. 1712345678)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_phone_input")
                )
            }

            item {
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { value ->
                        whatsapp = stripBdCountryPrefix(value)
                        formError = null
                    },
                    label = { Text(s.fieldWhatsapp) },
                    placeholder = { Text("1712345678") },
                    leadingIcon = {
                        Text(
                            text = "+880",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_whatsapp_input")
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.fieldExperience, style = MaterialTheme.typography.titleSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedIconButton(
                                onClick = { if (experienceYears > 0) experienceYears-- },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease years")
                            }
                            Text(
                                text = if (language == AppLanguage.BN) experienceYears.toBanglaDigits() else experienceYears.toString(),
                                style = MaterialTheme.typography.titleLarge
                            )
                            OutlinedIconButton(
                                onClick = { if (experienceYears < 50) experienceYears++ },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase years")
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { if (it.length <= 60) { rateText = it; formError = null } },
                    label = { Text(s.fieldRate) },
                    placeholder = {
                        Text(if (language == AppLanguage.BN) "যেমন: ৳৩৫০ ভিজিট" else "e.g. ৳350 visit")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_rate_input")
                )
            }

            item {
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 300) bio = it },
                    label = { Text(s.fieldBio) },
                    placeholder = {
                        Text(
                            if (language == AppLanguage.BN) {
                                "যেমন: বাসার ওয়্যারিং, ফ্যান ও সুইচবোর্ড মেরামতের কাজ দ্রুত করি"
                            } else {
                                "e.g. Fast home wiring, fan, and switchboard repair service"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_bio_input")
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            checked = availableToday,
                            onCheckedChange = { availableToday = it },
                            modifier = Modifier.testTag("form_available_switch")
                        )
                    }
                }
            }

            formError?.let { err ->
                item {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val cleanPhone = phone.trim()
                        val cleanWa = whatsapp.trim()
                        when {
                            name.trim().length < 2 -> formError = s.validationName
                            !bdLocalTenDigitRegex.matches(cleanPhone) -> formError = s.validationPhone
                            cleanWa.isNotBlank() && !bdLocalTenDigitRegex.matches(cleanWa) -> formError = s.validationPhone
                            rateText.trim().length < 2 -> formError = s.validationRate
                            else -> onSave(
                                WorkerFormInput(
                                    existingWorkerId = existing?.id,
                                    name = name.trim(),
                                    categoryId = categoryId,
                                    areaId = areaId,
                                    // Firestore stores standard 11-digit BD mobile format (01XXXXXXXXX)
                                    phone = "0$cleanPhone",
                                    whatsapp = if (cleanWa.isNotBlank()) "0$cleanWa" else "",
                                    experienceYears = experienceYears,
                                    rateText = rateText.trim(),
                                    bio = bio.trim(),
                                    availableToday = availableToday
                                )
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_worker_profile_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(s.saveProfileBtn, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAreaSheet) {
        AreaSelectorSheet(
            language = language,
            selectedAreaId = areaId,
            allowAllOption = false,
            onSelectArea = { picked -> if (picked != null) areaId = picked },
            onDismiss = { showAreaSheet = false }
        )
    }

    if (showExampleSheet) {
        ExampleWorkerFormSheet(
            language = language,
            onDismiss = { showExampleSheet = false }
        )
    }
}

/**
 * Strips any leading Bangladesh country code (+880 / 880) or local 0 so the UI
 * displays +880 as a fixed prefix and keeps strictly up to 10 local digits (1XXXXXXXXX).
 */
private fun stripBdCountryPrefix(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    if (digits.startsWith("880")) {
        digits = digits.removePrefix("880")
    }
    if (digits.startsWith("0")) {
        digits = digits.removePrefix("0")
    }
    return digits.take(10)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExampleWorkerFormSheet(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val s = stringsFor(language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isBn = language == AppLanguage.BN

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isBn) "ফর্ম পূরণের উদাহরণ" else "Example Filled Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBn) "শুধু বোঝার জন্য নমুনা তথ্য" else "Sample guide only — enter your own details",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExampleFieldRow(s.fieldName, if (isBn) "রফিকুল ইসলাম" else "Rafiqul Islam")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldCategory, if (isBn) "ইলেকট্রিশিয়ান" else "Electrician")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldArea, if (isBn) "মিরপুর, ঢাকা" else "Mirpur, Dhaka")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldPhone, "+880 1712345678")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldWhatsapp, "+880 1712345678")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldExperience, if (isBn) "৬ বছর" else "6 years")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(s.fieldRate, if (isBn) "৳৩৫০ ভিজিট" else "৳350 visit")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ExampleFieldRow(
                        s.fieldBio,
                        if (isBn) {
                            "বাসা ও অফিসের ওয়্যারিং, ফ্যান, সুইচবোর্ড ও আইপিএস মেরামতের কাজ দ্রুত ও যত্নসহকারে করি।"
                        } else {
                            "Experienced in home & office wiring, ceiling fans, switchboards, and IPS repairs."
                        }
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("close_example_sheet_button")
            ) {
                Text(if (isBn) "বুঝেছি" else "Got it", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ExampleFieldRow(label: String, sampleValue: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = sampleValue,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
