package com.wizlabs.dnschanger.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.R
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource

val CardShape = RoundedCornerShape(20.dp)

@Composable
fun WizCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: Color? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPal.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, spring(stiffness = 900f), label = "press")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (!p.dark) Modifier.shadow(2.dp, CardShape, ambientColor = Color(0x0F0B1220), spotColor = Color(0x0F0B1220)) else Modifier)
            .clip(CardShape)
            .background(p.card)
            .then(if (border != null) Modifier.border(BorderStroke(1.dp, border), CardShape) else Modifier.border(BorderStroke(1.dp, p.line), CardShape))
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall, color = LocalPal.current.muted,
        modifier = modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1,
        modifier = modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = 900f), label = "btn")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.45f }
            .clip(RoundedCornerShape(14.dp))
            .background(p.accent)
            .clickable(enabled = enabled, interactionSource = source, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = p.onAccent) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, color: Color = LocalPal.current.text, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.cardHi)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1) }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onAccent, checkedTrackColor = p.accent,
                uncheckedThumbColor = p.muted, uncheckedTrackColor = p.cardHi, uncheckedBorderColor = p.line,
            ),
        )
    }
}

@Composable
fun NavRow(title: String, subtitle: String? = null, value: String? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = p.accentText, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = p.text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.muted)
        }
        if (value != null) Text(value, style = MaterialTheme.typography.bodyMedium, color = p.muted, maxLines = 1)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.muted)
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(LocalPal.current.line))
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = LocalPal.current.text, rolling: Boolean = false) {
    val p = LocalPal.current
    val c by animateColorAsState(valueColor, tween(300), label = "stat")
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(p.card).border(1.dp, p.line, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 12.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        if (rolling) RollingNumber(value, c) else Text(value, style = NumberStyle, color = c, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SubPageHeader(title: String, onBack: () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = p.text)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = p.text)
    }
}

@Composable
fun PageTitle(title: String, subtitle: String? = null) {
    val p = LocalPal.current
    Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = p.text)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = p.muted)
    }
}

/** Logo-free monogram tile: the first letter in mono on a 14% tint. No third-party logos are used. */
@Composable
fun ProviderBadge(name: String, selected: Boolean, size: Dp = 36.dp) {
    val p = LocalPal.current
    val tint = if (selected) p.accent else p.muted
    val bg by animateColorAsState(tint.copy(alpha = 0.14f), tween(250), label = "badge")
    val fg by animateColorAsState(if (selected) p.accentText else p.text, tween(250), label = "badgefg")
    Box(Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) {
        Text(name.first().uppercase(), color = fg, style = com.wizlabs.dnschanger.ui.theme.DnsMono.stat.copy(fontSize = 17.sp))
    }
}

/** Speed gauge glyph for the nav bar (core icons have none). */
@Composable
fun GaugeGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val s = size.minDimension
        val stroke = s * 0.1f
        drawArc(color, 150f, 240f, false, topLeft = Offset(stroke, stroke), size = androidx.compose.ui.geometry.Size(s - 2 * stroke, s - 2 * stroke), style = Stroke(stroke, cap = StrokeCap.Round))
        val c = Offset(s / 2, s / 2)
        drawLine(color, c, Offset(s * 0.74f, s * 0.32f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(color, stroke * 0.9f, c)
    }
}

/** Shield-with-nodes glyph (the app mark) drawn in code. */
@Composable
fun ShieldGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.5f, h * 0.06f); lineTo(w * 0.14f, h * 0.2f); lineTo(w * 0.14f, h * 0.46f)
            cubicTo(w * 0.14f, h * 0.7f, w * 0.3f, h * 0.88f, w * 0.5f, h * 0.95f)
            cubicTo(w * 0.7f, h * 0.88f, w * 0.86f, h * 0.7f, w * 0.86f, h * 0.46f)
            lineTo(w * 0.86f, h * 0.2f); close()
        }
        drawPath(path, color, style = Stroke(w * 0.09f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        val r = w * 0.07f
        drawCircle(color, r, Offset(w * 0.5f, h * 0.36f))
        drawCircle(color, r, Offset(w * 0.36f, h * 0.62f))
        drawCircle(color, r, Offset(w * 0.64f, h * 0.62f))
    }
}

/** Plain-language error text with a suggested action. Never a stack trace. */
@StringRes fun errorTitle(e: DnsError?): Int = when (e) {
    DnsError.PERMISSION_DENIED -> R.string.err_permission
    DnsError.PROVIDER_UNAVAILABLE -> R.string.err_unavailable
    DnsError.TLS_FAILED -> R.string.err_tls
    DnsError.TIMEOUT -> R.string.err_timeout
    DnsError.NO_INTERNET -> R.string.err_no_internet
    DnsError.INVALID_RESPONSE -> R.string.err_invalid
    DnsError.INTERRUPTED -> R.string.err_interrupted
    DnsError.REVOKED -> R.string.err_revoked
    DnsError.UNSUPPORTED -> R.string.err_unsupported
    null -> R.string.err_generic
}

@StringRes fun errorHint(e: DnsError?): Int = when (e) {
    DnsError.PERMISSION_DENIED -> R.string.hint_permission
    DnsError.PROVIDER_UNAVAILABLE -> R.string.hint_unavailable
    DnsError.TLS_FAILED -> R.string.hint_tls
    DnsError.TIMEOUT -> R.string.hint_timeout
    DnsError.NO_INTERNET -> R.string.hint_no_internet
    DnsError.INVALID_RESPONSE -> R.string.hint_invalid
    DnsError.INTERRUPTED -> R.string.hint_interrupted
    DnsError.REVOKED -> R.string.hint_revoked
    DnsError.UNSUPPORTED -> R.string.hint_unsupported
    null -> R.string.hint_generic
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun RowScope.Fill() = Spacer(Modifier.weight(1f))

val Spaced12 = Arrangement.spacedBy(12.dp)
