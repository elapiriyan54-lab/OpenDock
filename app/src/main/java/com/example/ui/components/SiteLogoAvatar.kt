package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoolPortalBadges
import com.example.ui.theme.GoldPortalBadge
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.util.ImageBase64Util
import kotlin.math.abs

@Composable
fun SiteLogoAvatar(
    siteName: String,
    logoBase64: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    useGoldStyle: Boolean = false,
    preferIcon: Boolean = false,
    fallbackIcon: ImageVector = Icons.Rounded.Language
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bitmap = remember(logoBase64) {
        ImageBase64Util.decodeBase64Bitmap(logoBase64)
    }

    val badgeStyle = remember(siteName, useGoldStyle) {
        if (useGoldStyle) {
            GoldPortalBadge
        } else {
            val idx = abs(siteName.lowercase().hashCode()) % CoolPortalBadges.size
            CoolPortalBadges[idx]
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (bitmap != null) ObsidianSurfaceHigh else badgeStyle.fill)
            .border(
                width = 1.dp,
                color = if (bitmap != null) SlateBorder else badgeStyle.border,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = stringResource(
                    R.string.cd_site_logo,
                    siteName.ifBlank { "Website" }
                ),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (preferIcon || siteName.isBlank()) {
            Icon(
                imageVector = if (useGoldStyle && fallbackIcon == Icons.Rounded.Language) {
                    Icons.Rounded.AutoAwesome
                } else {
                    fallbackIcon
                },
                contentDescription = stringResource(R.string.cd_default_logo),
                tint = badgeStyle.content,
                modifier = Modifier.size(size * 0.46f)
            )
        } else {
            val initial = siteName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            Text(
                text = initial,
                color = badgeStyle.content,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
                maxLines = 1
            )
        }
    }
}
