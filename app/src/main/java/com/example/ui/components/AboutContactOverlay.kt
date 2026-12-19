package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderSubtle
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldBorder
import com.example.ui.theme.WarmGoldSurface

@Composable
fun AboutContactOverlay(
    userName: String,
    onEditUserName: () -> Unit,
    onClose: () -> Unit,
    onActionFailed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    BackHandler(enabled = true, onBack = onClose)

    val websiteUrl = stringResource(R.string.about_website_url)
    val phoneNumber = stringResource(R.string.about_phone_value)
    val emailAddress = stringResource(R.string.about_email_value)

    val launchIntent: (Intent) -> Unit = { intent ->
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            onActionFailed()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricIndigo.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.12f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.22f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            WarmGold.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.85f, size.height * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanAccent.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.92f),
                        radius = size.width * 0.80f
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.50f, size.height * 0.92f)
                )
            }
            .testTag("about_contact_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(top = 6.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Glassmorphic Brand Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = ObsidianSurface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                WarmGoldBorder.copy(alpha = 0.65f),
                                SlateBorder,
                                ElectricIndigo.copy(alpha = 0.45f)
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(152.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = Color(0xFF0D1218),
                            border = BorderStroke(
                                width = 1.dp,
                                color = WarmGoldBorder.copy(alpha = 0.55f)
                            )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.opendock_logo),
                                contentDescription = stringResource(R.string.cd_opendock_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(28.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            letterSpacing = (-0.5).sp,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.about_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WarmGoldSurface,
                            border = BorderStroke(1.dp, WarmGoldBorder.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = stringResource(R.string.about_version_badge),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                color = WarmGold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        HorizontalDivider(
                            color = SlateBorderSubtle,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.about_developer_credit),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = TextPrimary.copy(alpha = 0.92f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Leadership & Founder Section
                SectionLabel(text = stringResource(R.string.about_section_founder))
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoActionCard(
                        icon = Icons.Rounded.Person,
                        iconTint = WarmGold,
                        iconBg = WarmGoldSurface,
                        iconBorder = WarmGoldBorder.copy(alpha = 0.7f),
                        label = stringResource(R.string.about_founder_label),
                        value = stringResource(R.string.about_founder_name),
                        borderColor = WarmGoldBorder.copy(alpha = 0.55f),
                        trailingIcon = null,
                        onClick = null,
                        testTag = "about_founder_card"
                    )

                    InfoActionCard(
                        icon = Icons.Rounded.Business,
                        iconTint = Color(0xFF9EB0FF),
                        iconBg = IndigoContainer,
                        iconBorder = ElectricIndigo.copy(alpha = 0.35f),
                        label = stringResource(R.string.about_company_label),
                        value = stringResource(R.string.about_company_value),
                        trailingIcon = null,
                        onClick = null,
                        testTag = "about_company_card"
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Official Contact & Links Section
                SectionLabel(text = stringResource(R.string.about_section_contact))
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoActionCard(
                        icon = Icons.Rounded.Language,
                        iconTint = CyanAccent,
                        iconBg = CyanSurface,
                        iconBorder = CyanAccent.copy(alpha = 0.28f),
                        label = stringResource(R.string.about_website_label),
                        value = stringResource(R.string.about_website_display),
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = {
                            launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(websiteUrl)))
                        },
                        testTag = "about_contact_website"
                    )

                    InfoActionCard(
                        icon = Icons.Rounded.Call,
                        iconTint = WarmGold,
                        iconBg = WarmGoldSurface,
                        iconBorder = WarmGoldBorder.copy(alpha = 0.55f),
                        label = stringResource(R.string.about_phone_label),
                        value = phoneNumber,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = {
                            launchIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")))
                        },
                        testTag = "about_contact_phone"
                    )

                    InfoActionCard(
                        icon = Icons.Rounded.Email,
                        iconTint = Color(0xFF9EB0FF),
                        iconBg = IndigoContainer,
                        iconBorder = ElectricIndigo.copy(alpha = 0.35f),
                        label = stringResource(R.string.about_email_label),
                        value = emailAddress,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = {
                            launchIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$emailAddress")))
                        },
                        testTag = "about_contact_email"
                    )

                    InfoActionCard(
                        icon = Icons.Rounded.LocationOn,
                        iconTint = TextSecondary,
                        iconBg = ObsidianSurfaceElevated,
                        iconBorder = SlateBorder,
                        label = stringResource(R.string.about_location_label),
                        value = stringResource(R.string.about_location_value),
                        trailingIcon = null,
                        onClick = null,
                        testTag = "about_contact_location"
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Personalization Row (set/edit header display name without cluttering the launcher)
                SectionLabel(text = stringResource(R.string.about_section_personalize))
                Spacer(modifier = Modifier.height(10.dp))

                InfoActionCard(
                    icon = Icons.Outlined.Edit,
                    iconTint = WarmGold,
                    iconBg = WarmGoldSurface,
                    iconBorder = WarmGoldBorder.copy(alpha = 0.45f),
                    label = stringResource(R.string.about_display_name_label),
                    value = userName.ifBlank { stringResource(R.string.about_display_name_unset) },
                    trailingIcon = Icons.Outlined.Edit,
                    onClick = onEditUserName,
                    testTag = "about_edit_display_name"
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = stringResource(R.string.about_copyright),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Medium
        ),
        color = TextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun InfoActionCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    iconBorder: Color,
    label: String,
    value: String,
    trailingIcon: ImageVector?,
    onClick: (() -> Unit)?,
    testTag: String,
    borderColor: Color = SlateBorder
) {
    val clickableMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(clickableMod)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(13.dp),
                color = iconBg,
                border = BorderStroke(1.dp, iconBorder)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, SlateBorderSubtle)
                ) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}
