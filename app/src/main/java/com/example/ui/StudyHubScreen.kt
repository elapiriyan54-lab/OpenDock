package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AboutContactOverlay
import com.example.ui.components.AddEditWebsiteBottomSheet
import com.example.ui.components.EmptyHubState
import com.example.ui.components.EmptySearchState
import com.example.ui.components.GradientPillButton
import com.example.ui.components.InAppBrowserOverlay
import com.example.ui.components.WebsitePortalCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoGlowEnd
import com.example.ui.theme.IndigoGlowStart
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldBorder
import com.example.ui.theme.WarmGoldSurface

@Composable
fun StudyHubScreen(
    viewModel: StudyHubViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HubSnackbarEvent.Saved -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_saved, event.name),
                        duration = SnackbarDuration.Short
                    )
                }
                is HubSnackbarEvent.Updated -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_updated, event.name),
                        duration = SnackbarDuration.Short
                    )
                }
                is HubSnackbarEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_deleted, event.site.name),
                        actionLabel = context.getString(R.string.snackbar_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.site)
                    }
                }
                HubSnackbarEvent.NoBrowser -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_no_browser),
                        duration = SnackbarDuration.Short
                    )
                }
                HubSnackbarEvent.NoApp -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.snackbar_no_app),
                        duration = SnackbarDuration.Short
                    )
                }
                HubSnackbarEvent.VaultError -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(R.string.autofill_status_error_vault),
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .drawBehind {
                // Subtle teal-indigo atmospheric radial glows matching the reference screenshots
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1E3A5F).copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.55f, size.height * 0.16f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.55f, size.height * 0.16f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0E7490).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.86f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.90f, size.height * 0.86f)
                )
            }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    // Header matching reference screenshot: gold emblem + App Name + warm-gold User Name + glowing indigo "+" circle
                    PortalHeader(
                        userName = uiState.userName,
                        onUserNameClick = viewModel::openUserNameDialog,
                        onAboutClick = viewModel::openAbout,
                        onAddClick = viewModel::openAddModal
                    )

                    // Pill Search Bar (always crisp & accessible right below header)
                    PortalSearchBar(
                        query = uiState.searchQuery,
                        totalCount = uiState.totalCount,
                        onQueryChange = viewModel::onSearchQueryChange
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Content area
                    if (uiState.isLoaded && uiState.totalCount == 0) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyHubState(
                                onAddClick = viewModel::openAddModal,
                                onStarterClick = viewModel::addStarterSite
                            )
                        }
                    } else {
                        // Section Row: SAVED PORTALS  |  10 of 104
                        SectionHeaderRow(
                            shownCount = uiState.sites.size,
                            totalCount = uiState.totalCount,
                            isFiltered = uiState.searchQuery.isNotBlank()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.isLoaded && uiState.sites.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptySearchState(
                                    onClearSearch = { viewModel.onSearchQueryChange("") }
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("websites_list"),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 2.dp,
                                    bottom = 28.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.sites,
                                    key = { it.id }
                                ) { site ->
                                    WebsitePortalCard(
                                        site = site,
                                        onGoClick = { viewModel.openWebsite(site) },
                                        onTogglePin = { viewModel.togglePin(site) },
                                        onEditClick = { viewModel.openEditModal(site) },
                                        onDeleteClick = { viewModel.requestDelete(site) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add / Edit Website Modal Bottom Sheet
        if (uiState.modalState.isVisible) {
            AddEditWebsiteBottomSheet(
                state = uiState.modalState,
                onNameChange = viewModel::onModalNameChange,
                onUrlChange = viewModel::onModalUrlChange,
                onAutoFillToggle = viewModel::onAutoFillToggle,
                onAutoFillAutoSubmitToggle = viewModel::onAutoFillAutoSubmitToggle,
                onAutoFillUsernameChange = viewModel::onAutoFillUsernameChange,
                onAutoFillPasswordChange = viewModel::onAutoFillPasswordChange,
                onImageProcessingStarted = viewModel::onImageProcessingStarted,
                onImageEncoded = viewModel::onImageEncoded,
                onRemoveLogo = viewModel::removeModalLogo,
                onSave = viewModel::saveModal,
                onDismiss = viewModel::dismissModal
            )
        }

        // Edit User Display Name Dialog
        if (uiState.isUserNameDialogVisible) {
            EditUserNameDialog(
                initialName = uiState.userName,
                onSave = viewModel::saveUserName,
                onDismiss = viewModel::dismissUserNameDialog
            )
        }

        // Delete Confirmation Dialog
        val pendingDelete = uiState.pendingDeleteSite
        if (pendingDelete != null) {
            AlertDialog(
                onDismissRequest = viewModel::cancelDelete,
                containerColor = ObsidianSurfaceElevated,
                title = {
                    Text(
                        text = stringResource(R.string.delete_confirm_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.delete_confirm_body, pendingDelete.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::confirmDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("confirm_delete_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = viewModel::cancelDelete,
                        modifier = Modifier.testTag("cancel_delete_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }
            )
        }

        // Dedicated About & Contact (Qubits Branding) Overlay
        AnimatedVisibility(
            visible = uiState.isAboutVisible,
            enter = fadeIn() + slideInVertically { it / 14 },
            exit = fadeOut() + slideOutVertically { it / 14 }
        ) {
            AboutContactOverlay(
                userName = uiState.userName,
                onEditUserName = viewModel::openUserNameDialog,
                onClose = viewModel::closeAbout,
                onActionFailed = viewModel::notifyNoApp
            )
        }

        // Full-Screen In-App Browser Overlay
        AnimatedVisibility(
            visible = uiState.activeBrowserSite != null,
            enter = fadeIn() + slideInVertically { it / 12 },
            exit = fadeOut() + slideOutVertically { it / 12 }
        ) {
            val activeSite = uiState.activeBrowserSite
            if (activeSite != null) {
                InAppBrowserOverlay(
                    site = activeSite,
                    credentialsProvider = viewModel::getCredentialsForBrowser,
                    onClose = viewModel::closeWebsite,
                    onNoBrowser = viewModel::notifyNoBrowser
                )
            }
        }
    }
}

@Composable
private fun PortalHeader(
    userName: String,
    onUserNameClick: () -> Unit,
    onAboutClick: () -> Unit,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // OpenDock 3D Carbon Portal Gate Emblem framed in champagne gold
        Surface(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .clickable(onClick = onAboutClick),
            shape = RoundedCornerShape(13.dp),
            color = Color(0xFF0D1218),
            border = BorderStroke(1.dp, WarmGoldBorder.copy(alpha = 0.72f))
        ) {
            Image(
                painter = painterResource(id = R.drawable.opendock_emblem),
                contentDescription = stringResource(R.string.cd_opendock_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // App Title + subtle "by Qubits" micro-tag
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 23.sp
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.brand_micro_tag),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Warm gold clickable User Name (shown neatly only when compact or available)
        if (userName.isNotBlank()) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(max = 112.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onUserNameClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("user_name_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = WarmGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Sleek About / Info (i) icon button
        IconButton(
            onClick = onAboutClick,
            modifier = Modifier.testTag("header_about_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.action_about),
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        // Glowing Indigo-Ringed Circular "+" Button
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(46.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = IndigoGlowStart.copy(alpha = 0.7f),
                    spotColor = IndigoGlowEnd.copy(alpha = 0.8f)
                )
                .clip(CircleShape)
                .clickable(onClick = onAddClick)
                .testTag("header_add_button"),
            shape = CircleShape,
            color = Color(0xFF1A213B),
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(ElectricIndigo, IndigoGlowEnd)
                )
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_add_site),
                    tint = TextPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun PortalSearchBar(
    query: String,
    totalCount: Int,
    onQueryChange: (String) -> Unit
) {
    val placeholderText = if (totalCount > 0) {
        stringResource(R.string.search_placeholder_count, totalCount)
    } else {
        stringResource(R.string.search_placeholder)
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholderText,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_clear_search),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianInput,
            unfocusedContainerColor = ObsidianInput,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedBorderColor = ElectricIndigo,
            unfocusedBorderColor = SlateBorder,
            cursorColor = CyanAccent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("search_input")
    )
}

@Composable
private fun SectionHeaderRow(
    shownCount: Int,
    totalCount: Int,
    isFiltered: Boolean
) {
    val countLabel = when {
        isFiltered -> stringResource(R.string.section_count_filtered, shownCount, totalCount)
        totalCount == 1 -> stringResource(R.string.section_count_single)
        else -> stringResource(R.string.section_count_plural, totalCount)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.section_saved_portals),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Medium
            ),
            color = TextSecondary
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = TextSecondary
        )
    }
}

@Composable
private fun EditUserNameDialog(
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceElevated,
        title = {
            Text(
                text = stringResource(R.string.user_name_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.user_name_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(stringResource(R.string.user_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianInput,
                        unfocusedContainerColor = ObsidianInput,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = WarmGold,
                        unfocusedBorderColor = SlateBorder,
                        cursorColor = WarmGold
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave(draft) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_name_input")
                )
            }
        },
        confirmButton = {
            GradientPillButton(
                onClick = { onSave(draft) },
                height = 42.dp,
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.testTag("save_user_name_button")
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_user_name_button")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextSecondary
                )
            }
        }
    )
}
