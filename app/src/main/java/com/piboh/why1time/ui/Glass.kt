package com.piboh.why1time

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val DarkGlassColors = darkColorScheme(
    primary = Color(0xFF9CC7FF),
    onPrimary = Color(0xFF0A0A0C),
    background = Color(0xFF0A0A0C),
    surface = Color(0xFF141418),
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun Why1TimeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkGlassColors, content = content)
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun GlassButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) Color(0xFFB3261E) else Color.White.copy(alpha = 0.12f),
            contentColor = Color.White,
            disabledContainerColor = Color.White.copy(alpha = 0.05f),
            disabledContentColor = Color.White.copy(alpha = 0.35f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        text = label,
        color = if (selected) Color.White else Color(0xFFC8C8D0),
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = modifier
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .border(1.dp, Color.White.copy(alpha = if (selected) 0.35f else 0.10f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
fun noticeText(notice: HelperClient.Notice?): String = when (notice) {
    null -> stringResource(R.string.overlay_ready)
    is HelperClient.Notice.ScreenshotSaved ->
        stringResource(R.string.overlay_screenshot_done, notice.bytes)
    is HelperClient.Notice.VideoSaved ->
        stringResource(R.string.overlay_video_done, seconds(notice.durationMs))
    is HelperClient.Notice.AudioSaved ->
        stringResource(R.string.overlay_audio_done, seconds(notice.durationMs))
    is HelperClient.Notice.Error ->
        stringResource(R.string.overlay_error, notice.code)
}

@Composable
fun captureStatusText(state: HelperClient.State): String {
    val notice = state.notice
    return when {
        state.connection != HelperClient.Connection.CONNECTED ->
            stringResource(R.string.overlay_wait_helper)
        notice != null -> noticeText(notice)
        state.capture == HelperClient.CaptureMode.VIDEO ->
            stringResource(R.string.overlay_video_recording)
        state.capture == HelperClient.CaptureMode.AUDIO ->
            stringResource(R.string.overlay_audio_recording)
        state.starting == HelperClient.CaptureMode.VIDEO ->
            stringResource(R.string.overlay_video_starting)
        state.starting == HelperClient.CaptureMode.AUDIO ->
            stringResource(R.string.overlay_audio_starting)
        state.screenshotBusy -> stringResource(R.string.overlay_screenshot_progress)
        else -> stringResource(R.string.overlay_ready)
    }
}

@Composable
fun helperStatusText(state: HelperClient.State): String = when (state.connection) {
    HelperClient.Connection.CONNECTED ->
        stringResource(R.string.status_helper_connected, state.helperVersion ?: "?")
    HelperClient.Connection.MISMATCH ->
        stringResource(
            R.string.status_helper_mismatch,
            state.helperVersion ?: "?",
            state.helperProtocol,
        )
    HelperClient.Connection.CONNECTING ->
        stringResource(R.string.status_helper_connecting)
}

private fun seconds(ms: Long): String =
    String.format(Locale.US, "%.1f", ms / 1000.0)
