package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.UserLanguageEntity
import com.example.data.model.CefrLevel
import com.example.data.model.RoastIntensity
import com.example.data.model.SupportedLanguages
import com.example.data.model.VoiceInteractionState
import com.example.data.model.VoicePhase
import com.example.ui.components.AiPlaceholderNotice
import com.example.ui.components.ChispaMascotAura
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.RoastPillChip
import com.example.ui.components.TutorStructuredCard
import com.example.ui.theme.ChispaBorder
import com.example.ui.theme.ChispaWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SparkOrange
import com.example.ui.theme.SparkOrangeDark
import com.example.ui.theme.SparkOrangeSoft

@Composable
fun VoiceHomeScreen(
    activeLanguage: UserLanguageEntity?,
    roastIntensity: RoastIntensity,
    voiceState: VoiceInteractionState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSubmitText: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearSituation: () -> Unit,
    onClearError: () -> Unit,
    onCycleRoast: () -> Unit,
    onSwitchLanguage: (String) -> Unit,
    onSavePhrase: (word: String, example: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val langCode = activeLanguage?.code ?: SupportedLanguages.DEFAULT_TARGET_CODE
    val language = SupportedLanguages.byCode(langCode)
    val level = CefrLevel.fromCode(activeLanguage?.cefrLevel ?: "A1")

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var showTypeComposer by rememberSaveable { mutableStateOf(false) }
    var typedInput by rememberSaveable { mutableStateOf("") }
    var isHoldingButton by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            onStartListening()
        }
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (isHoldingButton || voiceState.phase == VoicePhase.LISTENING) 1.07f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "hold_button_scale",
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Ultra-minimal top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_language_switcher"),
                    shape = RoundedCornerShape(50),
                    color = ChispaWhite,
                    border = BorderStroke(1.dp, ChispaBorder),
                    onClick = { showLanguagePicker = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = language.flagEmoji, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = level.code,
                            style = MaterialTheme.typography.labelLarge.copy(color = SparkOrangeDark),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch language",
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RoastPillChip(intensity = roastIntensity, onClick = onCycleRoast)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open settings",
                            tint = InkPrimary,
                        )
                    }
                }
            }

            // Optional active speaking roleplay pill
            AnimatedVisibility(visible = voiceState.activeSituation != null) {
                voiceState.activeSituation?.let { sit ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SparkOrangeSoft,
                        border = BorderStroke(1.dp, SparkOrange.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ROLEPLAY · ${sit.title}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SparkOrangeDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sit.objective,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onClearSituation) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit roleplay",
                                    tint = SparkOrangeDark,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Centered Chispa Mascot with generous breathing room
            ChispaMascotAura(
                phase = voiceState.phase,
                audioLevel = voiceState.audioLevel,
                size = 228.dp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            val statusLabel = when (voiceState.phase) {
                VoicePhase.IDLE -> "Ready when you are."
                VoicePhase.LISTENING -> stringResource(R.string.listening_now)
                VoicePhase.THINKING -> stringResource(R.string.thinking_now)
                VoicePhase.SPEAKING -> stringResource(R.string.speaking_now)
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.headlineMedium.copy(color = InkPrimary),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${language.name} · ${activeLanguage?.xpTotal ?: 0} XP · ${activeLanguage?.streakDays ?: 0}d streak",
                style = MaterialTheme.typography.labelMedium.copy(color = InkMuted),
                textAlign = TextAlign.Center,
            )

            // Live partial transcript or error banner
            AnimatedVisibility(visible = voiceState.partialTranscript.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = ChispaWhite,
                    border = BorderStroke(1.dp, SparkOrange.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "\"${voiceState.partialTranscript}\"",
                        style = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary),
                        modifier = Modifier.padding(14.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            AnimatedVisibility(visible = voiceState.errorMessage != null) {
                voiceState.errorMessage?.let { err ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRedSoft,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium.copy(color = ErrorRed),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onClearError) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss error",
                                    tint = ErrorRed,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary centered Hold to Speak button
            val holdButtonLabel = when (voiceState.phase) {
                VoicePhase.LISTENING -> stringResource(R.string.listening_now)
                VoicePhase.SPEAKING -> stringResource(R.string.tap_to_interrupt)
                VoicePhase.THINKING -> stringResource(R.string.thinking_now)
                VoicePhase.IDLE -> stringResource(R.string.hold_to_speak)
            }
            val buttonBg = when (voiceState.phase) {
                VoicePhase.LISTENING -> SparkOrangeDark
                VoicePhase.SPEAKING -> InkPrimary
                VoicePhase.THINKING -> SparkOrange.copy(alpha = 0.8f)
                VoicePhase.IDLE -> SparkOrange
            }

            Surface(
                modifier = Modifier
                    .scale(buttonScale)
                    .size(width = 236.dp, height = 74.dp)
                    .testTag("hold_to_speak_button")
                    .semantics {
                        role = Role.Button
                        contentDescription = holdButtonLabel
                    }
                    .pointerInput(hasMicPermission, voiceState.phase) {
                        detectTapGestures(
                            onPress = {
                                if (!hasMicPermission) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    return@detectTapGestures
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                isHoldingButton = true
                                onStartListening()
                                tryAwaitRelease()
                                isHoldingButton = false
                                onStopListening()
                            },
                        )
                    },
                shape = CircleShape,
                color = buttonBg,
                shadowElevation = if (voiceState.phase == VoicePhase.LISTENING) 10.dp else 4.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (voiceState.phase == VoicePhase.THINKING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = ChispaWhite,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = if (voiceState.phase == VoicePhase.SPEAKING) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.Mic
                            },
                            contentDescription = null,
                            tint = ChispaWhite,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = holdButtonLabel,
                        style = MaterialTheme.typography.titleMedium.copy(color = ChispaWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Discreet Type fallback button
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { showTypeComposer = !showTypeComposer },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_type_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showTypeComposer) "Hide keyboard" else stringResource(R.string.type_instead),
                        style = MaterialTheme.typography.labelLarge.copy(color = InkSecondary),
                    )
                }

                if (voiceState.phase == VoicePhase.SPEAKING) {
                    TextButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "Mute",
                            style = MaterialTheme.typography.labelLarge.copy(color = SparkOrangeDark),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showTypeComposer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_type_input"),
                        placeholder = { Text("Say something in ${language.name}…") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ChispaWhite,
                            unfocusedContainerColor = ChispaWhite,
                            focusedBorderColor = SparkOrange,
                            unfocusedBorderColor = ChispaBorder,
                        ),
                    )
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("home_type_send"),
                        shape = CircleShape,
                        color = SparkOrange,
                        onClick = {
                            if (typedInput.isNotBlank()) {
                                onSubmitText(typedInput)
                                typedInput = ""
                            }
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send utterance",
                                tint = ChispaWhite,
                            )
                        }
                    }
                }
            }

            // Latest tutor feedback card
            voiceState.lastReply?.let { reply ->
                Spacer(modifier = Modifier.height(18.dp))
                if (voiceState.lastUserUtterance.isNotBlank()) {
                    Text(
                        text = "You: \"${voiceState.lastUserUtterance}\"",
                        style = MaterialTheme.typography.bodyMedium.copy(color = InkMuted),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        textAlign = TextAlign.Start,
                    )
                }
                TutorStructuredCard(
                    correction = reply.correction,
                    roast = reply.roast,
                    nextChallenge = reply.nextChallenge,
                    isPlaceholder = reply.isPlaceholder,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onSpeakText(reply.spokenText) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = SparkOrangeDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Replay",
                            style = MaterialTheme.typography.labelLarge.copy(color = SparkOrangeDark),
                        )
                    }
                    TextButton(
                        onClick = {
                            onSavePhrase(
                                voiceState.lastUserUtterance.ifBlank { "Speaking phrase" },
                                reply.correction,
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save to Cards",
                            style = MaterialTheme.typography.labelLarge.copy(color = InkSecondary),
                        )
                    }
                }
                if (reply.isPlaceholder) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AiPlaceholderNotice()
                }
            }

            if (voiceState.lastReply == null) {
                Spacer(modifier = Modifier.height(24.dp))
                AiPlaceholderNotice()
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            title = "Switch or add language",
            selectedCode = langCode,
            onSelect = { onSwitchLanguage(it.code) },
            onDismiss = { showLanguagePicker = false },
        )
    }
}
