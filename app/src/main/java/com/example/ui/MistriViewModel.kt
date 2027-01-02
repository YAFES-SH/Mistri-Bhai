package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.MistriRepository
import com.example.data.firebase.WorkerFormInput
import com.example.data.local.PreferencesStore
import com.example.data.model.AppFeedback
import com.example.data.model.AppNotification
import com.example.data.model.BangladeshLocations
import com.example.data.model.DemoCatalog
import com.example.data.model.FeedbackStatus
import com.example.data.model.FeedbackType
import com.example.data.model.MistriCatalog
import com.example.data.model.NotificationType
import com.example.data.model.ReportReason
import com.example.data.model.SortOption
import com.example.data.model.UiState
import com.example.data.model.WorkerProfile
import com.example.data.model.WorkerReview
import com.example.data.model.WorkerStatus
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.util.BanglishSearch
import com.example.util.ImageCompressor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DirectoryFilter(
    val categoryId: String? = null,
    val areaId: String? = null,
    val availableOnly: Boolean = false,
    val query: String = "",
    val sortBy: SortOption = SortOption.RATING
)

sealed interface SnackbarEvent {
    data class Info(val message: String) : SnackbarEvent
    data class Error(val message: String) : SnackbarEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class MistriViewModel(
    private val currentUserId: String?,
    private val isDemoMode: Boolean = false,
    private val repository: MistriRepository,
    private val prefs: PreferencesStore
) : ViewModel() {

    val isSignedIn: Boolean = !currentUserId.isNullOrBlank()
    val isAdmin: Boolean = isSignedIn && repository.isCurrentUserAdmin()

    val language: StateFlow<AppLanguage> = prefs.language.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppLanguage.BN
    )

    val notificationsEnabled: StateFlow<Boolean> = prefs.notificationsEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = true
    )

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    }

    private val _filter = MutableStateFlow(DirectoryFilter())
    val filter: StateFlow<DirectoryFilter> = _filter.asStateFlow()

    private val _selectedWorkerId = MutableStateFlow<String?>(null)
    val selectedWorkerId: StateFlow<String?> = _selectedWorkerId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _workersLimit = MutableStateFlow(MistriRepository.DEFAULT_WORKERS_PAGE_SIZE)
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    // Per-worker Compose state so a single arrived photo recomposes ONLY that worker's avatar/row
    private val photoStates = HashMap<String, MutableState<Bitmap?>>()
    fun photo(id: String): MutableState<Bitmap?> =
        photoStates.getOrPut(id) { mutableStateOf(null) }

    // Synchronous Compose state for the search TextField so cursor & Bangla IME stay rock-solid
    var searchText by mutableStateOf("")
        private set

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val _userDisplayName = MutableStateFlow<String?>(null)
    val userDisplayName: StateFlow<String?> = _userDisplayName.asStateFlow()

    private val fetchedPhotoIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val savedArea = prefs.selectedAreaId.first()
            if (_filter.value.areaId == null && !savedArea.isNullOrBlank()) {
                _filter.value = _filter.value.copy(areaId = savedArea)
            }
        }
        if (isSignedIn && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.ensureUserProfile(language.value.code)
            }
            viewModelScope.launch {
                repository.observeUserDisplayName(currentUserId).collect { savedName ->
                    if (!savedName.isNullOrBlank()) {
                        _userDisplayName.value = savedName
                    }
                }
            }
        }
    }

    // Live area-scoped, paginated Firestore workers for signed-in users; isolated DemoCatalog ONLY in Demo mode.
    val workersState: StateFlow<UiState<List<WorkerProfile>>> = when {
        !isSignedIn && isDemoMode -> {
            MutableStateFlow<UiState<List<WorkerProfile>>>(UiState.Success(DemoCatalog.workers)).asStateFlow()
        }
        !isSignedIn -> {
            MutableStateFlow<UiState<List<WorkerProfile>>>(UiState.Success(emptyList())).asStateFlow()
        }
        else -> {
            combine(
                _filter.map { it.areaId }.distinctUntilChanged(),
                _workersLimit
            ) { areaId, limit -> areaId to limit }
                .flatMapLatest { (areaId, limit) ->
                    repository.observeApprovedWorkers(areaId = areaId, limit = limit)
                }
                .onEach { _isLoadingMore.value = false }
                .map<List<WorkerProfile>, UiState<List<WorkerProfile>>> { UiState.Success(it) }
                .catch { error ->
                    _isLoadingMore.value = false
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load workers"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }
    }

    val hasMoreWorkers: StateFlow<Boolean> = if (!isSignedIn || isDemoMode) {
        MutableStateFlow(false).asStateFlow()
    } else {
        combine(workersState, _workersLimit) { state, limit ->
            val count = (state as? UiState.Success)?.data?.size ?: 0
            count >= limit
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )
    }

    private val indexedWorkers: StateFlow<UiState<List<Pair<WorkerProfile, String>>>> =
        workersState
            .map { state ->
                when (state) {
                    is UiState.Loading -> UiState.Loading
                    is UiState.Error -> state
                    is UiState.Success -> {
                        val indexed = state.data.map { worker ->
                            val cat = MistriCatalog.categoryById(worker.categoryId)
                            val area = MistriCatalog.areaById(worker.areaId)
                            val district = BangladeshLocations.districtById(area.districtId)
                            val division = BangladeshLocations.divisionById(area.divisionId)
                            val blob = BanglishSearch.buildIndex(
                                worker.name,
                                worker.bio,
                                worker.rateText,
                                cat.bn,
                                cat.en,
                                BanglishSearch.categoryAliasText(worker.categoryId),
                                area.bn,
                                area.en,
                                district.bn,
                                district.en,
                                division.bn,
                                division.en,
                                BanglishSearch.locationAliasText(area.id, area.districtId, area.divisionId)
                            )
                            worker to blob
                        }
                        UiState.Success(indexed)
                    }
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = if (isSignedIn) UiState.Loading else UiState.Success(emptyList())
            )

    val filteredWorkers: StateFlow<UiState<List<WorkerProfile>>> = combine(
        indexedWorkers,
        _filter
    ) { state, activeFilter ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = activeFilter.query.trim()
                val filtered = state.data.asSequence()
                    .filter { (worker, searchBlob) ->
                        (activeFilter.categoryId == null || worker.categoryId == activeFilter.categoryId) &&
                            (activeFilter.areaId == null || worker.areaId == activeFilter.areaId) &&
                            (!activeFilter.availableOnly || worker.availableToday) &&
                            (q.isEmpty() || BanglishSearch.matches(searchBlob, q))
                    }
                    .map { it.first }
                    .toList()
                val sorted = when (activeFilter.sortBy) {
                    SortOption.RATING -> filtered.sortedWith(
                        compareByDescending<WorkerProfile> { it.availableToday }
                            .thenByDescending { it.avgRating }
                            .thenByDescending { it.experienceYears }
                    )
                    SortOption.EXPERIENCE -> filtered.sortedWith(
                        compareByDescending<WorkerProfile> { it.experienceYears }
                            .thenByDescending { it.availableToday }
                    )
                    SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                UiState.Success(sorted)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (isSignedIn || isDemoMode) UiState.Loading else UiState.Success(emptyList())
        )

    val myWorkerState: StateFlow<UiState<WorkerProfile?>> =
        if (!isSignedIn || currentUserId.isNullOrBlank()) {
            MutableStateFlow<UiState<WorkerProfile?>>(UiState.Success(null)).asStateFlow()
        } else {
            repository.observeMyWorkers(currentUserId)
                .map<List<WorkerProfile>, UiState<WorkerProfile?>> { list ->
                    UiState.Success(list.firstOrNull())
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load profile"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val pendingAdminWorkersState: StateFlow<UiState<List<WorkerProfile>>> =
        if (!isAdmin) {
            MutableStateFlow<UiState<List<WorkerProfile>>>(UiState.Success(emptyList())).asStateFlow()
        } else {
            repository.observePendingWorkersForAdmin()
                .map<List<WorkerProfile>, UiState<List<WorkerProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load moderation queue"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val adminFeedbackState: StateFlow<UiState<List<AppFeedback>>> =
        if (!isAdmin) {
            MutableStateFlow<UiState<List<AppFeedback>>>(UiState.Success(emptyList())).asStateFlow()
        } else {
            repository.observeAppFeedbackForAdmin()
                .map<List<AppFeedback>, UiState<List<AppFeedback>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load feedback"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        if (!isSignedIn || currentUserId.isNullOrBlank()) {
            MutableStateFlow<UiState<List<AppNotification>>>(UiState.Success(emptyList())).asStateFlow()
        } else {
            repository.observeNotifications(currentUserId)
                .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load notifications"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        }

    val unreadNotificationsCount: StateFlow<Int> = notificationsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { !it.read } ?: 0
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val selectedWorkerReviews: StateFlow<UiState<List<WorkerReview>>> =
        _selectedWorkerId.flatMapLatest { workerId ->
            when {
                workerId.isNullOrBlank() || !isSignedIn -> flowOf(UiState.Success(emptyList()))
                else -> repository.observeReviewsForWorker(workerId)
                    .map<List<WorkerReview>, UiState<List<WorkerReview>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load reviews"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(emptyList())
        )

    fun toggleLanguage() {
        val next = if (language.value == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
        viewModelScope.launch {
            prefs.setLanguage(next)
            if (isSignedIn) {
                repository.ensureUserProfile(next.code)
            }
        }
    }

    fun selectArea(areaId: String?) {
        if (_filter.value.areaId != areaId) {
            _workersLimit.value = MistriRepository.DEFAULT_WORKERS_PAGE_SIZE
            _isLoadingMore.value = false
        }
        _filter.value = _filter.value.copy(areaId = areaId)
        viewModelScope.launch {
            prefs.setSelectedArea(areaId)
        }
    }

    fun selectCategory(categoryId: String?) {
        _filter.value = _filter.value.copy(categoryId = categoryId)
    }

    fun setAvailableOnly(enabled: Boolean) {
        _filter.value = _filter.value.copy(availableOnly = enabled)
    }

    fun setSearchQuery(query: String) {
        searchText = query
        _filter.value = _filter.value.copy(query = query)
    }

    fun setSortOption(option: SortOption) {
        _filter.value = _filter.value.copy(sortBy = option)
    }

    fun resetFilters() {
        searchText = ""
        _workersLimit.value = MistriRepository.DEFAULT_WORKERS_PAGE_SIZE
        _isLoadingMore.value = false
        _filter.value = DirectoryFilter()
        viewModelScope.launch { prefs.setSelectedArea(null) }
    }

    fun loadMoreWorkers() {
        if (!isSignedIn || isDemoMode) return
        if (!hasMoreWorkers.value || _isLoadingMore.value) return
        _isLoadingMore.value = true
        _workersLimit.value += MistriRepository.DEFAULT_WORKERS_PAGE_SIZE
    }

    fun selectWorker(workerId: String?) {
        _selectedWorkerId.value = workerId
    }

    fun ensurePhotoLoaded(worker: WorkerProfile) {
        if (!isSignedIn || !worker.hasPhoto) return
        if (fetchedPhotoIds.contains(worker.id)) return
        fetchedPhotoIds.add(worker.id)
        viewModelScope.launch {
            repository.fetchWorkerPhoto(worker.id).onSuccess { dataUri ->
                val bmp = withContext(Dispatchers.Default) {
                    ImageCompressor.decodeDataUri(dataUri)?.also { it.prepareToDraw() }
                }
                if (bmp != null) {
                    photo(worker.id).value = bmp
                }
            }
        }
    }

    fun saveWorkerProfile(input: WorkerFormInput, onSuccess: () -> Unit) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveWorkerProfile(input)
            _isBusy.value = false
            result.onSuccess {
                val msg = if (input.existingWorkerId.isNullOrBlank()) s.profileSavedPending else s.profileUpdated
                _snackbarEvents.emit(SnackbarEvent.Info(msg))
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to save profile"))
            }
        }
    }

    fun toggleMyAvailability(workerId: String, availableToday: Boolean) {
        viewModelScope.launch {
            repository.toggleAvailability(workerId, availableToday)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to update availability"))
                }
        }
    }

    fun uploadWorkerPhoto(context: Context, workerId: String, uri: Uri) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val compressed = ImageCompressor.compressToDataUri(context, uri)
            compressed.onSuccess { dataUri ->
                repository.uploadWorkerPhoto(workerId, dataUri)
                    .onSuccess {
                        val bmp = withContext(Dispatchers.Default) {
                            ImageCompressor.decodeDataUri(dataUri)?.also { it.prepareToDraw() }
                        }
                        if (bmp != null) {
                            photo(workerId).value = bmp
                            fetchedPhotoIds.add(workerId)
                        }
                        _snackbarEvents.emit(SnackbarEvent.Info(s.photoUpdated))
                    }
                    .onFailure { err ->
                        _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: s.photoError))
                    }
            }.onFailure {
                _snackbarEvents.emit(SnackbarEvent.Error(s.photoError))
            }
            _isBusy.value = false
        }
    }

    fun removeWorkerPhoto(workerId: String) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            repository.removeWorkerPhoto(workerId)
                .onSuccess {
                    photoStates[workerId]?.value = null
                    fetchedPhotoIds.remove(workerId)
                    _snackbarEvents.emit(SnackbarEvent.Info(s.photoRemoved))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: s.photoError))
                }
            _isBusy.value = false
        }
    }

    fun updateDisplayName(newName: String, onDone: () -> Unit) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserDisplayName(newName)
                .onSuccess { clean ->
                    _userDisplayName.value = clean
                    _snackbarEvents.emit(SnackbarEvent.Info(s.nameUpdated))
                    onDone()
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: s.validationName))
                }
            _isBusy.value = false
        }
    }

    fun deleteWorkerProfile(workerId: String, onDone: () -> Unit = {}) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteWorkerProfile(workerId)
            _isBusy.value = false
            res.onSuccess {
                photoStates[workerId]?.value = null
                fetchedPhotoIds.remove(workerId)
                _snackbarEvents.emit(SnackbarEvent.Info(s.profileDeleted))
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to delete profile"))
            }
        }
    }

    fun submitReview(worker: WorkerProfile, rating: Int, comment: String, onDone: () -> Unit) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitOrUpdateReview(worker, rating, comment)
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.emit(SnackbarEvent.Info(s.reviewSaved))
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to submit review"))
            }
        }
    }

    fun submitReport(workerId: String, reason: ReportReason, details: String, onDone: () -> Unit) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitReport(workerId, reason, details)
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.emit(SnackbarEvent.Info(s.reportSubmitted))
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to submit report"))
            }
        }
    }

    fun moderateWorker(worker: WorkerProfile, status: WorkerStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.moderateWorkerStatus(worker.id, status)
                .onSuccess {
                    if (status == WorkerStatus.APPROVED || status == WorkerStatus.SUSPENDED) {
                        val isApproved = status == WorkerStatus.APPROVED
                        repository.sendNotification(
                            recipientUid = worker.ownerUid,
                            type = if (isApproved) NotificationType.WORKER_APPROVED else NotificationType.WORKER_SUSPENDED,
                            titleBn = if (isApproved) "প্রোফাইল অনুমোদিত!" else "প্রোফাইল স্থগিত করা হয়েছে",
                            titleEn = if (isApproved) "Profile approved!" else "Profile suspended",
                            bodyBn = if (isApproved) {
                                "${worker.name}, আপনার মিস্ত্রি প্রোফাইল এখন লাইভ এবং এলাকার গ্রাহকরা দেখতে পাচ্ছেন।"
                            } else {
                                "${worker.name}, আপনার প্রোফাইলটি সাময়িকভাবে স্থগিত করা হয়েছে।"
                            },
                            bodyEn = if (isApproved) {
                                "${worker.name}, your worker profile is now live to customers in your area."
                            } else {
                                "${worker.name}, your worker profile has been temporarily suspended."
                            },
                            refId = worker.id
                        )
                    }
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Moderation failed"))
                }
            _isBusy.value = false
        }
    }

    fun submitAppFeedback(
        type: FeedbackType,
        message: String,
        deviceInfo: String,
        onDone: () -> Unit
    ) {
        val s = stringsFor(language.value)
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitAppFeedback(type, message, deviceInfo)
            _isBusy.value = false
            res.onSuccess {
                _snackbarEvents.emit(SnackbarEvent.Info(s.feedbackSubmitted))
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to submit feedback"))
            }
        }
    }

    fun updateFeedbackStatus(feedback: AppFeedback, status: FeedbackStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateFeedbackStatus(feedback.id, status)
                .onSuccess {
                    if (status == FeedbackStatus.RESOLVED) {
                        val isBug = feedback.feedbackType == FeedbackType.BUG
                        repository.sendNotification(
                            recipientUid = feedback.reporterUid,
                            type = NotificationType.FEEDBACK_RESOLVED,
                            titleBn = if (isBug) "বাগ রিপোর্ট সমাধান হয়েছে!" else "পরামর্শ গৃহীত হয়েছে!",
                            titleEn = if (isBug) "Bug report resolved!" else "Suggestion reviewed!",
                            bodyBn = "আপনার পাঠানো বার্তাটি অ্যাডমিন দেখেছেন ও সমাধান করেছেন। ধন্যবাদ!",
                            bodyEn = "Our team has reviewed and resolved your submission. Thank you!",
                            refId = feedback.id
                        )
                    }
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Error(err.localizedMessage ?: "Failed to update feedback"))
                }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationRead(notificationId) }
    }

    fun markAllNotificationsRead() {
        val unreadIds = (notificationsState.value as? UiState.Success)?.data
            ?.filter { !it.read }
            ?.map { it.id }
            .orEmpty()
        if (unreadIds.isNotEmpty()) {
            viewModelScope.launch { repository.markAllNotificationsRead(unreadIds) }
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch { repository.deleteNotification(notificationId) }
    }
}


