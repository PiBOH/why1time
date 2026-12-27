package com.piboh.why1time

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        HelperClient.init(applicationContext)
        HelperClient.start()
        setContent { Why1TimeTheme { HomeScreen() } }
    }
}

@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val state by HelperClient.state.collectAsStateWithLifecycle()
    var accessibilityOn by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    var recents by remember { mutableStateOf<List<CaptureStore.Recent>>(emptyList()) }
    var audioSource by remember { mutableStateOf(prefs.audioSource) }
    var videoScale by remember { mutableStateOf(prefs.videoScale) }
    var bubbleEnabled by remember { mutableStateOf(prefs.bubbleEnabled) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = isAccessibilityEnabled(context)
                recents = CaptureStore.recent(context)
                audioSource = prefs.audioSource
                videoScale = prefs.videoScale
                bubbleEnabled = prefs.bubbleEnabled
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.notice) {
        if (state.notice != null) recents = CaptureStore.recent(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0B0D), Color(0xFF16161C), Color(0xFF08080A))
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header()

            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.connection == HelperClient.Connection.CONNECTED) {
                                    Color(0xFF30D158)
                                } else {
                                    Color(0xFFFF9F0A)
                                }
                            )
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = helperStatusText(state),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = stringResource(
                        if (accessibilityOn) R.string.status_accessibility_on
                        else R.string.status_accessibility_off
                    ),
                    color = if (accessibilityOn) Color(0xFFB8E6C2) else Color(0xFFFFC88A),
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = stringResource(R.string.action_accessibility_settings),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                    )
                    GlassButton(
                        text = stringResource(R.string.action_show_overlay),
                        modifier = Modifier.weight(1f),
                        enabled = accessibilityOn,
                        onClick = {
                            if (!OverlayService.requestShow()) {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                    )
                }
            }

            GlassCard {
                SectionTitle(stringResource(R.string.section_capture))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = stringResource(R.string.action_screenshot),
                        modifier = Modifier.weight(1f),
                        enabled = state.connection == HelperClient.Connection.CONNECTED &&
                            state.capture != HelperClient.CaptureMode.VIDEO &&
                            !state.screenshotBusy,
                        onClick = { HelperClient.requestScreenshot() },
                    )
                    GlassButton(
                        text = stringResource(
                            if (state.capture == HelperClient.CaptureMode.VIDEO) R.string.action_stop
                            else R.string.action_video
                        ),
                        modifier = Modifier.weight(1f),
                        enabled = state.connection == HelperClient.Connection.CONNECTED && (
                            state.capture == HelperClient.CaptureMode.VIDEO ||
                                (state.capture == HelperClient.CaptureMode.NONE &&
                                    state.starting == HelperClient.CaptureMode.NONE)
                            ),
                        active = state.capture == HelperClient.CaptureMode.VIDEO,
                        onClick = {
                            if (state.capture == HelperClient.CaptureMode.VIDEO) {
                                HelperClient.stopVideo()
                            } else {
                                HelperClient.startVideo(audioSource, videoScale)
                            }
                        },
                    )
                    GlassButton(
                        text = stringResource(
                            if (state.capture == HelperClient.CaptureMode.AUDIO) R.string.action_stop
                            else R.string.action_audio
                        ),
                        modifier = Modifier.weight(1f),
                        enabled = state.connection == HelperClient.Connection.CONNECTED && (
                            state.capture == HelperClient.CaptureMode.AUDIO ||
                                (state.capture == HelperClient.CaptureMode.NONE &&
                                    state.starting == HelperClient.CaptureMode.NONE)
                            ),
                        active = state.capture == HelperClient.CaptureMode.AUDIO,
                        onClick = {
                            if (state.capture == HelperClient.CaptureMode.AUDIO) {
                                HelperClient.stopAudio()
                            } else {
                                HelperClient.startAudio(audioSource)
                            }
                        },
                    )
                }
                state.notice?.let {
                    Text(
                        text = noticeText(it),
                        color = Color(0xFFB8B8C0),
                        fontSize = 12.sp,
                    )
                }
            }

            GlassCard {
                SectionTitle(stringResource(R.string.section_settings))

                Text(
                    text = stringResource(R.string.setting_audio_source),
                    color = Color(0xFFB8B8C0),
                    fontSize = 12.sp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceOption(
                        label = stringResource(R.string.source_auto),
                        selected = audioSource == Protocol.AudioSource.AUTO,
                    ) {
                        audioSource = Protocol.AudioSource.AUTO
                        prefs.audioSource = audioSource
                    }
                    SourceOption(
                        label = stringResource(R.string.source_system),
                        selected = audioSource == Protocol.AudioSource.SYSTEM,
                    ) {
                        audioSource = Protocol.AudioSource.SYSTEM
                        prefs.audioSource = audioSource
                    }
                    SourceOption(
                        label = stringResource(R.string.source_call),
                        selected = audioSource == Protocol.AudioSource.CALL,
                    ) {
                        audioSource = Protocol.AudioSource.CALL
                        prefs.audioSource = audioSource
                    }
                    SourceOption(
                        label = stringResource(R.string.source_mic),
                        selected = audioSource == Protocol.AudioSource.MIC,
                    ) {
                        audioSource = Protocol.AudioSource.MIC
                        prefs.audioSource = audioSource
                    }
                }

                Text(
                    text = stringResource(R.string.setting_video_quality),
                    color = Color(0xFFB8B8C0),
                    fontSize = 12.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityOption(
                        label = stringResource(R.string.quality_native),
                        selected = videoScale == 1f,
                        modifier = Modifier.weight(1f),
                    ) {
                        videoScale = 1f
                        prefs.videoScale = videoScale
                    }
                    QualityOption(
                        label = stringResource(R.string.quality_75),
                        selected = videoScale == 0.75f,
                        modifier = Modifier.weight(1f),
                    ) {
                        videoScale = 0.75f
                        prefs.videoScale = videoScale
                    }
                    QualityOption(
                        label = stringResource(R.string.quality_50),
                        selected = videoScale == 0.5f,
                        modifier = Modifier.weight(1f),
                    ) {
                        videoScale = 0.5f
                        prefs.videoScale = videoScale
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.setting_bubble),
                            color = Color.White,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = stringResource(R.string.setting_bubble_desc),
                            color = Color(0xFF9A9AA4),
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = bubbleEnabled,
                        onCheckedChange = {
                            bubbleEnabled = it
                            prefs.bubbleEnabled = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF30D158),
                            uncheckedThumbColor = Color(0xFFB8B8C0),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.15f),
                            uncheckedBorderColor = Color.White.copy(alpha = 0.25f),
                        ),
                    )
                }
            }

            GlassCard {
                SectionTitle(stringResource(R.string.section_recent))
                if (recents.isEmpty()) {
                    Text(
                        text = stringResource(R.string.recent_empty),
                        color = Color(0xFF9A9AA4),
                        fontSize = 13.sp,
                    )
                } else {
                    for (item in recents) {
                        RecentRow(item)
                    }
                }
            }

            GlassCard {
                SectionTitle(stringResource(R.string.section_info))
                Text(
                    text = stringResource(R.string.info_version, BuildConfig.VERSION_NAME),
                    color = Color.White,
                    fontSize = 13.sp,
                )
                Text(
                    text = stringResource(
                        R.string.info_helper,
                        state.helperVersion ?: stringResource(R.string.helper_none)
                    ),
                    color = Color(0xFFB8B8C0),
                    fontSize = 12.sp,
                )
                Text(
                    text = stringResource(R.string.info_license),
                    color = Color(0xFF9A9AA4),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = stringResource(R.string.app_name),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
            Text(
                text = stringResource(R.string.tagline),
                color = Color(0xFFB8B8C0),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Color(0xFF9CC7FF),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
    )
}

@Composable
private fun SourceOption(label: String, selected: Boolean, onClick: () -> Unit) {
    ChoiceRow(
        label = label,
        selected = selected,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    )
}

@Composable
private fun QualityOption(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    ChoiceRow(
        label = label,
        selected = selected,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
private fun RecentRow(item: CaptureStore.Recent) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(
                when (item.kind) {
                    CaptureStore.Kind.IMAGE -> R.string.recent_kind_image
                    CaptureStore.Kind.VIDEO -> R.string.recent_kind_video
                    CaptureStore.Kind.AUDIO -> R.string.recent_kind_audio
                }
            ),
            color = Color(0xFF9CC7FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(46.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = Color.White,
                fontSize = 13.sp,
                maxLines = 1,
            )
            Text(
                text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(item.timeMs)),
                color = Color(0xFF9A9AA4),
                fontSize = 11.sp,
            )
        }
    }
}

private fun isAccessibilityEnabled(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabled)
    while (splitter.hasNext()) {
        val item = splitter.next()
        val component = ComponentName.unflattenFromString(item) ?: continue
        if (component.packageName == context.packageName &&
            (component.className == OverlayService::class.java.name ||
                component.className == ".OverlayService")
        ) {
            return true
        }
    }
    return false
}
