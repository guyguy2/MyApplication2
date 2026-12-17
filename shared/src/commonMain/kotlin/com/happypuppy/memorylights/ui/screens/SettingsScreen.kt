package com.happypuppy.memorylights.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.happypuppy.memorylights.domain.enums.SoundPack
import com.happypuppy.memorylights.domain.enums.ThemeMode
import com.happypuppy.memorylights.domain.model.Achievement
import com.happypuppy.memorylights.platform.PlatformAppInfo
import com.happypuppy.memorylights.platform.PlatformExternalActions
import com.happypuppy.memorylights.ui.theme.LocalGameAccentColors
import com.happypuppy.memorylights.ui.theme.LocalHapticsEnabled
import com.happypuppy.memorylights.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatformTools
import com.happypuppy.memorylights.resources.Res
import com.happypuppy.memorylights.resources.about_dialog_copyright
import com.happypuppy.memorylights.resources.about_dialog_description
import com.happypuppy.memorylights.resources.about_dialog_privacy_policy
import com.happypuppy.memorylights.resources.about_dialog_rights
import com.happypuppy.memorylights.resources.about_dialog_title
import com.happypuppy.memorylights.resources.about_dialog_version
import com.happypuppy.memorylights.resources.action_back
import com.happypuppy.memorylights.resources.action_cancel
import com.happypuppy.memorylights.resources.action_ok
import com.happypuppy.memorylights.resources.action_reset
import com.happypuppy.memorylights.resources.counter_0_24px
import com.happypuppy.memorylights.resources.custom_sounds_edit
import com.happypuppy.memorylights.resources.happy_puppy_logo_badge
import com.happypuppy.memorylights.resources.happy_puppy_logo_mark
import com.happypuppy.memorylights.resources.music_note_24px
import com.happypuppy.memorylights.resources.privacy_policy_unavailable
import com.happypuppy.memorylights.resources.reset_high_score_body
import com.happypuppy.memorylights.resources.reset_high_score_title
import com.happypuppy.memorylights.resources.schedule_24px
import com.happypuppy.memorylights.resources.settings_about_summary
import com.happypuppy.memorylights.resources.settings_about_title
import com.happypuppy.memorylights.resources.settings_achievements_summary
import com.happypuppy.memorylights.resources.settings_achievements_title
import com.happypuppy.memorylights.resources.settings_game_modes_summary
import com.happypuppy.memorylights.resources.settings_game_modes_title
import com.happypuppy.memorylights.resources.settings_gameplay_summary
import com.happypuppy.memorylights.resources.settings_gameplay_title
import com.happypuppy.memorylights.resources.settings_rate_summary
import com.happypuppy.memorylights.resources.settings_rate_title
import com.happypuppy.memorylights.resources.settings_rate_unavailable
import com.happypuppy.memorylights.resources.settings_reset_summary
import com.happypuppy.memorylights.resources.settings_reset_title
import com.happypuppy.memorylights.resources.settings_sound_summary
import com.happypuppy.memorylights.resources.settings_sound_title
import com.happypuppy.memorylights.resources.settings_statistics_summary
import com.happypuppy.memorylights.resources.settings_statistics_title
import com.happypuppy.memorylights.resources.settings_studio_brand
import com.happypuppy.memorylights.resources.settings_theme_summary
import com.happypuppy.memorylights.resources.settings_theme_title
import com.happypuppy.memorylights.resources.settings_title
import com.happypuppy.memorylights.resources.snack_theme
import com.happypuppy.memorylights.resources.sound_pack_coming_soon
import com.happypuppy.memorylights.resources.speed_24px
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview

const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/MemoryLights/privacy.html"

/**
 * Top-level Settings screen — a navigation hub since F18. Three chevron
 * rows lead to focused sub-screens (Game Modes / Gameplay / Sound &
 * Haptics); the global utilities (Statistics, Reset, Rate, About) live
 * directly here so they remain one tap away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentSoundPack: SoundPack,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onGameModesClick: () -> Unit,
    onGameplayClick: () -> Unit,
    onSoundAndHapticsClick: () -> Unit,
    onStatisticsClicked: () -> Unit,
    onResetHighScore: () -> Unit,
    onBackPressed: () -> Unit,
    unlockedAchievements: Set<String> = emptySet(),
    onPrivacyPolicyClick: (() -> Unit)? = null
) {
    val accents = LocalGameAccentColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val appInfo = remember {
        KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<PlatformAppInfo>()
    }
    val externalActions = remember {
        KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<PlatformExternalActions>()
    }
    fun toast(resolveMessage: suspend () -> String) {
        coroutineScope.launch {
            val message = resolveMessage()
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showResetHighScoreDialog by rememberSaveable { mutableStateOf(false) }
    val versionInfo = appInfo?.fullVersionInfo ?: "1.0.0"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                NavCard(
                    title = stringResource(Res.string.settings_game_modes_title),
                    summary = stringResource(Res.string.settings_game_modes_summary),
                    iconPainterResId = Res.drawable.speed_24px,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onGameModesClick
                )

                NavCard(
                    title = stringResource(Res.string.settings_gameplay_title),
                    summary = stringResource(Res.string.settings_gameplay_summary),
                    iconPainterResId = Res.drawable.schedule_24px,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onGameplayClick
                )

                NavCard(
                    title = stringResource(Res.string.settings_sound_title),
                    summary = stringResource(
                        Res.string.settings_sound_summary,
                        stringResource(currentSoundPack.displayNameRes)
                    ),
                    iconPainterResId = Res.drawable.music_note_24px,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onSoundAndHapticsClick
                )

                ThemeCard(
                    themeMode = themeMode,
                    onThemeModeChange = { newMode ->
                        if (newMode != themeMode) {
                            onThemeModeChange(newMode)
                            toast { getString(Res.string.snack_theme, getString(newMode.displayNameRes)) }
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                )

                // F8 polish: surface unlocked-badge count without requiring a
                // Statistics-screen visit. Tapping leads to the same Statistics
                // route where the full Achievements list lives, so this is a
                // shortcut, not a duplicated surface.
                val totalAchievements = Achievement.entries.size
                val unlockedCount = Achievement.entries.count { it.name in unlockedAchievements }
                NavCard(
                    title = stringResource(Res.string.settings_achievements_title),
                    summary = stringResource(
                        Res.string.settings_achievements_summary,
                        unlockedCount,
                        totalAchievements
                    ),
                    iconImageVector = Icons.Default.Star,
                    iconTint = accents.highScore,
                    onClick = onStatisticsClicked
                )

                NavCard(
                    title = stringResource(Res.string.settings_statistics_title),
                    summary = stringResource(Res.string.settings_statistics_summary),
                    iconImageVector = Icons.Default.DateRange,
                    iconTint = accents.averageScore,
                    onClick = onStatisticsClicked
                )

                // Reset Score & Statistics card. Only the inner Reset button triggers
                // the destructive dialog so users can scroll/scan the card without
                // accidentally firing it.
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.counter_0_24px),
                            contentDescription = null,
                            tint = accents.resetWarning,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_reset_title),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Text(
                                text = stringResource(Res.string.settings_reset_summary),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        TextButton(
                            onClick = { showResetHighScoreDialog = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(stringResource(Res.string.action_reset))
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                )

                SettingsCard(
                    onClick = {
                        val opened = externalActions?.openStoreReview() ?: false
                        if (!opened) {
                            toast { getString(Res.string.settings_rate_unavailable) }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = accents.highScore,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_rate_title),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Text(
                                text = stringResource(Res.string.settings_rate_summary),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                SettingsCard(onClick = { showAboutDialog = true }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.settings_about_title),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge
                            )

                            Text(
                                text = stringResource(Res.string.settings_about_summary, versionInfo),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(Res.drawable.happy_puppy_logo_badge),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(68.dp)
                    )
                    Text(
                        text = stringResource(Res.string.settings_studio_brand),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(
            versionInfo = versionInfo,
            onDismiss = { showAboutDialog = false },
            onPrivacyPolicyClick = {
                if (onPrivacyPolicyClick != null) {
                    onPrivacyPolicyClick()
                } else {
                    val opened = externalActions?.openUrl(PRIVACY_POLICY_URL) ?: false
                    if (!opened) {
                        showAboutDialog = false
                        toast { getString(Res.string.privacy_policy_unavailable) }
                    }
                }
            }
        )
    }

    if (showResetHighScoreDialog) {
        AlertDialog(
            onDismissRequest = { showResetHighScoreDialog = false },
            title = {
                Text(
                    text = stringResource(Res.string.reset_high_score_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.reset_high_score_body),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetHighScore()
                        showResetHighScoreDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(Res.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetHighScoreDialog = false },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun AboutDialog(
    versionInfo: String,
    onDismiss: () -> Unit,
    onPrivacyPolicyClick: () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Image(
                painter = painterResource(Res.drawable.happy_puppy_logo_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(40.dp)
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.about_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.about_dialog_description),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row {
                    Text(
                        text = stringResource(Res.string.about_dialog_version),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = versionInfo,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.about_dialog_copyright),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(Res.string.about_dialog_rights),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.Button,
                            onClick = onPrivacyPolicyClick
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(Res.string.about_dialog_privacy_policy),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.Underline
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.action_ok),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface
    )
}

/**
 * A row that navigates to a sub-screen. Either an `ImageVector` or a
 * drawable resource id is required for the leading icon — exactly one
 * should be non-null.
 */
@Composable
private fun NavCard(
    title: String,
    summary: String,
    iconTint: Color,
    onClick: () -> Unit,
    iconImageVector: ImageVector? = null,
    iconPainterResId: DrawableResource? = null
) {
    SettingsCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                iconImageVector != null -> Icon(
                    imageVector = iconImageVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                iconPainterResId != null -> Icon(
                    painter = painterResource(iconPainterResId),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp)
    val cardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    val cardShape = MaterialTheme.shapes.medium

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = cardModifier,
            colors = cardColors,
            shape = cardShape
        ) {
            content()
        }
    } else {
        Card(
            modifier = cardModifier,
            colors = cardColors,
            shape = cardShape
        ) {
            content()
        }
    }
}

@Composable
fun SoundPackOption(
    soundPack: SoundPack,
    isSelected: Boolean,
    onSelect: () -> Unit,
    isAvailable: Boolean = soundPack.isAvailable,
    onEditClick: (() -> Unit)? = null
) {
    val backgroundColor = if (isSelected && isAvailable) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        Color.Transparent
    }
    val contentAlpha = if (isAvailable) 1f else 0.45f
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .then(
                if (onEditClick == null) {
                    Modifier.clickable(enabled = isAvailable) { onSelect() }
                } else {
                    Modifier
                }
            )
            .padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onEditClick != null) {
                        Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(enabled = isAvailable) { onSelect() }
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // onClick = null so the RadioButton itself doesn't ripple — the Row
            // clickable handles selection (and ripples once over the full row),
            // avoiding the previous double-ripple on every pack-row tap (#59).
            RadioButton(
                selected = isSelected && isAvailable,
                onClick = null,
                enabled = isAvailable,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = onSurfaceVariant,
                    disabledSelectedColor = onSurfaceVariant.copy(alpha = 0.45f),
                    disabledUnselectedColor = onSurfaceVariant.copy(alpha = 0.45f)
                )
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(soundPack.displayNameRes),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = stringResource(soundPack.descriptionRes),
                    color = onSurfaceVariant.copy(alpha = contentAlpha),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (onEditClick != null && isAvailable) {
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(text = stringResource(Res.string.custom_sounds_edit))
            }
        }

        if (!isAvailable) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = stringResource(Res.string.sound_pack_coming_soon),
                    color = onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Theme picker card (F12). FilterChips for System Default / AMOLED Black / Dark /
 * Light in a responsive [FlowRow] so chips stay single-line on compact phones and
 * wrap cleanly at `2.0x` font scale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeCard(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_theme_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(Res.string.settings_theme_summary),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == themeMode,
                        onClick = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onThemeModeChange(mode)
                        },
                        label = { Text(stringResource(mode.displayNameRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    MyApplicationTheme(themeMode = ThemeMode.SYSTEM) {
        SettingsScreen(
            currentSoundPack = SoundPack.RETRO,
            themeMode = ThemeMode.SYSTEM,
            onThemeModeChange = {},
            onGameModesClick = {},
            onGameplayClick = {},
            onSoundAndHapticsClick = {},
            onStatisticsClicked = {},
            onResetHighScore = {},
            onBackPressed = {},
            unlockedAchievements = setOf(Achievement.FirstWin.name, Achievement.Level10.name)
        )
    }
}

@Preview
@Composable
private fun SettingsScreenAmoledPreview() {
    MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
        SettingsScreen(
            currentSoundPack = SoundPack.STANDARD,
            themeMode = ThemeMode.AMOLED,
            onThemeModeChange = {},
            onGameModesClick = {},
            onGameplayClick = {},
            onSoundAndHapticsClick = {},
            onStatisticsClicked = {},
            onResetHighScore = {},
            onBackPressed = {}
        )
    }
}

@Preview
@Composable
private fun AboutDialogPreview() {
    MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
        AboutDialog(
            versionInfo = "1.0.3 (4)",
            onDismiss = {}
        )
    }
}
