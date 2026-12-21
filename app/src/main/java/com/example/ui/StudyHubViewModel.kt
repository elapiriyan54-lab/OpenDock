package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CredentialVaultBridge
import com.example.data.SiteCredentials
import com.example.data.StudySiteEntity
import com.example.data.StudySiteRepository
import com.example.data.UserPreferences
import com.example.util.AutoFillHelper
import com.example.util.ImageBase64Util
import com.example.util.InputSanitizer
import com.example.util.UrlValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StarterSite(
    val name: String,
    val url: String
)

val DEFAULT_STARTER_SITES = listOf(
    StarterSite("Khan Academy", "https://www.khanacademy.org"),
    StarterSite("Wikipedia", "https://en.wikipedia.org"),
    StarterSite("MDN Web Docs", "https://developer.mozilla.org"),
    StarterSite("GitHub", "https://github.com"),
    StarterSite("WolframAlpha", "https://www.wolframalpha.com")
)

data class AddEditModalState(
    val isVisible: Boolean = false,
    val editingSite: StudySiteEntity? = null,
    val name: String = "",
    val url: String = "",
    val logoBase64: String? = null,
    val autoFillEnabled: Boolean = false,
    val autoFillAutoSubmit: Boolean = false,
    val autoFillUsername: String = "",
    val autoFillPassword: String = "",
    val hasExistingCredentials: Boolean = false,
    val isProcessingImage: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: Boolean = false,
    val urlError: UrlValidator.UrlError? = null,
    val imageError: Boolean = false,
    val vaultError: Boolean = false
)

sealed interface HubSnackbarEvent {
    data class Saved(val name: String) : HubSnackbarEvent
    data class Updated(val name: String) : HubSnackbarEvent
    data class Deleted(val site: StudySiteEntity) : HubSnackbarEvent
    data object NoBrowser : HubSnackbarEvent
    data object NoApp : HubSnackbarEvent
    data object VaultError : HubSnackbarEvent
}

data class StudyHubUiState(
    val sites: List<StudySiteEntity> = emptyList(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val userName: String = "",
    val isUserNameDialogVisible: Boolean = false,
    val isAboutVisible: Boolean = false,
    val isLoaded: Boolean = false,
    val modalState: AddEditModalState = AddEditModalState(),
    val pendingDeleteSite: StudySiteEntity? = null,
    val activeBrowserSite: StudySiteEntity? = null
)

class StudyHubViewModel(
    private val repository: StudySiteRepository,
    private val userPreferences: UserPreferences,
    private val credentialVault: CredentialVaultBridge,
    filterDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val userName = MutableStateFlow(userPreferences.getUserName())
    private val isUserNameDialogVisible = MutableStateFlow(false)
    private val isAboutVisible = MutableStateFlow(false)
    private val modalState = MutableStateFlow(AddEditModalState())
    private val pendingDeleteSite = MutableStateFlow<StudySiteEntity?>(null)
    private val activeBrowserSite = MutableStateFlow<StudySiteEntity?>(null)

    private val _events = MutableSharedFlow<HubSnackbarEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HubSnackbarEvent> = _events.asSharedFlow()

    // Filter off the main thread so 100+ sites filter instantaneously with zero lag.
    private val filteredSitesFlow = combine(
        repository.allSites,
        searchQuery
    ) { all, query ->
        val trimmed = query.trim().lowercase()
        val matching = if (trimmed.isEmpty()) {
            all
        } else {
            all.filter { site ->
                site.name.lowercase().contains(trimmed) ||
                    site.url.lowercase().contains(trimmed)
            }
        }
        all.size to matching
    }
        .onStart { emit(0 to emptyList()) }
        .flowOn(filterDispatcher)

    val uiState: StateFlow<StudyHubUiState> = combine(
        filteredSitesFlow,
        searchQuery,
        userName,
        isUserNameDialogVisible,
        isAboutVisible,
        modalState,
        pendingDeleteSite,
        activeBrowserSite
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val countsPair = values[0] as Pair<Int, List<StudySiteEntity>>
        StudyHubUiState(
            sites = countsPair.second,
            totalCount = countsPair.first,
            searchQuery = values[1] as String,
            userName = values[2] as String,
            isUserNameDialogVisible = values[3] as Boolean,
            isAboutVisible = values[4] as Boolean,
            isLoaded = true,
            modalState = values[5] as AddEditModalState,
            pendingDeleteSite = values[6] as StudySiteEntity?,
            activeBrowserSite = values[7] as StudySiteEntity?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StudyHubUiState(userName = userPreferences.getUserName())
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun openUserNameDialog() {
        isUserNameDialogVisible.value = true
    }

    fun dismissUserNameDialog() {
        isUserNameDialogVisible.value = false
    }

    fun saveUserName(name: String) {
        val cleaned = InputSanitizer.sanitizeName(name).take(40)
        userPreferences.setUserName(cleaned)
        userName.value = cleaned
        isUserNameDialogVisible.value = false
    }

    fun togglePin(site: StudySiteEntity) {
        viewModelScope.launch {
            repository.setPinned(site.id, !site.isPinned)
        }
    }

    fun openAddModal() {
        modalState.value = AddEditModalState(isVisible = true)
    }

    fun openEditModal(site: StudySiteEntity) {
        val hasVaultEntry = site.autoFillEnabled && credentialVault.hasCredentials(site.id)
        // Load username for convenience only on exact same origin; never pre-fill plaintext password into UI state.
        val existingCreds = if (hasVaultEntry) {
            credentialVault.getCredentialsForUrl(site.id, site.url)
        } else {
            null
        }
        modalState.value = AddEditModalState(
            isVisible = true,
            editingSite = site,
            name = site.name,
            url = site.url,
            logoBase64 = site.logoBase64,
            autoFillEnabled = site.autoFillEnabled,
            autoFillAutoSubmit = site.autoFillAutoSubmit,
            autoFillUsername = existingCreds?.username.orEmpty(),
            autoFillPassword = "",
            hasExistingCredentials = existingCreds != null
        )
    }

    fun dismissModal() {
        // Clear any typed password from memory immediately on close.
        modalState.value = AddEditModalState(isVisible = false)
    }

    fun onModalNameChange(name: String) {
        modalState.update { it.copy(name = name, nameError = false) }
    }

    fun onModalUrlChange(url: String) {
        modalState.update { it.copy(url = url, urlError = null) }
    }

    fun onAutoFillToggle(enabled: Boolean) {
        modalState.update {
            it.copy(
                autoFillEnabled = enabled,
                autoFillAutoSubmit = if (enabled) it.autoFillAutoSubmit else false,
                vaultError = false
            )
        }
    }

    fun onAutoFillAutoSubmitToggle(enabled: Boolean) {
        modalState.update { it.copy(autoFillAutoSubmit = enabled) }
    }

    fun onAutoFillUsernameChange(username: String) {
        modalState.update { it.copy(autoFillUsername = username, vaultError = false) }
    }

    fun onAutoFillPasswordChange(password: String) {
        modalState.update { it.copy(autoFillPassword = password, vaultError = false) }
    }

    fun onImageProcessingStarted() {
        modalState.update { it.copy(isProcessingImage = true, imageError = false) }
    }

    fun onImageEncoded(result: Result<String>) {
        result.fold(
            onSuccess = { base64 ->
                if (ImageBase64Util.isSafeBase64Image(base64)) {
                    modalState.update {
                        it.copy(
                            logoBase64 = base64,
                            isProcessingImage = false,
                            imageError = false
                        )
                    }
                } else {
                    modalState.update {
                        it.copy(
                            isProcessingImage = false,
                            imageError = true
                        )
                    }
                }
            },
            onFailure = {
                modalState.update {
                    it.copy(
                        isProcessingImage = false,
                        imageError = true
                    )
                }
            }
        )
    }

    fun removeModalLogo() {
        modalState.update { it.copy(logoBase64 = null, imageError = false) }
    }

    fun saveModal() {
        val current = modalState.value
        if (current.isSaving || current.isProcessingImage) return

        val sanitizedName = InputSanitizer.sanitizeName(current.name)
        val trimmedUrl = current.url.trim()
        val nameMissing = sanitizedName.isEmpty()
        val urlValidation = UrlValidator.validate(trimmedUrl)

        if (nameMissing || urlValidation != null) {
            modalState.update {
                it.copy(
                    nameError = nameMissing,
                    urlError = urlValidation
                )
            }
            return
        }

        val safeLogo = current.logoBase64?.takeIf { ImageBase64Util.isSafeBase64Image(it) }
        val editing = current.editingSite
        val typedUsername = current.autoFillUsername.trim()
        val typedPassword = current.autoFillPassword
        val wantAutoFill = current.autoFillEnabled
        val wantAutoSubmit = wantAutoFill && current.autoFillAutoSubmit

        modalState.update { it.copy(isSaving = true, vaultError = false) }

        viewModelScope.launch {
            var effectiveAutoFill = wantAutoFill
            var effectiveAutoSubmit = wantAutoSubmit
            var vaultFailed = false

            if (editing == null) {
                val newId = repository.addSite(
                    name = sanitizedName,
                    url = trimmedUrl,
                    logoBase64 = safeLogo,
                    autoFillEnabled = false,
                    autoFillAutoSubmit = false
                )
                if (wantAutoFill && (typedUsername.isNotEmpty() || typedPassword.isNotEmpty())) {
                    val savedOk = credentialVault.saveCredentials(
                        siteId = newId,
                        savedUrl = trimmedUrl,
                        username = typedUsername,
                        password = typedPassword
                    )
                    if (savedOk) {
                        repository.updateSite(
                            existing = StudySiteEntity(
                                id = newId,
                                name = sanitizedName,
                                url = trimmedUrl,
                                logoBase64 = safeLogo
                            ),
                            name = sanitizedName,
                            url = trimmedUrl,
                            logoBase64 = safeLogo,
                            autoFillEnabled = true,
                            autoFillAutoSubmit = wantAutoSubmit
                        )
                    } else {
                        vaultFailed = true
                    }
                }
                _events.tryEmit(HubSnackbarEvent.Saved(sanitizedName))
            } else {
                if (!wantAutoFill) {
                    credentialVault.deleteCredentials(editing.id)
                    effectiveAutoFill = false
                    effectiveAutoSubmit = false
                } else if (typedPassword.isNotEmpty()) {
                    val savedOk = credentialVault.saveCredentials(
                        siteId = editing.id,
                        savedUrl = trimmedUrl,
                        username = typedUsername,
                        password = typedPassword
                    )
                    if (!savedOk) {
                        vaultFailed = true
                        effectiveAutoFill = editing.autoFillEnabled
                        effectiveAutoSubmit = editing.autoFillAutoSubmit
                    }
                } else if (current.hasExistingCredentials) {
                    val sameOrigin = AutoFillHelper.isExactSameOrigin(editing.url, trimmedUrl)
                    if (!sameOrigin) {
                        // Never silently carry an old host's password over to a different origin.
                        credentialVault.deleteCredentials(editing.id)
                        effectiveAutoFill = false
                        effectiveAutoSubmit = false
                    } else {
                        // User kept existing password on the exact same origin; re-encrypt only if username changed.
                        val existingCreds = credentialVault.getCredentialsForUrl(editing.id, editing.url)
                        if (existingCreds != null) {
                            if (existingCreds.username != typedUsername) {
                                val savedOk = credentialVault.saveCredentials(
                                    siteId = editing.id,
                                    savedUrl = trimmedUrl,
                                    username = typedUsername,
                                    password = existingCreds.password
                                )
                                if (!savedOk) vaultFailed = true
                            }
                        } else {
                            effectiveAutoFill = false
                            effectiveAutoSubmit = false
                        }
                    }
                } else if (typedUsername.isNotEmpty()) {
                    // Username-only optional entry.
                    val savedOk = credentialVault.saveCredentials(
                        siteId = editing.id,
                        savedUrl = trimmedUrl,
                        username = typedUsername,
                        password = ""
                    )
                    if (!savedOk) vaultFailed = true
                }

                repository.updateSite(
                    existing = editing,
                    name = sanitizedName,
                    url = trimmedUrl,
                    logoBase64 = safeLogo,
                    autoFillEnabled = effectiveAutoFill,
                    autoFillAutoSubmit = effectiveAutoSubmit
                )
                _events.tryEmit(HubSnackbarEvent.Updated(sanitizedName))
            }

            if (vaultFailed) {
                _events.tryEmit(HubSnackbarEvent.VaultError)
            }
            // Clear password fields from state immediately after saving.
            modalState.value = AddEditModalState(isVisible = false)
        }
    }

    fun getCredentialsForBrowser(site: StudySiteEntity, currentUrl: String): SiteCredentials? {
        if (!site.autoFillEnabled) return null
        return credentialVault.getCredentialsForUrl(site.id, currentUrl)
    }

    fun addStarterSite(starter: StarterSite) {
        val safeName = InputSanitizer.sanitizeName(starter.name)
        if (!UrlValidator.isSafeHttpUrl(starter.url) || safeName.isEmpty()) return
        viewModelScope.launch {
            repository.addSite(name = safeName, url = starter.url, logoBase64 = null)
            _events.tryEmit(HubSnackbarEvent.Saved(safeName))
        }
    }

    fun requestDelete(site: StudySiteEntity) {
        pendingDeleteSite.value = site
    }

    fun cancelDelete() {
        pendingDeleteSite.value = null
    }

    fun confirmDelete() {
        val site = pendingDeleteSite.value ?: return
        pendingDeleteSite.value = null
        // Wipe encrypted credentials immediately on site deletion; Undo restores bookmark only.
        credentialVault.deleteCredentials(site.id)
        viewModelScope.launch {
            repository.deleteSite(site)
            _events.tryEmit(
                HubSnackbarEvent.Deleted(
                    site.copy(autoFillEnabled = false, autoFillAutoSubmit = false)
                )
            )
        }
    }

    fun undoDelete(site: StudySiteEntity) {
        viewModelScope.launch {
            repository.restoreSite(site)
        }
    }

    fun openWebsite(site: StudySiteEntity) {
        if (!UrlValidator.isSafeHttpUrl(site.url)) {
            _events.tryEmit(HubSnackbarEvent.NoBrowser)
            return
        }
        activeBrowserSite.value = site
        viewModelScope.launch {
            repository.markOpened(site.id)
        }
    }

    fun closeWebsite() {
        activeBrowserSite.value = null
    }

    fun notifyNoBrowser() {
        _events.tryEmit(HubSnackbarEvent.NoBrowser)
    }

    fun openAbout() {
        isAboutVisible.value = true
    }

    fun closeAbout() {
        isAboutVisible.value = false
    }

    fun notifyNoApp() {
        _events.tryEmit(HubSnackbarEvent.NoApp)
    }
}

class StudyHubViewModelFactory(
    private val repository: StudySiteRepository,
    private val userPreferences: UserPreferences,
    private val credentialVault: CredentialVaultBridge
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudyHubViewModel::class.java)) {
            return StudyHubViewModel(repository, userPreferences, credentialVault) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
