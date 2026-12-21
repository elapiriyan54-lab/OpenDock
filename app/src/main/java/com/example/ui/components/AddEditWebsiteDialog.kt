package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AddEditModalState
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.DashedBorderColor
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldBorder
import com.example.ui.theme.WarmGoldSurface
import com.example.util.ImageBase64Util
import com.example.util.UrlValidator
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditWebsiteBottomSheet(
    state: AddEditModalState,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onAutoFillToggle: (Boolean) -> Unit,
    onAutoFillAutoSubmitToggle: (Boolean) -> Unit,
    onAutoFillUsernameChange: (String) -> Unit,
    onAutoFillPasswordChange: (String) -> Unit,
    onImageProcessingStarted: () -> Unit,
    onImageEncoded: (Result<String>) -> Unit,
    onRemoveLogo: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var passwordVisible by remember(state.editingSite?.id) { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageProcessingStarted()
            scope.launch {
                val encodedResult = ImageBase64Util.uriToBase64(context, uri)
                onImageEncoded(encodedResult)
            }
        }
    }

    val isEditing = state.editingSite != null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ObsidianInput,
        unfocusedContainerColor = ObsidianInput,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedBorderColor = ElectricIndigo,
        unfocusedBorderColor = SlateBorder,
        cursorColor = CyanAccent,
        errorBorderColor = MaterialTheme.colorScheme.error,
        errorContainerColor = ObsidianInput
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurfaceElevated,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3A4256))
            )
        },
        modifier = Modifier.testTag("add_edit_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 6.dp, bottom = 22.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.modal_title_edit else R.string.modal_title_add
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.modal_subtitle_edit else R.string.modal_subtitle_add
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("modal_close_button")
                ) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_modal),
                            tint = TextSecondary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Name Field
            Text(
                text = stringResource(R.string.label_name),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.placeholder_name),
                        color = TextMuted
                    )
                },
                singleLine = true,
                isError = state.nameError,
                supportingText = if (state.nameError) {
                    { Text(stringResource(R.string.error_name_required)) }
                } else null,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("website_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Dashed Logo Upload Dropzone
            Text(
                text = stringResource(R.string.label_logo_upload),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val launchPicker = {
                if (!state.isProcessingImage) {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianInput.copy(alpha = 0.65f))
                    .drawBehind {
                        val stroke = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(12f, 10f),
                                0f
                            )
                        )
                        drawRoundRect(
                            color = DashedBorderColor,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = stroke
                        )
                    }
                    .clickable(onClick = launchPicker)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isProcessingImage) {
                        Surface(
                            modifier = Modifier.size(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurfaceHigh
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = CyanAccent,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        SiteLogoAvatar(
                            siteName = state.name,
                            logoBase64 = state.logoBase64,
                            size = 54.dp,
                            cornerRadius = 14.dp,
                            useGoldStyle = true,
                            preferIcon = state.logoBase64 == null,
                            fallbackIcon = Icons.Rounded.AutoAwesome
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.logo_upload_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        if (state.imageError) {
                            Text(
                                text = stringResource(R.string.error_logo_failed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (state.logoBase64 != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.logo_upload_saved),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldAccent
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.logo_upload_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    if (state.logoBase64 != null) {
                        IconButton(
                            onClick = onRemoveLogo,
                            modifier = Modifier.testTag("remove_logo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_remove_logo),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CyanSurface,
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !state.isProcessingImage, onClick = launchPicker)
                            .testTag("upload_logo_button")
                    ) {
                        Text(
                            text = stringResource(
                                if (state.logoBase64 != null) R.string.action_change else R.string.action_browse
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Website URL Field
            Text(
                text = stringResource(R.string.label_url),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val urlErrorText = when (state.urlError) {
                UrlValidator.UrlError.EMPTY -> stringResource(R.string.error_url_required)
                UrlValidator.UrlError.DANGEROUS_SCHEME -> stringResource(R.string.error_url_dangerous)
                UrlValidator.UrlError.MISSING_PROTOCOL -> stringResource(R.string.error_url_protocol)
                UrlValidator.UrlError.INVALID -> stringResource(R.string.error_url_invalid)
                null -> null
            }

            OutlinedTextField(
                value = state.url,
                onValueChange = onUrlChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.placeholder_url),
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = CyanAccent
                    )
                },
                singleLine = true,
                isError = urlErrorText != null,
                supportingText = urlErrorText?.let { msg -> { Text(msg) } },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = if (state.autoFillEnabled) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (!state.autoFillEnabled) onSave() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("website_url_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Optional Per-Website Auto-Fill Credentials (Encrypted via Android Keystore)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.autoFillEnabled) {
                        WarmGoldBorder.copy(alpha = 0.65f)
                    } else {
                        SlateBorder
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = RoundedCornerShape(11.dp),
                            color = if (state.autoFillEnabled) WarmGoldSurface else ObsidianSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (state.autoFillEnabled) WarmGoldBorder.copy(alpha = 0.6f) else SlateBorder
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (state.autoFillEnabled) WarmGold else TextSecondary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.autofill_toggle_label),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.autofill_toggle_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Switch(
                            checked = state.autoFillEnabled,
                            onCheckedChange = onAutoFillToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricIndigo,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianSurfaceHigh,
                                uncheckedBorderColor = SlateBorder
                            ),
                            modifier = Modifier.testTag("autofill_enable_switch")
                        )
                    }

                    AnimatedVisibility(visible = state.autoFillEnabled) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))

                            // Security warning card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = WarmGoldSurface.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, WarmGoldBorder.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = WarmGold,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.autofill_warning_text),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = WarmGold.copy(alpha = 0.92f)
                                    )
                                }
                            }

                            if (state.hasExistingCredentials) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.autofill_saved_badge),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldAccent
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Username / Email
                            Text(
                                text = stringResource(R.string.autofill_username_label),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = state.autoFillUsername,
                                onValueChange = onAutoFillUsernameChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.autofill_username_placeholder),
                                        color = TextMuted
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("autofill_username_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Password
                            Text(
                                text = stringResource(R.string.autofill_password_label),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = state.autoFillPassword,
                                onValueChange = onAutoFillPasswordChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            if (state.hasExistingCredentials) {
                                                R.string.autofill_password_keep_hint
                                            } else {
                                                R.string.autofill_password_placeholder
                                            }
                                        ),
                                        color = TextMuted
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.testTag("autofill_password_visibility_button")
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Outlined.Visibility
                                            },
                                            contentDescription = stringResource(
                                                if (passwordVisible) {
                                                    R.string.autofill_hide_password
                                                } else {
                                                    R.string.autofill_show_password
                                                }
                                            ),
                                            tint = TextSecondary
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { onSave() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("autofill_password_input")
                            )

                            HorizontalDivider(
                                color = SlateBorderSubtle,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            // Optional Auto-Submit toggle (off by default, skipped when CAPTCHA/OTP present)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.autofill_auto_submit_label),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        ),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.autofill_auto_submit_subtitle),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = state.autoFillAutoSubmit,
                                    onCheckedChange = onAutoFillAutoSubmitToggle,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = ElectricIndigo,
                                        uncheckedThumbColor = TextSecondary,
                                        uncheckedTrackColor = ObsidianSurfaceHigh,
                                        uncheckedBorderColor = SlateBorder
                                    ),
                                    modifier = Modifier.testTag("autofill_autosubmit_switch")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("modal_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                GradientPillButton(
                    onClick = onSave,
                    enabled = !state.isProcessingImage && !state.isSaving,
                    height = 46.dp,
                    contentPadding = PaddingValues(horizontal = 26.dp),
                    modifier = Modifier.testTag("modal_save_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_save_ok),
                        fontSize = 14.5.sp
                    )
                }
            }
        }
    }
}
