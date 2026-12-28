package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkerFormScreen(
    language: AppLanguage,
    existing: WorkerProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (WorkerFormInput) -> Unit
) {
    BackHandler { onBack() }
    val s = stringsFor(language)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var categoryId by remember(existing) { mutableStateOf(existing?.categoryId ?: "electrician") }
    var areaId by remember(existing) { mutableStateOf(existing?.areaId ?: "dhaka_mirpur") }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var whatsapp by remember(existing) { mutableStateOf(existing?.whatsapp.orEmpty()) }
    var experienceYears by remember(existing) { mutableIntStateOf(existing?.experienceYears?.toInt() ?: 2) }
    var rateText by remember(existing) { mutableStateOf(existing?.rateText.orEmpty()) }
    var bio by remember(existing) { mutableStateOf(existing?.bio.orEmpty()) }
    var availableToday by remember(existing) { mutableStateOf(existing?.availableToday ?: true) }
    var showAreaSheet by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val bdPhoneRegex = remember { Regex("^01[3-9][0-9]{8}$") }
    val selectedArea = remember(areaId) { BangladeshLocations.byId(areaId) }

    Scaffold(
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
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) { name = it; formError = null } },
                    label = { Text(s.fieldName) },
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
                        phone = value.filter { it.isDigit() }.take(11)
                        formError = null
                    },
                    label = { Text(s.fieldPhone) },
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
                        whatsapp = value.filter { it.isDigit() }.take(11)
                        formError = null
                    },
                    label = { Text(s.fieldWhatsapp) },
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
                        when {
                            name.trim().length < 2 -> formError = s.validationName
                            !bdPhoneRegex.matches(phone.trim()) -> formError = s.validationPhone
                            whatsapp.isNotBlank() && !bdPhoneRegex.matches(whatsapp.trim()) -> formError = s.validationPhone
                            rateText.trim().length < 2 -> formError = s.validationRate
                            else -> onSave(
                                WorkerFormInput(
                                    existingWorkerId = existing?.id,
                                    name = name.trim(),
                                    categoryId = categoryId,
                                    areaId = areaId,
                                    phone = phone.trim(),
                                    whatsapp = whatsapp.trim(),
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
}
