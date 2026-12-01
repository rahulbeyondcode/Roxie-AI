package dev.roxie.chat

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class VoiceStage {
    Idle, Tap, Hold, Processing, Discarding;

    val recording: Boolean get() = this == Tap || this == Hold
    val finishing: Boolean get() = this == Processing || this == Discarding
}

private const val IDLE_ORB_SCALE = 0.76f
private const val SEND_LAUNCH_END = 0.62f
private const val DISCARD_DROP_END = 0.66f
private const val CONTOUR_POINTS = 96
private const val FULL_TURN = 6.2831855f
private const val WAVEFORM_SETTLE_NANOS = 20_000_000
// Place consecutive audio slices at non-adjacent positions so syllables do not sweep across the icon.
private val WAVEFORM_BAR_ORDER = listOf(8, 2, 11, 4, 0, 9, 6, 12, 3, 10, 1, 7, 5)

private data class MicrophoneFrame(val levels: List<Float>, val recordedAt: Long = System.nanoTime())

private data class OrbFrame(val bars: List<Float> = MicrophoneWaveform.silence, val phase: Float = 0f)

private val VoiceTurnStep.status: String
    get() = when (this) {
        VoiceTurnStep.Transcribing -> "Transcribing…"
        VoiceTurnStep.GettingReply -> "Getting a reply…"
        VoiceTurnStep.Synthesizing -> "Preparing voice…"
        VoiceTurnStep.Playing -> "Playing reply…"
    }

private val VoiceTurnStep.errorNotice: String
    get() = when (this) {
        VoiceTurnStep.Transcribing -> "Couldn’t transcribe the recording. Try again."
        VoiceTurnStep.GettingReply -> "Couldn’t get a reply. Try again."
        VoiceTurnStep.Synthesizing -> "Couldn’t prepare the spoken reply."
        VoiceTurnStep.Playing -> "Couldn’t play the spoken reply."
    }

@Composable
internal fun VoiceScreen(services: VoiceTurnServices, onOpenTextChat: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val audio = remember(context) { VoiceAudio(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(VoiceStage.Idle) }
    var pressed by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var swipeProgress by remember { mutableFloatStateOf(0f) }
    var swipeArmed by remember { mutableStateOf(false) }
    var foreground by remember { mutableStateOf(false) }
    var permissionMode by remember { mutableStateOf<VoiceStage?>(null) }
    var startAfterPermission by remember { mutableStateOf(false) }
    var finishRequest by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    var voiceJob by remember { mutableStateOf<Job?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<VoiceTurnProgress?>(null) }
    var recordingWaveform by remember { mutableStateOf(MutableStateFlow(MicrophoneFrame(MicrophoneWaveform.silence))) }
    val completion = remember(stage) { Animatable(0f) }

    val microphonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val mode = permissionMode
        permissionMode = null
        when {
            !granted -> notice = "Allow microphone access in Android settings to use voice mode."
            mode == VoiceStage.Tap -> startAfterPermission = true
            mode == VoiceStage.Hold -> notice = "Hold again to talk."
        }
    }
    fun startVoice(mode: VoiceStage) {
        if (!foreground || permissionMode != null) return
        if (stage == VoiceStage.Tap && mode == VoiceStage.Hold) {
            stage = VoiceStage.Hold
            return
        }
        if (stage != VoiceStage.Idle) return
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionMode = mode
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        val request = CompletableDeferred<Unit>()
        val waveform = MutableStateFlow(MicrophoneFrame(MicrophoneWaveform.silence))
        recordingWaveform = waveform
        finishRequest = request
        notice = null
        progress = null
        swipeProgress = 0f
        swipeArmed = false
        stage = mode
        voiceJob = scope.launch {
            try {
                val samples = audio.record(finishRequested = { request.isCompleted }) { levels ->
                    if (waveform.value.levels != levels) waveform.value = MicrophoneFrame(levels)
                }
                if (samples.isEmpty()) {
                    notice = "No audio captured. Try recording for a little longer."
                } else {
                    val recording = audio.encodeRecording(samples)
                    services.run(recording, play = audio::play) { progress = it }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: VoiceRecordingLimit) {
                notice = "Recording limit reached. Try a shorter turn."
            } catch (_: NoVoiceTranscript) {
                notice = "No speech recognised. Try another recording."
            } catch (error: Exception) {
                val failureNotice = progress?.step?.errorNotice
                    ?: "Couldn’t record audio. Check the microphone and try again."
                Log.w("RoxieVoice", failureNotice, error)
                notice = failureNotice
            } finally {
                waveform.value = MicrophoneFrame(MicrophoneWaveform.silence)
                if (finishRequest === request) {
                    finishRequest = null
                    if (stage.recording) {
                        swipeProgress = 0f
                        swipeArmed = false
                        stage = VoiceStage.Idle
                    }
                }
            }
        }
    }

    fun finishVoice() {
        stage = VoiceStage.Processing
        finishRequest?.complete(Unit)
    }

    fun discardVoice() {
        stage = VoiceStage.Discarding
        voiceJob?.cancel()
    }

    val tapOrb = {
        when (stage) {
            VoiceStage.Idle -> startVoice(VoiceStage.Tap)
            VoiceStage.Tap -> finishVoice()
            else -> Unit
        }
    }
    val onTap by rememberUpdatedState(tapOrb)
    val onHold by rememberUpdatedState { startVoice(VoiceStage.Hold) }
    LifecycleResumeEffect(Unit) {
        foreground = true
        onPauseOrDispose {
            foreground = false
            voiceJob?.cancel()
            finishRequest = null
            pressed = false
            swipeProgress = 0f
            swipeArmed = false
            stage = VoiceStage.Idle
        }
    }
    LaunchedEffect(foreground, startAfterPermission) {
        if (foreground && startAfterPermission) {
            startAfterPermission = false
            startVoice(VoiceStage.Tap)
        }
    }
    BackHandler(enabled = stage != VoiceStage.Idle) {
        if (stage.recording) discardVoice() else voiceJob?.cancel()
    }
    LaunchedEffect(stage) {
        if (stage.finishing) {
            completion.animateTo(
                1f,
                tween(durationMillis = if (stage == VoiceStage.Processing) 760 else 820, easing = LinearEasing),
            )
            voiceJob?.join()
            swipeProgress = 0f
            swipeArmed = false
            stage = VoiceStage.Idle
        }
    }
    val scale = animateFloatAsState(
        targetValue = if (stage == VoiceStage.Idle) IDLE_ORB_SCALE else 1f,
        animationSpec = tween(durationMillis = 400),
        label = "Voice orb size",
    )
    val pressScale = animateFloatAsState(
        targetValue = if (pressed && !stage.recording) 0.965f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "Voice orb press",
    )
    val idle = stage == VoiceStage.Idle
    val idleAlpha = animateFloatAsState(
        targetValue = if (idle) 1f else 0f,
        animationSpec = if (idle) tween(durationMillis = 160, delayMillis = 230) else tween(durationMillis = 0),
        label = "Voice home labels",
    )

    BoxWithConstraints(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
        val orbSize = minOf(320.dp, maxWidth * 0.9f, maxHeight * 0.56f)
        val idleLift = maxHeight * 0.14f
        val screenCenterY = maxHeight / 2
        val lift = animateDpAsState(
            targetValue = if (stage == VoiceStage.Idle) -idleLift else 0.dp,
            animationSpec = tween(durationMillis = 400),
            label = "Voice orb position",
        )
        val sendRise = minOf(172.dp, screenCenterY * 0.65f)
        var orbCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var screenOrigin by remember { mutableStateOf(Offset.Zero) }
        var trashBounds by remember { mutableStateOf(Rect.Zero) }
        val deleteActive = swipeArmed || stage == VoiceStage.Discarding
        val dropped by remember(completion) { derivedStateOf { completion.value >= DISCARD_DROP_END } }

        Box(
            Modifier.fillMaxSize()
                .onGloballyPositioned { screenOrigin = it.positionInRoot() },
        ) {
            VoiceOrb(
                waveform = recordingWaveform.takeIf { stage.recording },
                deleting = deleteActive,
                diameter = orbSize,
                modifier = Modifier.align(Alignment.Center).offset { IntOffset(0, lift.value.roundToPx()) }
                    .size(orbSize)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Roxie voice control"
                        stateDescription = when {
                            stage.recording -> "Voice turn active"
                            stage == VoiceStage.Processing -> (progress?.step ?: VoiceTurnStep.Transcribing).status
                            stage == VoiceStage.Discarding -> "Discarding"
                            else -> "Ready"
                        }
                        if (stage == VoiceStage.Idle || stage == VoiceStage.Tap) {
                            onClick(label = if (stage == VoiceStage.Idle) "Start voice turn" else "Finish voice turn") {
                                tapOrb()
                                true
                            }
                        }
                    }
                    .onFocusChanged { focused = it.isFocused }
                    .onKeyEvent { event ->
                        if (event.key == Key.Enter || event.key == Key.Spacebar) {
                            if (event.type == KeyEventType.KeyUp) tapOrb()
                            true
                        } else {
                            false
                        }
                    }
                    .focusable()
                    .onPlaced { orbCoordinates = it }
                    .pointerInput(Unit) {
                        // Compare finger and bin in root coordinates while the orb moves.
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val coordinates = orbCoordinates?.takeIf { it.isAttached } ?: return@awaitEachGesture
                            val startY = coordinates.localToRoot(down.position).y
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val visibleRadius = size.width * scale.value / 2f
                            if (stage.finishing || (down.position - center).getDistance() > visibleRadius) {
                                return@awaitEachGesture
                            }

                            down.consume()
                            pressed = true
                            try {
                                val quickTap = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    val up = waitForUpOrCancellation()
                                    up?.consume()
                                    up != null && (up.position - center).getDistance() <= visibleRadius
                                }
                                when (quickTap) {
                                    true -> onTap()
                                    false -> Unit
                                    null -> if (!stage.finishing) {
                                        onHold()
                                        if (stage != VoiceStage.Hold) return@awaitEachGesture
                                        val discard = trackHoldSwipe(down) { position ->
                                            if (stage == VoiceStage.Hold) {
                                                val touch = coordinates.localToRoot(position)
                                                val distance = (trashBounds.top - startY).coerceAtLeast(1f)
                                                swipeProgress = ((touch.y - startY) / distance).coerceIn(0f, 1f)
                                                swipeArmed = touch in trashBounds
                                            }
                                            swipeArmed
                                        }
                                        if (stage == VoiceStage.Hold) {
                                            if (discard == false) finishVoice() else discardVoice()
                                        }
                                    }
                                }
                            } finally {
                                pressed = false
                                if (stage == VoiceStage.Hold) discardVoice()
                            }
                        }
                    }
                    .graphicsLayer {
                        val drag = swipeProgress * 0.28f
                        val trashDistance = (trashBounds.center.y - screenOrigin.y - screenCenterY.toPx())
                            .coerceAtLeast(0f)
                        val dragOffset = trashDistance * drag
                        val dragScale = 1f - swipeProgress * 0.13f
                        val baseScale = scale.value * pressScale.value
                        var orbScale = baseScale * dragScale
                        when (stage) {
                            VoiceStage.Processing -> {
                                val time = (completion.value / SEND_LAUNCH_END).coerceIn(0f, 1f)
                                val rise = FastOutSlowInEasing.transform(time)
                                translationY = dragOffset * (1f - rise) - sendRise.toPx() * rise
                                orbScale = baseScale * (dragScale + 0.10f * sin(PI * time).toFloat())
                                alpha = 1f - ((time - 0.45f) / 0.55f).coerceIn(0f, 1f)
                            }
                            VoiceStage.Discarding -> {
                                val time = (completion.value / DISCARD_DROP_END).coerceIn(0f, 1f)
                                val fall = time * time
                                translationY = dragOffset + (trashDistance - dragOffset) * fall
                                orbScale *= 1f - 0.85f * time
                                rotationZ = -16f * fall
                                alpha = 1f - ((fall - 0.72f) / 0.28f).coerceIn(0f, 1f)
                            }
                            else -> translationY = dragOffset
                        }
                        scaleX = orbScale
                        scaleY = orbScale
                    }
                    .border(1.dp, if (focused) colors.primary else Color.Transparent, CircleShape),
            )

            val homeFade = Modifier.graphicsLayer { alpha = idleAlpha.value }
            val transcript = progress?.transcript
            val reply = progress?.reply
            if (idle || (stage == VoiceStage.Processing && transcript != null)) {
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .then(if (idle) homeFade else Modifier)
                        .padding(top = screenCenterY - idleLift + orbSize * IDLE_ORB_SCALE / 2 + 16.dp, bottom = 76.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (services.preview) "VOICE API PREVIEW" else "VOICE MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondary,
                    )
                    if (transcript == null) {
                        Text("Ready when you are", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    } else {
                        VoiceTurnText(if (services.preview) "Sample transcript" else "You said", transcript)
                    }
                    if (reply != null) {
                        VoiceTurnText(if (services.preview) "Sample reply" else "Roxie", reply)
                    }
                    if (notice != null || (idle && transcript == null)) {
                        Text(
                            notice ?: "Tap to start · Hold to talk",
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            val footer = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 18.dp)
            when (stage) {
                VoiceStage.Idle -> VoiceAction("Text chat", RoxieIcons.Keyboard, onOpenTextChat, footer.then(homeFade))
                VoiceStage.Tap, VoiceStage.Hold, VoiceStage.Discarding -> Box(
                    footer.widthIn(max = 360.dp).fillMaxWidth(),
                ) {
                    TrashTarget(
                        label = when {
                            stage == VoiceStage.Discarding -> if (dropped) "Discarded" else "Discarding…"
                            stage == VoiceStage.Tap -> "Cancel"
                            swipeArmed -> "Release to delete"
                            else -> "Swipe to the bin to delete"
                        },
                        active = deleteActive,
                        onClick = if (stage == VoiceStage.Tap) ({ discardVoice() }) else null,
                        modifier = Modifier.onGloballyPositioned { trashBounds = it.boundsInRoot() },
                        iconModifier = Modifier.graphicsLayer {
                            val impact = if (stage == VoiceStage.Discarding) {
                                val bounce = ((completion.value - DISCARD_DROP_END) / (1f - DISCARD_DROP_END))
                                    .coerceIn(0f, 1f)
                                sin(PI * bounce).toFloat()
                            } else {
                                0f
                            }
                            scaleX = 1f + impact * 0.24f
                            scaleY = scaleX
                            rotationZ = -10f * swipeProgress - 12f * impact
                        },
                    )
                }
                VoiceStage.Processing -> {
                    PlaybackPulse(
                        progress = completion.asState(),
                        modifier = Modifier.align(Alignment.Center).offset(y = -sendRise)
                            .size(minOf(orbSize, 152.dp)),
                    )
                    Text(
                        (progress?.step ?: VoiceTurnStep.Transcribing).status,
                        modifier = footer.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceTurnText(label: String, text: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

private suspend fun AwaitPointerEventScope.trackHoldSwipe(
    down: PointerInputChange,
    onMove: (Offset) -> Boolean,
): Boolean? {
    var armed = false
    while (true) {
        val change = awaitPointerEvent().changes.find { it.id == down.id } ?: return null
        if (change.isConsumed) return null
        change.consume()
        // Commit the target shown during the drag, even if pointer-up reports a different position.
        if (!change.pressed) return armed
        armed = onMove(change.position)
    }
}

@Composable
private fun VoiceAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surfaceContainer,
            contentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.size(8.dp))
        Text(label)
    }
}

@Composable
private fun PlaybackPulse(progress: State<Float>, modifier: Modifier) {
    val cyan = MaterialTheme.colorScheme.primary
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            repeat(2) { ring ->
                val spread = ((progress.value - 0.35f - ring * 0.12f) / 0.52f).coerceIn(0f, 1f)
                if (spread > 0f) {
                    drawCircle(
                        color = cyan.copy(alpha = 0.75f * (1f - spread)),
                        radius = size.minDimension * (0.13f + spread * 0.35f),
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
        }
        Icon(
            RoxieIcons.Play,
            contentDescription = null,
            tint = cyan,
            modifier = Modifier.size(42.dp).graphicsLayer {
                val pulse = ((progress.value - 0.40f) / 0.60f).coerceIn(0f, 1f)
                alpha = sin(PI * pulse).toFloat()
                translationY = -16.dp.toPx() * pulse
            },
        )
    }
}

@Composable
private fun TrashTarget(
    label: String,
    active: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    iconModifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (active) Color(0xFFC51A33) else colors.surfaceContainerHigh,
        contentColor = if (active) Color.White else colors.onSurface,
        border = BorderStroke(2.dp, if (active) Color(0xFFFFA0A7) else colors.outline),
    ) {
        val click = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
        Row(
            modifier = click.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(RoxieIcons.Delete, contentDescription = null, modifier = Modifier.size(28.dp).then(iconModifier))
            Text(
                label,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VoiceOrb(waveform: StateFlow<MicrophoneFrame>?, deleting: Boolean, diameter: Dp, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val accent = if (deleting) RoxieDeleteRed else colors.primary
    val secondaryAccent = if (deleting) colors.error else colors.secondary
    val frame = remember(waveform, deleting) { mutableStateOf(OrbFrame()) }
    LaunchedEffect(waveform, deleting) {
        if (waveform == null || deleting) return@LaunchedEffect
        var audibleBars = MicrophoneWaveform.silence
        var rhythm = 0f
        var fading = false
        var lastFrame = withFrameNanos { it }
        while (true) {
            // A settled orb does not need frame updates until the microphone picks up sound again.
            if (audibleBars == MicrophoneWaveform.silence) waveform.first { it.levels != MicrophoneWaveform.silence }
            withFrameNanos { now ->
                val seconds = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
                lastFrame = now
                val input = waveform.value
                val bars = if (input.levels == MicrophoneWaveform.silence) {
                    // Use the capture timestamp so a delayed UI frame does not restart the fade.
                    val elapsed = (now - input.recordedAt).toFloat() / WAVEFORM_SETTLE_NANOS
                    // Show one intermediate frame even if a slow display missed the fade window.
                    val minimum = if (fading) 0f else 0.25f
                    val remaining = (1f - elapsed).coerceIn(minimum, 0.75f)
                    fading = true
                    if (remaining == 0f) audibleBars = MicrophoneWaveform.silence
                    if (audibleBars == MicrophoneWaveform.silence) audibleBars else audibleBars.map { it * remaining }
                } else {
                    fading = false
                    val blend = (seconds / 0.032f).coerceAtMost(1f)
                    audibleBars = WAVEFORM_BAR_ORDER.mapIndexed { bar, sample ->
                        val previous = audibleBars[bar]
                        previous + (input.levels[sample] - previous) * blend
                    }
                    audibleBars
                }
                val activity = bars.max()
                if (activity > 0f) {
                    // Keep bending even when the level caps at 1, and move faster for louder input.
                    val turnsPerSecond = 0.35f + 2.55f * activity * activity
                    rhythm = (rhythm + FULL_TURN * turnsPerSecond * seconds) % FULL_TURN
                }
                frame.value = OrbFrame(bars, rhythm)
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), secondaryAccent.copy(alpha = 0.17f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
            drawCircle(secondaryAccent.copy(alpha = 0.25f), radius * 0.91f, style = Stroke(1.dp.toPx()))
        }
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            val orbit = radius * 0.81f
            if (waveform != null && !deleting) {
                val (levels, phase) = frame.value
                val activity = levels.max()
                if (activity > 0f) {
                    drawVoiceContour(levels, radius, activity, phase, 0, accent.copy(alpha = activity * 0.90f))
                    drawVoiceContour(levels, radius, activity, phase, 1, secondaryAccent.copy(alpha = activity * 0.80f))
                }
            }
            drawArc(
                color = accent,
                startAngle = -115f,
                sweepAngle = 35f,
                useCenter = false,
                topLeft = center - Offset(orbit, orbit),
                size = Size(orbit * 2, orbit * 2),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        val portraitSize = diameter * 0.5f
        Box(Modifier.size(portraitSize), contentAlignment = Alignment.Center) {
            RoxieAvatar(portraitSize, deleting = deleting)
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).size(diameter * 0.13f).clip(CircleShape)
                    .background(if (deleting) colors.errorContainer else colors.secondaryContainer)
                    .border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(RoxieIcons.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(diameter * 0.072f))
            }
        }
        if (waveform != null) {
            VoiceWaveform(
                frame,
                accent,
                secondaryAccent,
                Modifier.align(Alignment.Center).offset(y = diameter * 0.33f)
                    .size(width = diameter * 0.45f, height = diameter * 0.105f),
            )
        }
    }
}

private fun DrawScope.drawVoiceContour(
    levels: List<Float>,
    radius: Float,
    activity: Float,
    phase: Float,
    band: Int,
    color: Color,
) {
    val outline = Path()
    val baseRadius = 0.68f + band * 0.17f
    val direction = if (band == 0) 1 else -1
    // Each band reads a different part of the recent audio at a given angle.
    for (point in 0 until CONTOUR_POINTS) {
        val rotation = point.toFloat() / CONTOUR_POINTS
        val position = rotation * levels.size + band * 3
        val sample = position.toInt()
        val fraction = position - sample
        val blend = fraction * fraction * (3f - 2f * fraction)
        val before = levels[sample % levels.size]
        val after = levels[(sample + 1) % levels.size]
        val level = before + (after - before) * blend
        val angle = rotation * FULL_TURN
        val bend = 0.084f * sin(angle * (4 + band) + phase * direction) +
            0.053f * sin(angle * (7 - band) - phase * direction * 2 + band) +
            0.027f * cos(angle * 3 + phase * 3)
        val strength = 0.45f * activity + 0.55f * level
        val distance = radius * (baseRadius + strength * strength * bend).coerceIn(0.51f, 0.99f)
        val x = center.x + cos(angle) * distance
        val y = center.y + sin(angle) * distance
        if (point == 0) outline.moveTo(x, y) else outline.lineTo(x, y)
    }
    outline.close()
    drawPath(outline, color, style = Stroke(if (band == 0) 2.dp.toPx() else 1.5.dp.toPx()))
}

@Composable
private fun VoiceWaveform(
    frame: State<OrbFrame>,
    accent: Color,
    secondaryAccent: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val (bars, phase) = frame.value
        val spacing = size.width / bars.size
        for ((bar, level) in bars.withIndex()) {
            val variation = 0.80f + 0.12f * sin(phase * (1 + bar % 3) + bar * 2.4f) +
                0.08f * cos(phase * 2 - bar * 1.7f)
            val halfHeight = size.height * (0.035f + level * variation * 0.44f)
            val x = (bar + 0.5f) * spacing
            drawLine(
                color = if (bar % 2 == 0) accent else secondaryAccent,
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
