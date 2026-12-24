package com.happypuppy.memorylights.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.happypuppy.memorylights.domain.enums.ThemeMode
import com.happypuppy.memorylights.platform.PlatformAppInfo
import com.happypuppy.memorylights.platform.PlatformExternalActions
import com.happypuppy.memorylights.platform.PlatformStore
import com.happypuppy.memorylights.platform.currentPlatformStore
import com.happypuppy.memorylights.resources.Res
import com.happypuppy.memorylights.resources.about_copyright
import com.happypuppy.memorylights.resources.about_license_dialog_body
import com.happypuppy.memorylights.resources.about_license_dialog_title
import com.happypuppy.memorylights.resources.about_licenses
import com.happypuppy.memorylights.resources.about_privacy_policy
import com.happypuppy.memorylights.resources.about_publisher
import com.happypuppy.memorylights.resources.about_rate_app_store
import com.happypuppy.memorylights.resources.about_rate_google_play
import com.happypuppy.memorylights.resources.about_tagline
import com.happypuppy.memorylights.resources.about_title
import com.happypuppy.memorylights.resources.about_trust_badge
import com.happypuppy.memorylights.resources.about_version_pill
import com.happypuppy.memorylights.resources.action_back
import com.happypuppy.memorylights.resources.action_close
import com.happypuppy.memorylights.resources.app_name
import com.happypuppy.memorylights.resources.happy_puppy_logo_badge
import com.happypuppy.memorylights.resources.memory_lights_emblem
import com.happypuppy.memorylights.resources.privacy_policy_unavailable
import com.happypuppy.memorylights.resources.settings_rate_unavailable
import com.happypuppy.memorylights.ui.theme.LocalIsDarkTheme
import com.happypuppy.memorylights.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatformTools

const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/MemoryLights/privacy.html"

/**
 * Dedicated Option A About screen for Memory Lights across Android and iOS.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    versionInfo: String? = null,
    onOpenPrivacyPolicy: (() -> Boolean)? = null,
    onRateApp: (() -> Boolean)? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val appInfo = remember {
        KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<PlatformAppInfo>()
    }
    val externalActions = remember {
        KoinPlatformTools.defaultContext().getOrNull()?.getOrNull<PlatformExternalActions>()
    }
    val resolvedVersion = versionInfo ?: appInfo?.fullVersionInfo ?: "1.0.0 (1)"
    val rateTitleRes = when (currentPlatformStore()) {
        PlatformStore.GOOGLE_PLAY -> Res.string.about_rate_google_play
        PlatformStore.APP_STORE -> Res.string.about_rate_app_store
    }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    fun showErrorSnackbar(resolveMessage: suspend () -> String) {
        coroutineScope.launch {
            val message = resolveMessage()
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Image(
                    painter = painterResource(Res.drawable.memory_lights_emblem),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = stringResource(Res.string.about_version_pill, resolvedVersion),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(Res.string.about_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.about_trust_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = if (LocalIsDarkTheme.current) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    } else {
                        null
                    },
                ) {
                    AboutActionRow(
                        title = stringResource(Res.string.about_privacy_policy),
                        icon = Icons.Outlined.Policy,
                        isExternalLink = true,
                        onClick = {
                            val opened = onOpenPrivacyPolicy?.invoke()
                                ?: (externalActions?.openUrl(PRIVACY_POLICY_URL) ?: false)
                            if (!opened) {
                                showErrorSnackbar { getString(Res.string.privacy_policy_unavailable) }
                            }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    AboutActionRow(
                        title = stringResource(rateTitleRes),
                        icon = Icons.Outlined.StarOutline,
                        onClick = {
                            val opened = onRateApp?.invoke()
                                ?: (externalActions?.openStoreReview() ?: false)
                            if (!opened) {
                                showErrorSnackbar { getString(Res.string.settings_rate_unavailable) }
                            }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    AboutActionRow(
                        title = stringResource(Res.string.about_licenses),
                        icon = Icons.Outlined.Code,
                        onClick = { showLicensesDialog = true },
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Image(
                    painter = painterResource(Res.drawable.happy_puppy_logo_badge),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(72.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.about_publisher),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.about_copyright),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(Res.string.about_license_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.about_license_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(text = stringResource(Res.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isExternalLink: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (isExternalLink) {
                Icons.AutoMirrored.Filled.OpenInNew
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Preview
@Composable
private fun AboutScreenAmoledPreview() {
    MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
        AboutScreen(
            onNavigateBack = {},
            versionInfo = "1.1.0 (13)",
        )
    }
}

@Preview
@Composable
private fun AboutScreenLightPreview() {
    MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
        AboutScreen(
            onNavigateBack = {},
            versionInfo = "1.1.0 (13)",
        )
    }
}
