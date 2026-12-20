package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AttendanceStatus
import com.example.ui.theme.BrightGreenEnd
import com.example.ui.theme.BrightGreenMid
import com.example.ui.theme.BrightGreenStart
import com.example.ui.theme.InkOnSurface
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SkyCyanAccent
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaFg
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirFg
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinFg
import com.example.ui.theme.StatusPulangBg
import com.example.ui.theme.StatusPulangFg
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitFg
import com.example.ui.theme.StatusTerlambatBg
import com.example.ui.theme.StatusTerlambatFg

@Composable
fun statusColors(status: AttendanceStatus): Pair<Color, Color> = when (status) {
    AttendanceStatus.HADIR -> StatusHadirFg to StatusHadirBg
    AttendanceStatus.TERLAMBAT -> StatusTerlambatFg to StatusTerlambatBg
    AttendanceStatus.IZIN -> StatusIzinFg to StatusIzinBg
    AttendanceStatus.SAKIT -> StatusSakitFg to StatusSakitBg
    AttendanceStatus.ALPA -> StatusAlpaFg to StatusAlpaBg
}

/**
 * Full-screen subtle sky-blue wavy backdrop matching the attached modern attendance mockups.
 */
@Composable
fun WaveAppBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val baseColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft diagonal pale wave at top-right
            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.24f)
                cubicTo(w * 0.72f, h * 0.16f, w * 0.35f, h * 0.28f, 0f, h * 0.19f)
                close()
            }
            drawPath(
                path = topWave,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x3363BFFF), Color(0x0D99D6FF))
                )
            )

            // Flowing side wave mid-page
            val midWave = Path().apply {
                moveTo(0f, h * 0.42f)
                cubicTo(w * 0.32f, h * 0.36f, w * 0.68f, h * 0.56f, w, h * 0.45f)
                lineTo(w, h * 0.76f)
                cubicTo(w * 0.64f, h * 0.84f, w * 0.28f, h * 0.66f, 0f, h * 0.74f)
                close()
            }
            drawPath(
                path = midWave,
                color = Color(0x1855B8FF)
            )

            // Soft bright blue wave at bottom edge
            val botWaveBack = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.32f, h * 0.94f, w * 0.68f, h * 0.77f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = botWaveBack,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x2E38B6FF), Color(0x4D0068E8))
                )
            )

            val botWaveFront = Path().apply {
                moveTo(0f, h * 0.94f)
                cubicTo(w * 0.35f, h * 0.88f, w * 0.66f, h * 0.99f, w, h * 0.90f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = botWaveFront,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x3D1CB2FF), Color(0x660057D8))
                )
            )
        }
        content()
    }
}

/**
 * Glossy curved royal-blue wave header banner for top of every primary screen.
 */
@Composable
fun BlueWaveHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalBlueDeep, RoyalBluePrimary, RoyalBlueBright)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            val accentWave = Path().apply {
                moveTo(w * 0.38f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.85f)
                cubicTo(w * 0.76f, h * 0.55f, w * 0.54f, h * 0.68f, w * 0.38f, 0f)
                close()
            }
            drawPath(
                path = accentWave,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x5534C3FF), Color(0x11FFFFFF))
                )
            )

            val lowerRibbon = Path().apply {
                moveTo(0f, h * 0.82f)
                cubicTo(w * 0.30f, h * 0.98f, w * 0.68f, h * 0.66f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = lowerRibbon,
                color = Color(0x2834C3FF)
            )
        }
        content()
    }
}

@Composable
fun GlossyGreenPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 50.dp
) {
    val gradient = if (enabled) {
        Brush.verticalGradient(colors = listOf(BrightGreenStart, BrightGreenMid, BrightGreenEnd))
    } else {
        Brush.verticalGradient(colors = listOf(Color(0xFFA8C9B1), Color(0xFF8CB397)))
    }
    Box(
        modifier = modifier
            .height(height)
            .shadow(elevation = if (enabled) 6.dp else 0.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(gradient)
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(999.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlossyBluePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp
) {
    val gradient = if (enabled) {
        Brush.verticalGradient(colors = listOf(RoyalBlueBright, RoyalBluePrimary, RoyalBlueDeep))
    } else {
        Brush.verticalGradient(colors = listOf(Color(0xFF9AB4D6), Color(0xFF7D99BE)))
    }
    Box(
        modifier = modifier
            .height(height)
            .shadow(elevation = if (enabled) 5.dp else 0.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(gradient)
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(999.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OutlinedWhitePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    contentColor: Color = RoyalBlueDeep
) {
    Surface(
        modifier = modifier
            .height(height)
            .shadow(elevation = if (enabled) 2.dp else 0.dp, shape = RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = if (enabled) 0.96f else 0.7f),
        border = BorderStroke(1.2.dp, if (enabled) Color(0xFF9AC5F8) else Color(0xFFCDE0F7))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else Color(0xFF8AA3C4),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) contentColor else Color(0xFF8AA3C4),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SoftBlueFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(RoyalBlueBright, RoyalBluePrimary))
                } else {
                    Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F8FF)))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Color(0xFF9CC4F5),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else RoyalBlueDeep,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun AppCreatorFooter(
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.app_creator_credit),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (lightOnDark) Color(0xCCFFFFFF) else Color(0xFF5D789D),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun StatusBadge(
    label: String,
    fgColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun AttendanceStatusPill(status: AttendanceStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = statusColors(status)
    val icon = when (status) {
        AttendanceStatus.HADIR -> Icons.Rounded.CheckCircle
        AttendanceStatus.TERLAMBAT -> Icons.Rounded.Schedule
        AttendanceStatus.ALPA -> Icons.Rounded.ErrorOutline
        else -> null
    }
    StatusBadge(label = status.label, fgColor = fg, bgColor = bg, modifier = modifier, icon = icon)
}

@Composable
fun PulangBadge(modifier: Modifier = Modifier) {
    StatusBadge(
        label = "Pulang",
        fgColor = StatusPulangFg,
        bgColor = StatusPulangBg,
        modifier = modifier,
        icon = Icons.Rounded.Logout
    )
}

@Composable
fun StatTile(
    title: String,
    value: String,
    accentColor: Color,
    bgTint: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(22.dp), ambientColor = Color(0x220057D8), spotColor = Color(0x220057D8))
            .clip(RoundedCornerShape(22.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE0EEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkOnSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                    color = RoyalBlueDeep,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EmptyStateIllustration(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, Color(0xFFDCEBFF)),
            modifier = Modifier.padding(4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_attendance),
                contentDescription = stringResource(R.string.cd_empty_state),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(145.dp)
                    .padding(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = RoyalBlueDeep,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            GlossyGreenPillButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(0.82f)
            )
        }
    }
}

@Composable
fun SchoolLogoCircle(
    customLogoBitmap: ImageBitmap?,
    size: Dp,
    onClick: (() -> Unit)? = null,
    showEditBadge: Boolean = false,
    contentDescription: String = stringResource(R.string.cd_school_logo),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(2.5.dp, Color.White),
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(
                    if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (customLogoBitmap != null) 2.dp else 6.dp)
            ) {
                if (customLogoBitmap != null) {
                    Image(
                        bitmap = customLogoBitmap,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_school_logo_default),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(RoyalBluePrimary)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun SchoolHeroHeaderStrip(
    schoolName: String,
    subtitle: String,
    customLogoBitmap: ImageBitmap? = null,
    onLogoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(26.dp), ambientColor = Color(0x330057D8), spotColor = Color(0x330057D8))
            .clip(RoundedCornerShape(26.dp))
            .border(1.5.dp, Color(0xAAFFFFFF), RoundedCornerShape(26.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_school_hero),
            contentDescription = stringResource(R.string.cd_school_hero),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE6FFFFFF),
                            Color(0xB8E6F3FF),
                            Color(0x110057D8)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SchoolLogoCircle(
                customLogoBitmap = customLogoBitmap,
                size = 70.dp,
                onClick = onLogoClick,
                showEditBadge = onLogoClick != null
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schoolName,
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalBlueDeep,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1D467E),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onLogoClick != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sentuh logo untuk mengganti",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = RoyalBluePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = RoyalBlueDeep) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = RoyalBluePrimary,
                        contentColor = Color.White
                    )
                }
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun BlueAccentBar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(listOf(SkyCyanAccent, RoyalBluePrimary))
            )
    )
}
