package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MistriCatalog
import com.example.data.model.SortOption
import com.example.data.model.UiState
import com.example.data.model.WorkerProfile
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.ui.DirectoryFilter
import com.example.ui.components.BanglaCountBadge
import com.example.ui.components.WorkerCard
import com.example.ui.components.WorkerCardPlaceholder

@Composable
fun WorkersListScreen(
    language: AppLanguage,
    filter: DirectoryFilter,
    searchText: String,
    workersState: UiState<List<WorkerProfile>>,
    photoFor: (String) -> MutableState<Bitmap?>,
    onToggleLanguage: () -> Unit,
    onOpenAreaPicker: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onToggleAvailableOnly: (Boolean) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onResetFilters: () -> Unit,
    onJoinAsWorkerClick: () -> Unit,
    onOpenWorkerDetail: (WorkerProfile) -> Unit,
    onCall: (WorkerProfile) -> Unit,
    onWhatsApp: (WorkerProfile) -> Unit,
    onEnsurePhoto: (WorkerProfile) -> Unit,
    avatarModifierProvider: @Composable (String) -> Modifier = { Modifier },
    hasMoreWorkers: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    showSignInCta: Boolean = false,
    onRequireSignIn: () -> Unit = {}
) {
    val s = stringsFor(language)
    val areaLabel = remember(filter.areaId, language) {
        if (filter.areaId == null) s.allAreas else MistriCatalog.areaById(filter.areaId).label(language)
    }
    val selectedCategory = remember(filter.categoryId) {
        filter.categoryId?.let { MistriCatalog.categoryById(it) }
    }
    val categoryLabel = remember(selectedCategory, language, s.allCategories) {
        selectedCategory?.label(language) ?: s.allCategories
    }
    val sortLabel = remember(filter.sortBy, filter.availableOnly, language) {
        when {
            filter.availableOnly -> s.availableOnly
            filter.sortBy == SortOption.EXPERIENCE -> s.sortExperience
            filter.sortBy == SortOption.NEWEST -> s.sortNewest
            else -> s.sortByLabel
        }
    }

    var showTradeMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val hasActiveFilters = filter.categoryId != null ||
        filter.areaId != null ||
        filter.availableOnly ||
        searchText.isNotBlank() ||
        filter.sortBy != SortOption.RATING

    // Automatically fetch the next page when scrolling close to the end of the loaded list
    LaunchedEffect(listState, hasMoreWorkers, isLoadingMore) {
        if (!hasMoreWorkers || isLoadingMore) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Title + live count badge + Language toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(s.navWorkers, style = MaterialTheme.typography.headlineMedium)
                    val count = (workersState as? UiState.Success)?.data?.size
                    if (count != null && count > 0) {
                        BanglaCountBadge(count = count, language = language)
                    }
                }
            }

            // Full-width search input backed directly by Compose state for rock-solid Bangla IME
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                placeholder = { Text(s.searchHint, maxLines = 1) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_search_input")
            )

            // Compact 3-pill Dropdown Filter Bar (Area | Trade | Sort & Availability)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterDropdownPill(
                    label = areaLabel,
                    icon = Icons.Rounded.LocationCity,
                    active = filter.areaId != null,
                    activeTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAreaPicker,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("list_area_picker_button")
                )

                Box(modifier = Modifier.weight(1f)) {
                    FilterDropdownPill(
                        label = categoryLabel,
                        icon = selectedCategory?.icon ?: Icons.Rounded.FilterList,
                        active = selectedCategory != null,
                        activeTint = selectedCategory?.accent ?: MaterialTheme.colorScheme.primary,
                        onClick = { showTradeMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trade_filter_dropdown_button")
                    )

                    DropdownMenu(
                        expanded = showTradeMenu,
                        onDismissRequest = { showTradeMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = s.allCategories,
                                    fontWeight = if (filter.categoryId == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (filter.categoryId == null) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            onClick = {
                                onSelectCategory(null)
                                showTradeMenu = false
                            },
                            modifier = Modifier.testTag("filter_cat_all")
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        MistriCatalog.categories.forEach { cat ->
                            val isSelected = filter.categoryId == cat.id
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cat.label(language),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        cat.icon,
                                        contentDescription = null,
                                        tint = cat.accent
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectCategory(cat.id)
                                    showTradeMenu = false
                                },
                                modifier = Modifier.testTag("filter_cat_${cat.id}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(0.95f)) {
                    val sortActive = filter.availableOnly || filter.sortBy != SortOption.RATING
                    FilterDropdownPill(
                        label = sortLabel,
                        icon = Icons.Rounded.SwapVert,
                        active = sortActive,
                        activeTint = MaterialTheme.colorScheme.secondary,
                        onClick = { showSortMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sort_filter_dropdown_button")
                    )

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = s.availableOnly,
                                    fontWeight = if (filter.availableOnly) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (filter.availableOnly) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (filter.availableOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                onToggleAvailableOnly(!filter.availableOnly)
                                showSortMenu = false
                            },
                            modifier = Modifier.testTag("available_only_menu_item")
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        val sortOptions = listOf(
                            SortOption.RATING to s.sortRating,
                            SortOption.EXPERIENCE to s.sortExperience,
                            SortOption.NEWEST to s.sortNewest
                        )
                        sortOptions.forEach { (option, label) ->
                            val isSelected = filter.sortBy == option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectSort(option)
                                    showSortMenu = false
                                },
                                modifier = Modifier.testTag("sort_option_${option.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (hasActiveFilters) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onResetFilters,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_filters_inline_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.resetFilters, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when {
            workersState is UiState.Loading -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(3) {
                        WorkerCardPlaceholder()
                    }
                }
            }

            workersState is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(workersState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onResetFilters, modifier = Modifier.height(48.dp)) {
                            Text(s.retryBtn)
                        }
                    }
                }
            }

            workersState is UiState.Success && workersState.data.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (hasActiveFilters) Icons.Rounded.SearchOff else Icons.Rounded.Handyman,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (hasActiveFilters) s.noWorkersFound else s.emptyLiveTitle,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (hasActiveFilters) s.noWorkersTip else s.emptyLiveSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (hasActiveFilters) {
                                OutlinedButton(
                                    onClick = onResetFilters,
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp).testTag("reset_filters_button")
                                ) {
                                    Text(s.resetFilters)
                                }
                            }
                            if (showSignInCta && !hasActiveFilters) {
                                Button(
                                    onClick = onRequireSignIn,
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp).testTag("workers_empty_sign_in_button")
                                ) {
                                    Text(s.signInShort)
                                }
                            } else {
                                Button(
                                    onClick = onJoinAsWorkerClick,
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(s.joinWorkerTitle)
                                }
                            }
                        }
                    }
                }
            }

            workersState is UiState.Success -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = workersState.data,
                        key = { it.id },
                        contentType = { "worker_card" }
                    ) { worker ->
                        LaunchedEffect(worker.id, worker.hasPhoto) {
                            onEnsurePhoto(worker)
                        }
                        val bitmap by photoFor(worker.id)
                        WorkerCard(
                            worker = worker,
                            bitmap = bitmap,
                            language = language,
                            onOpenDetail = { onOpenWorkerDetail(worker) },
                            onCall = { onCall(worker) },
                            onWhatsApp = { onWhatsApp(worker) },
                            modifier = Modifier.animateItem(),
                            avatarModifier = avatarModifierProvider(worker.id)
                        )
                    }
                    if (hasMoreWorkers) {
                        item(key = "load_more_workers") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    enabled = !isLoadingMore,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("load_more_workers_button")
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(s.loadingText)
                                    } else {
                                        Text(if (language == AppLanguage.BN) "আরো দেখুন" else "Load more")
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) {
        activeTint.copy(alpha = 0.13f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = if (active) {
        activeTint.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.48f)
    }
    val iconColor = if (active) activeTint else MaterialTheme.colorScheme.onSurfaceVariant
    val textColor = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
