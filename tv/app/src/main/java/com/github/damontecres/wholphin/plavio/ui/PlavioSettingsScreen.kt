package com.github.damontecres.wholphin.plavio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.luminance
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.plavio.AppStats
import com.github.damontecres.wholphin.plavio.CrashReports
import com.github.damontecres.wholphin.ui.components.LicenseInfo
import kotlinx.coroutines.launch

/**
 * Plavio TV settings (v0.3.21 redesign, the owner's approved sample):
 * the landing is six full-width rows — the ROW is the click target,
 * no "Open" words anywhere; a row that carries a page shows "»" at
 * its right end, an action row carries no mark. Appearance /
 * Playback / Streams / About open panels holding every control the
 * old sectioned page had (nothing dropped); Addons and Account rows
 * leave for their own screens. Panels keep the focus discipline:
 * opening moves focus to the panel's first control, Back returns
 * focus to the row that opened it.
 *
 * v0.3.34 (owner's account reorganization, approved sample): the
 * landing's separate Profiles row is GONE — profile management
 * lives inside the Account screen now (the capsule's profile
 * button and this landing's Account row are the doors), and the
 * Account row's subtitle names the active profile alongside the
 * sign-in / sync state.
 *
 * Subtitle settings are NOT here — they live in the video player's
 * Subtitles panel (owner's order).
 */
@Composable
fun PlavioSettingsScreen(
    onOpenAddons: () -> Unit,
    onOpenAccount: () -> Unit,
    startPage: String = "main",
    modifier: Modifier = Modifier,
    /** Opens the What's New sheet (the root owns it; About's row asks). */
    onShowWhatsNew: () -> Unit = {},
    viewModel: PlavioSettingsViewModel = hiltViewModel(),
    accountsViewModel: PlavioAccountsViewModel = hiltViewModel(),
    profilesViewModel: PlavioProfilesViewModel = hiltViewModel(),
) {
    var page by remember { mutableStateOf(startPage) }
    LaunchedEffect(startPage) {
        if (startPage != "main") page = startPage
    }
    // Page graph: quality/badges/homeCatalogs live under the
    // Streams panel; licenses under About; the rest under the
    // landing. (Integrations left Settings in v0.3.27: every login
    // lives under Account now — the Connected services page inside
    // PlavioAccountScreen.)
    fun backTarget(current: String): String =
        when (current) {
            "quality", "badges", "homeCatalogs" -> "streams"
            "licenses" -> "about"
            else -> "main"
        }
    BackHandler(enabled = page != "main") { page = backTarget(page) }

    val context = LocalContext.current
    val accent by viewModel.accent.collectAsState()
    val lookMode by viewModel.lookMode.collectAsState()
    val textSize by viewModel.textSize.collectAsState()
    val idleScreenMinutes by viewModel.idleScreenMinutes.collectAsState()
    val addons by viewModel.addons.collectAsState()
    val accountState by accountsViewModel.state.collectAsState()

    val autoplayBest by viewModel.autoplayBestStream.collectAsState()
    val autoplayNext by viewModel.autoPlayNextEpisode.collectAsState()
    val showSkipIntro by viewModel.showSkipIntro.collectAsState()
    val blurUnwatched by viewModel.blurUnwatchedEpisodes.collectAsState()
    val prePlay by viewModel.prePlayEnabled.collectAsState()
    val autoFrameRate by viewModel.autoFrameRate.collectAsState()
    val audioPassthrough by viewModel.audioPassthrough.collectAsState()
    val autoUpdate by viewModel.autoUpdateCheck.collectAsState()
    val qualityOrder by viewModel.qualityOrder.collectAsState()
    val streamAutoplay by viewModel.streamAutoplay.collectAsState()
    val autoplayQuality by viewModel.autoplayQuality.collectAsState()
    val badgeStyle by viewModel.badgeStyle.collectAsState()
    val badgeGroupResolution by viewModel.badgeGroupResolution.collectAsState()
    val badgeGroupHdr by viewModel.badgeGroupHdr.collectAsState()
    val badgeGroupAudio by viewModel.badgeGroupAudio.collectAsState()
    val badgeGroupLanguages by viewModel.badgeGroupLanguages.collectAsState()
    val badgeGroupSourceCodec by viewModel.badgeGroupSourceCodec.collectAsState()
    val badgeGroupSize by viewModel.badgeGroupSize.collectAsState()
    val episodeAlerts by viewModel.episodeAlertsEnabled.collectAsState()
    // Hero trailers (batch A): the switch lives in PlavioUiPrefs,
    // but the settings view model does not carry it — this row
    // binds through HeroTrailerPref (the same store, the same key).
    val heroTrailersFlow =
        remember(context) {
            com.github.damontecres.wholphin.plavio.HeroTrailerPref
                .flow(context.applicationContext)
        }
    val heroTrailers by heroTrailersFlow.collectAsState(initial = true)
    val settingsScope = rememberCoroutineScope()
    val audioDelayMs by viewModel.audioDelayMs.collectAsState()
    val streamWaitSeconds by viewModel.streamWaitSeconds.collectAsState()
    val fusionSources by viewModel.fusionSources.collectAsState()
    val fusionBusy by viewModel.fusionBusy.collectAsState()
    val fusionNote by viewModel.fusionNote.collectAsState()
    val fusionNoteIsError by viewModel.fusionNoteIsError.collectAsState()
    var fusionLinkInput by remember { mutableStateOf("") }
    var fusionPasteInput by remember { mutableStateOf("") }
    var reducedMotion by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        reducedMotion =
            com.github.damontecres.wholphin.plavio.MotionPreferences.reduced.value
    }
    val updateState by viewModel.updateState.collectAsState()
    var statsEnabled by remember { mutableStateOf(AppStats.enabled(context)) }
    var crashReportsEnabled by remember { mutableStateOf(CrashReports.isEnabled(context)) }

    // Focus travel: landing rows and panel first-controls. Opening a
    // panel focuses its first control; returning focuses the opener.
    val appearanceRowFocus = remember { FocusRequester() }
    val playbackRowFocus = remember { FocusRequester() }
    val streamsRowFocus = remember { FocusRequester() }
    val aboutRowFocus = remember { FocusRequester() }
    // Profiles (batch 6, re-homed in v0.3.34): no landing row and
    // no page here anymore — the Account row's subtitle names the
    // active profile, and the switcher itself lives inside the
    // Account screen.
    val profiles by profilesViewModel.profiles.collectAsState()
    val activeProfileId by profilesViewModel.activeId.collectAsState()
    val qualityRowFocus = remember { FocusRequester() }
    val badgesRowFocus = remember { FocusRequester() }
    val homeCatalogsRowFocus = remember { FocusRequester() }
    val licensesRowFocus = remember { FocusRequester() }
    val appearanceFirstFocus = remember { FocusRequester() }
    val playbackFirstFocus = remember { FocusRequester() }
    val streamsFirstFocus = remember { FocusRequester() }
    val aboutFirstFocus = remember { FocusRequester() }
    val qualityFirstFocus = remember { FocusRequester() }
    val badgesFirstFocus = remember { FocusRequester() }
    var lastPage by remember { mutableStateOf("main") }
    LaunchedEffect(page) {
        val target =
            when (page) {
                "main" ->
                    when (lastPage) {
                        "appearance" -> appearanceRowFocus
                        "playback" -> playbackRowFocus
                        "streams" -> streamsRowFocus
                        "about" -> aboutRowFocus
                        else -> appearanceRowFocus
                    }
                "streams" ->
                    when (lastPage) {
                        "quality" -> qualityRowFocus
                        "badges" -> badgesRowFocus
                        "homeCatalogs" -> homeCatalogsRowFocus
                        else -> qualityRowFocus
                    }
                "about" ->
                    if (lastPage == "licenses") licensesRowFocus else aboutFirstFocus
                "appearance" -> appearanceFirstFocus
                "playback" -> playbackFirstFocus
                else -> null
            }
        if (target != null) {
            // v0.3.15: the v0.3.11–0.3.14 hand-rolled retry loop is
            // gone — it was the same fight-window class the owner's
            // no-swallow rule bans (up to ~0.7s of re-requests after
            // a page flip, any of which could pull focus back from
            // a control the user had just moved to). The shared
            // primitive covers the panel-composes-a-beat-late race
            // with its single next-frame confirmation shot and is
            // then done.
            landFocus(target)
        }
        lastPage = page
    }

    val badgeStyleLabel =
        stringResource(
            when (BadgeStyle.fromName(badgeStyle)) {
                BadgeStyle.GROUPED -> R.string.plavio_settings_badge_grouped
                BadgeStyle.ELITE -> R.string.plavio_settings_badge_elite
                BadgeStyle.NARD -> R.string.plavio_settings_badge_nard
                BadgeStyle.GOLD -> R.string.plavio_settings_badge_gold
                BadgeStyle.MINIMALIST -> R.string.plavio_settings_badge_minimalist
            },
        )
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)) +
                    slideInVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    ) { it / 12 }) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))
            }
        },
        label = "settingsPage",
        modifier = modifier.fillMaxSize(),
    ) { currentPage ->
        when (currentPage) {
            "homeCatalogs" -> PlavioHomeCatalogsScreen(modifier = Modifier.fillMaxSize())
            "licenses" -> LicenseInfo(modifier = Modifier.fillMaxSize())
            "quality" -> {
                LaunchedEffect(Unit) {
                    // v0.3.15: additive landing (see PlavioFocus.landFocus).
                    landFocus(qualityFirstFocus)
                }
                SettingsPanel(title = stringResource(R.string.plavio_settings_quality_order)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        qualityOrder.forEachIndexed { index, bucket ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = bucket,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                )
                                StepperButton(
                                    label = "↑",
                                    enabled = index > 0,
                                    onClick = {
                                        val list = qualityOrder.toMutableList()
                                        list.removeAt(index)
                                        list.add(index - 1, bucket)
                                        viewModel.setQualityOrder(list)
                                    },
                                )
                                StepperButton(
                                    label = "↓",
                                    enabled = index < qualityOrder.size - 1,
                                    onClick = {
                                        val list = qualityOrder.toMutableList()
                                        list.removeAt(index)
                                        list.add(index + 1, bucket)
                                        viewModel.setQualityOrder(list)
                                    },
                                    modifier =
                                        if (index == 0) {
                                            Modifier.focusRequester(qualityFirstFocus)
                                        } else {
                                            Modifier
                                        },
                                )
                            }
                        }
                    }
                }
            }

            "badges" -> {
                LaunchedEffect(Unit) {
                    // v0.3.15: additive landing (see PlavioFocus.landFocus).
                    landFocus(badgesFirstFocus)
                }
                SettingsPanel(title = stringResource(R.string.plavio_settings_badge_style)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RadioRow(
                            label = stringResource(R.string.plavio_settings_badge_grouped),
                            selected = BadgeStyle.fromName(badgeStyle) == BadgeStyle.GROUPED,
                            onClick = { viewModel.setBadgeStyle(BadgeStyle.GROUPED) },
                            modifier = Modifier.focusRequester(badgesFirstFocus),
                        )
                        RadioRow(
                            label = stringResource(R.string.plavio_settings_badge_elite),
                            selected = BadgeStyle.fromName(badgeStyle) == BadgeStyle.ELITE,
                            onClick = { viewModel.setBadgeStyle(BadgeStyle.ELITE) },
                        )
                        RadioRow(
                            label = stringResource(R.string.plavio_settings_badge_nard),
                            selected = BadgeStyle.fromName(badgeStyle) == BadgeStyle.NARD,
                            onClick = { viewModel.setBadgeStyle(BadgeStyle.NARD) },
                        )
                        RadioRow(
                            label = stringResource(R.string.plavio_settings_badge_gold),
                            selected = BadgeStyle.fromName(badgeStyle) == BadgeStyle.GOLD,
                            onClick = { viewModel.setBadgeStyle(BadgeStyle.GOLD) },
                        )
                        RadioRow(
                            label = stringResource(R.string.plavio_settings_badge_minimalist),
                            selected = BadgeStyle.fromName(badgeStyle) == BadgeStyle.MINIMALIST,
                            onClick = { viewModel.setBadgeStyle(BadgeStyle.MINIMALIST) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_badge_details),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_resolution),
                            checked = badgeGroupResolution,
                            onStateChange = { viewModel.setBadgeGroupResolution(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_hdr),
                            checked = badgeGroupHdr,
                            onStateChange = { viewModel.setBadgeGroupHdr(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_audio),
                            checked = badgeGroupAudio,
                            onStateChange = { viewModel.setBadgeGroupAudio(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_languages),
                            checked = badgeGroupLanguages,
                            onStateChange = { viewModel.setBadgeGroupLanguages(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_source_codec),
                            checked = badgeGroupSourceCodec,
                            onStateChange = { viewModel.setBadgeGroupSourceCodec(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_badge_group_size),
                            checked = badgeGroupSize,
                            onStateChange = { viewModel.setBadgeGroupSize(it) },
                        )
                        // Fusion style badges (v0.3.26, phone
                        // parity): the user's own badge sources.
                        // Installed sources dress stream cards
                        // ahead of the built-in style picked above.
                        Text(
                            text = stringResource(R.string.plavio_fusion_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                        Text(
                            text = stringResource(R.string.plavio_fusion_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (fusionNote != null) {
                            Text(
                                text = fusionNote ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    if (fusionNoteIsError) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        LocalPlavioAccent.current.primary
                                    },
                            )
                        }
                        if (fusionSources.isEmpty()) {
                            Text(
                                text = stringResource(R.string.plavio_fusion_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        fusionSources.forEach { source ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = source.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.plavio_fusion_count,
                                                source.badgeCount,
                                                source.groupCount,
                                            ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (source.kind ==
                                    com.github.damontecres.wholphin.plavio.FusionSourceKind.URL
                                ) {
                                    PlavioFixedButton(
                                        text = stringResource(R.string.plavio_fusion_update),
                                        onClick = { viewModel.updateFusionSource(source.id) },
                                        enabled = !fusionBusy,
                                    )
                                }
                                PlavioFixedButton(
                                    text = stringResource(R.string.plavio_fusion_delete),
                                    onClick = { viewModel.deleteFusionSource(source.id) },
                                    enabled = !fusionBusy,
                                    kind = PlavioButtonKind.Danger,
                                )
                            }
                        }
                        PlavioClickToEditField(
                            value = fusionLinkInput,
                            onValueChange = { fusionLinkInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions =
                                androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                                ),
                            onDone = {
                                if (fusionLinkInput.isNotBlank() && !fusionBusy) {
                                    viewModel.addFusionFromUrl(fusionLinkInput)
                                    fusionLinkInput = ""
                                }
                            },
                            emptyHint = stringResource(R.string.plavio_fusion_link_hint),
                        )
                        PlavioFixedButton(
                            text =
                                if (fusionBusy) {
                                    stringResource(R.string.plavio_fusion_working)
                                } else {
                                    stringResource(R.string.plavio_fusion_add_link)
                                },
                            onClick = {
                                viewModel.addFusionFromUrl(fusionLinkInput)
                                fusionLinkInput = ""
                            },
                            enabled = fusionLinkInput.isNotBlank() && !fusionBusy,
                            kind = PlavioButtonKind.Primary,
                        )
                        PlavioClickToEditField(
                            value = fusionPasteInput,
                            onValueChange = { fusionPasteInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions =
                                androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                                ),
                            onDone = {
                                if (fusionPasteInput.isNotBlank() && !fusionBusy) {
                                    viewModel.addFusionFromText(fusionPasteInput)
                                    fusionPasteInput = ""
                                }
                            },
                            emptyHint = stringResource(R.string.plavio_fusion_paste_hint),
                        )
                        PlavioFixedButton(
                            text = stringResource(R.string.plavio_fusion_add_paste),
                            onClick = {
                                viewModel.addFusionFromText(fusionPasteInput)
                                fusionPasteInput = ""
                            },
                            enabled = fusionPasteInput.isNotBlank() && !fusionBusy,
                            kind = PlavioButtonKind.Primary,
                        )
                    }
                }
            }

            "appearance" -> {
                SettingsPanel(title = stringResource(R.string.plavio_settings_appearance)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text =
                                stringResource(R.string.plavio_settings_accent) +
                                    " — " + accent.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            PlavioAccent.entries.forEachIndexed { index, entry ->
                                AccentCircle(
                                    accent = entry,
                                    selected = entry == accent,
                                    onClick = { viewModel.setAccent(entry) },
                                    modifier =
                                        if (index == 0) {
                                            Modifier.focusRequester(appearanceFirstFocus)
                                        } else {
                                            Modifier
                                        },
                                )
                            }
                        }
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_reduced_motion),
                            checked = reducedMotion,
                            onStateChange = { on ->
                                reducedMotion = on
                                com.github.damontecres.wholphin.plavio.MotionPreferences
                                    .setReduced(context, on)
                            },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_reduced_motion_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_look),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        LookChoiceRow(
                            label = stringResource(R.string.plavio_settings_look_full),
                            selected = lookMode != com.github.damontecres.wholphin.plavio.PLAVIO_LOOK_LIGHT,
                            onClick = {
                                viewModel.setLookMode(
                                    com.github.damontecres.wholphin.plavio.PLAVIO_LOOK_FULL,
                                )
                            },
                        )
                        LookChoiceRow(
                            label = stringResource(R.string.plavio_settings_look_light),
                            selected = lookMode == com.github.damontecres.wholphin.plavio.PLAVIO_LOOK_LIGHT,
                            onClick = {
                                viewModel.setLookMode(
                                    com.github.damontecres.wholphin.plavio.PLAVIO_LOOK_LIGHT,
                                )
                            },
                        )
                        // Text size + idle screen (v0.3.26 batch 5).
                        CycleRow(
                            label = stringResource(R.string.plavio_settings_text_size),
                            value =
                                stringResource(
                                    when (textSize) {
                                        com.github.damontecres.wholphin.plavio.PlavioTextSize.LARGE ->
                                            R.string.plavio_settings_text_large
                                        com.github.damontecres.wholphin.plavio.PlavioTextSize.EXTRA ->
                                            R.string.plavio_settings_text_extra
                                        else -> R.string.plavio_settings_text_standard
                                    },
                                ),
                            onClick = { viewModel.cycleTextSize() },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_text_size_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CycleRow(
                            label = stringResource(R.string.plavio_settings_idle_screen),
                            value =
                                if (idleScreenMinutes == 0) {
                                    stringResource(R.string.plavio_player_sleep_off)
                                } else {
                                    stringResource(
                                        R.string.plavio_player_sleep_minutes,
                                        idleScreenMinutes,
                                    )
                                },
                            onClick = { viewModel.cycleIdleScreen() },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_idle_screen_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            "playback" -> {
                SettingsPanel(title = stringResource(R.string.plavio_settings_playback)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_autoplay_best),
                            checked = autoplayBest,
                            onStateChange = { viewModel.setAutoplayBestStream(it) },
                            modifier = Modifier.focusRequester(playbackFirstFocus),
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_autoplay_best_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // v0.3.26 (audit fix): "Autoplay by rule" +
                        // its Preferred quality cycle live HERE now,
                        // directly under the switch they depend on.
                        // They sat in the Streams panel, but the rule
                        // only chooses HOW the pick is made — whether
                        // anything autoplays at all is decided by
                        // "Autoplay best stream" above, and with that
                        // off the rule switch flipped forever with no
                        // visible effect. Together they read as one
                        // thought: autoplay on/off, then by rule,
                        // then which quality.
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_autoplay_rule),
                            checked = streamAutoplay,
                            onStateChange = { viewModel.setStreamAutoplay(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_autoplay_rule_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (streamAutoplay) {
                            CycleRow(
                                label = stringResource(R.string.plavio_settings_autoplay_quality),
                                value = autoplayQuality,
                                onClick = {
                                    val options = listOf("Auto") + com.github.damontecres.wholphin.plavio.QUALITY_ORDER_OPTIONS
                                    val next = options[(options.indexOf(autoplayQuality) + 1) % options.size]
                                    viewModel.setAutoplayQuality(next)
                                },
                            )
                        }
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_autoplay_next),
                            checked = autoplayNext,
                            onStateChange = { viewModel.setAutoPlayNextEpisode(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_autoplay_next_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_skip_intro),
                            checked = showSkipIntro,
                            onStateChange = { viewModel.setShowSkipIntro(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_skip_intro_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Spoiler blur (batch 6): unwatched episode
                        // pictures render blurred on the details page.
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_blur_unwatched),
                            checked = blurUnwatched,
                            onStateChange = { viewModel.setBlurUnwatchedEpisodes(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_blur_unwatched_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // PrePlay (batch 6): background stream
                        // resolution; default OFF at first ship.
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_preplay),
                            checked = prePlay,
                            onStateChange = { viewModel.setPrePlayEnabled(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_preplay_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Auto Frame Rate (batch 6): display mode
                        // matching in the player; default OFF.
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_auto_frame_rate),
                            checked = autoFrameRate,
                            onStateChange = { viewModel.setAutoFrameRate(it) },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_auto_frame_rate_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Hero trailers (batch A): the Home hero's
                        // motion — muted trailer previews (10 s
                        // clips) and the living-photo backdrop zoom.
                        // Off = a fully static hero.
                        PlavioSwitchRow(
                            label = "Hero trailers",
                            checked = heroTrailers,
                            onStateChange = { on ->
                                settingsScope.launch {
                                    com.github.damontecres.wholphin.plavio.HeroTrailerPref
                                        .set(context.applicationContext, on)
                                }
                            },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_episode_alerts),
                            checked = episodeAlerts,
                            onStateChange = { on ->
                                viewModel.setEpisodeAlertsEnabled(on)
                                com.github.damontecres.wholphin.plavio.EpisodeAlerts
                                    .ensureScheduled(context, on)
                            },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_episode_alerts_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.audio_passthrough),
                            checked = audioPassthrough,
                            onStateChange = { viewModel.setAudioPassthrough(it) },
                        )
                        Text(
                            text = stringResource(R.string.audio_passthrough_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Audio delay (v0.3.26): per-device, in
                        // 50 ms steps — minus/plus steppers in the
                        // quality page's shape, value in the middle.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.plavio_settings_audio_delay),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            StepperButton(
                                label = "−",
                                enabled =
                                    audioDelayMs >
                                        -com.github.damontecres.wholphin.plavio.AUDIO_DELAY_MAX_MS,
                                onClick = {
                                    viewModel.setAudioDelayMs(
                                        audioDelayMs -
                                            com.github.damontecres.wholphin.plavio.AUDIO_DELAY_STEP_MS,
                                    )
                                },
                            )
                            Text(
                                text =
                                    if (audioDelayMs == 0) {
                                        stringResource(R.string.plavio_player_off)
                                    } else {
                                        stringResource(
                                            R.string.plavio_settings_audio_delay_value,
                                            audioDelayMs,
                                        )
                                    },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            StepperButton(
                                label = "+",
                                enabled =
                                    audioDelayMs <
                                        com.github.damontecres.wholphin.plavio.AUDIO_DELAY_MAX_MS,
                                onClick = {
                                    viewModel.setAudioDelayMs(
                                        audioDelayMs +
                                            com.github.damontecres.wholphin.plavio.AUDIO_DELAY_STEP_MS,
                                    )
                                },
                            )
                        }
                        Text(
                            text = stringResource(R.string.plavio_settings_audio_delay_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            "streams" -> {
                SettingsPanel(title = stringResource(R.string.plavio_settings_streams)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsNavRow(
                            title = stringResource(R.string.plavio_settings_quality_order),
                            summary = qualityOrder.joinToString(" › "),
                            onClick = { page = "quality" },
                            modifier = Modifier.focusRequester(qualityRowFocus),
                        )
                        // "Autoplay by rule" + "Preferred quality"
                        // moved to the Playback panel in v0.3.26 —
                        // they belong with "Autoplay best stream",
                        // the switch that decides whether anything
                        // autoplays at all (see the Playback panel).
                        SettingsNavRow(
                            title = stringResource(R.string.plavio_settings_badge_style),
                            summary = badgeStyleLabel,
                            onClick = { page = "badges" },
                            modifier = Modifier.focusRequester(badgesRowFocus),
                        )
                        SettingsNavRow(
                            title = stringResource(R.string.plavio_home_catalogs_title),
                            summary = null,
                            onClick = { page = "homeCatalogs" },
                            modifier = Modifier.focusRequester(homeCatalogsRowFocus),
                        )
                        // Stream wait (v0.3.26): the resolution
                        // budget, cycled — Default is today's
                        // behaviour (no overall cap).
                        CycleRow(
                            label = stringResource(R.string.plavio_settings_stream_wait),
                            value =
                                if (streamWaitSeconds == 0) {
                                    stringResource(R.string.plavio_settings_stream_wait_default)
                                } else {
                                    stringResource(
                                        R.string.plavio_settings_stream_wait_seconds,
                                        streamWaitSeconds,
                                    )
                                },
                            onClick = {
                                val options =
                                    com.github.damontecres.wholphin.plavio.STREAM_WAIT_OPTIONS
                                val next =
                                    options[(options.indexOf(streamWaitSeconds) + 1) % options.size]
                                viewModel.setStreamWaitSeconds(next)
                            },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_stream_wait_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            "about" -> {
                SettingsPanel(title = stringResource(R.string.plavio_settings_about)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // v0.3.16 (note 4): Check for updates LEADS
                        // the panel and takes its first focus — the
                        // owner's TV had no findable manual path
                        // when the button sat fourth, below three
                        // switches. It runs the real updater check
                        // (PlavioSettingsViewModel.checkForUpdate →
                        // PlavioUpdater) and the status line beside
                        // it reports the result in plain words; the
                        // install button appears under it when an
                        // update is found.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            PlavioFixedButton(
                                text = stringResource(R.string.plavio_settings_check_updates),
                                onClick = { viewModel.checkForUpdate() },
                                enabled =
                                    updateState !is PlavioUpdateUiState.Checking &&
                                        updateState !is PlavioUpdateUiState.Downloading,
                                focusRequester = aboutFirstFocus,
                            )
                            UpdateStatusText(updateState)
                        }
                        val installableUpdate =
                            when (val s = updateState) {
                                is PlavioUpdateUiState.Available -> s.update
                                is PlavioUpdateUiState.InstallFailed -> s.update
                                is PlavioUpdateUiState.NeedsPermission -> s.update
                                else -> null
                            }
                        if (installableUpdate != null) {
                            PlavioFixedButton(
                                text =
                                    stringResource(R.string.plavio_update_now) +
                                        " — V${installableUpdate.versionName}",
                                onClick = { viewModel.installUpdate(installableUpdate) },
                                kind = PlavioButtonKind.Primary,
                            )
                        }
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_auto_update),
                            checked = autoUpdate,
                            onStateChange = { viewModel.setAutoUpdateCheck(it) },
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_anonymous_stats),
                            checked = statsEnabled,
                            onStateChange = { on ->
                                statsEnabled = on
                                AppStats.setEnabled(context, on)
                            },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_anonymous_stats_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PlavioSwitchRow(
                            label = stringResource(R.string.plavio_settings_crash_reports),
                            checked = crashReportsEnabled,
                            onStateChange = { on ->
                                crashReportsEnabled = on
                                CrashReports.setEnabled(context, on)
                            },
                        )
                        Text(
                            text = stringResource(R.string.plavio_settings_crash_reports_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // What's New (v0.3.26): the permanent door
                        // to the sheet the update itself shows once.
                        SettingsNavRow(
                            title = stringResource(R.string.plavio_whats_new_title),
                            summary = null,
                            onClick = onShowWhatsNew,
                        )
                        SettingsNavRow(
                            title = stringResource(R.string.plavio_settings_licenses),
                            summary = null,
                            onClick = { page = "licenses" },
                            modifier = Modifier.focusRequester(licensesRowFocus),
                        )
                    }
                }
            }

            else -> {
                // The landing: the sample's six rows. (v0.3.12: the
                // brand lockup floats and reserves nothing, so the
                // top padding is a normal margin, not a clearance.)
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    contentPadding = PaddingValues(end = PlavioChrome.endPad(), top = 72.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.plavio_settings_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    item {
                        SettingsLandingRow(
                            letter = "A",
                            title = stringResource(R.string.plavio_settings_appearance),
                            subtitle = "Theme Onyx · Accent ${accent.label}",
                            onClick = { page = "appearance" },
                            modifier = Modifier.focusRequester(appearanceRowFocus),
                        )
                    }
                    item {
                        SettingsLandingRow(
                            letter = "P",
                            title = stringResource(R.string.plavio_settings_playback),
                            subtitle = stringResource(R.string.plavio_settings_landing_playback_sub),
                            onClick = { page = "playback" },
                            modifier = Modifier.focusRequester(playbackRowFocus),
                        )
                    }
                    item {
                        SettingsLandingRow(
                            letter = "S",
                            title = stringResource(R.string.plavio_settings_streams),
                            subtitle = stringResource(R.string.plavio_settings_landing_streams_sub),
                            onClick = { page = "streams" },
                            modifier = Modifier.focusRequester(streamsRowFocus),
                        )
                    }
                    item {
                        SettingsLandingRow(
                            letter = "A",
                            title = stringResource(R.string.plavio_settings_addons),
                            subtitle =
                                stringResource(
                                    R.string.plavio_settings_landing_addons_sub,
                                    addons.size,
                                    addons.joinToString(", ") { it.name },
                                ),
                            onClick = onOpenAddons,
                        )
                    }
                    item {
                        // Account (v0.3.34): the subtitle names the
                        // active profile first, then the sign-in /
                        // sync state — the sample's "Default profile
                        // · Signed in · Sync on". The Profiles row
                        // that used to sit below this one is gone:
                        // the switcher lives inside Account now.
                        SettingsLandingRow(
                            letter = "A",
                            title = stringResource(R.string.plavio_settings_account),
                            subtitle =
                                (profiles.firstOrNull { it.id == activeProfileId }?.name
                                    ?: stringResource(R.string.plavio_profiles_heading)) +
                                    " profile · " +
                                    if (accountState.plavioEmail != null) {
                                        stringResource(R.string.plavio_settings_landing_account_in)
                                    } else {
                                        stringResource(R.string.plavio_settings_account_sub)
                                    },
                            onClick = onOpenAccount,
                        )
                    }
                    item {
                        // About carries NO mark (the sample's rule:
                        // page rows get "»", this one doesn't — it
                        // still opens the About panel, where Check
                        // for updates lives).
                        SettingsLandingRow(
                            letter = "A",
                            title = stringResource(R.string.plavio_settings_about),
                            subtitle =
                                "Superflix v${viewModel.installedVersionName()} · " +
                                    stringResource(R.string.plavio_settings_check_updates),
                            showMark = false,
                            onClick = { page = "about" },
                            modifier = Modifier.focusRequester(aboutRowFocus),
                        )
                    }
                }
            }
        }
    }
}

/**
 * One landing row of the redesign: letter chip, title + subtitle,
 * and "»" at the right end when the row carries a page. The whole
 * row is the click target; focus is the accent ring only.
 */
@Composable
private fun SettingsLandingRow(
    letter: String,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMark: Boolean = true,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = PlavioOnyx.PanelFramed,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = PlavioOnyx.PanelFramed,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
                pressedContainerColor = PlavioOnyx.PanelFramed,
                pressedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = plavioRowFocusBorder(RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LocalPlavioAccent.current.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalPlavioAccent.current.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showMark) {
                Text(
                    text = "»",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One TV-look choice row (Settings → Appearance): the picked look
 * carries the accent dot, focus is the accent ring only. */
@Composable
private fun LookChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = PlavioOnyx.PanelVariant,
                contentColor = PlavioOnyx.TextPrimary,
                focusedContainerColor = PlavioOnyx.PanelVariant,
                focusedContentColor = PlavioOnyx.TextPrimary,
                pressedContainerColor = PlavioOnyx.PanelVariant,
                pressedContentColor = PlavioOnyx.TextPrimary,
            ),
        border = plavioRowFocusBorder(RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (selected) "●  " else "○  ",
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) LocalPlavioAccent.current.primary else PlavioOnyx.TextSecondary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = PlavioOnyx.TextPrimary,
            )
        }
    }
}

/** A folded settings sub-panel: panel title over its controls, same
 * page padding as the settings root. Top padding clears the brand
 * block at the corner.
 *
 * v0.3.11 — this is a plain VERTICALLY SCROLLING column now, not a
 * LazyColumn. The old form wrapped the title and the ENTIRE panel in
 * two lazy items, so every control lived inside one oversized item —
 * and a focusable buried below the fold of a single giant lazy item
 * cannot be scrolled into focus reliably. That is exactly why the
 * remote could never reach About's "Check for updates" button (and
 * why the Badges panel's lower switches were at risk): the button
 * existed, but the list had no item boundary to scroll to. In a
 * scrolling column every control is a direct scroll child and the
 * focus system's bring-into-view walks it into sight. */
@Composable
private fun SettingsPanel(
    title: String,
    content: @Composable () -> Unit,
) {
    val scrollState = androidx.compose.foundation.rememberScrollState()
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(end = 40.dp, top = 72.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
        ) {
            PlavioPanel(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

/**
 * One folded entry inside a panel: title (+ current-value summary)
 * and "»"; opens its sub-panel on click. The whole row is the click
 * target — no "Open" words. Focus is the accent ring only, scale
 * pinned (the tv-material 1.1 growth clipped row text in panels).
 */
@Composable
private fun SettingsNavRow(
    title: String,
    summary: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
                pressedContainerColor = MaterialTheme.colorScheme.surface,
                pressedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = plavioRowFocusBorder(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = "»",
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun UpdateStatusText(state: PlavioUpdateUiState) {
    val text =
        when (state) {
            PlavioUpdateUiState.Idle -> null
            PlavioUpdateUiState.Checking -> stringResource(R.string.plavio_update_checking)
            PlavioUpdateUiState.UpToDate -> stringResource(R.string.plavio_update_up_to_date)
            PlavioUpdateUiState.Failed -> stringResource(R.string.plavio_update_failed)
            is PlavioUpdateUiState.Available ->
                stringResource(R.string.plavio_update_available_text, state.update.versionName)
            is PlavioUpdateUiState.Downloading -> stringResource(R.string.plavio_update_downloading)
            is PlavioUpdateUiState.InstallFailed ->
                stringResource(R.string.plavio_update_install_failed)
            is PlavioUpdateUiState.NeedsPermission ->
                stringResource(R.string.plavio_update_permission_needed)
        }
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color =
                if (state is PlavioUpdateUiState.Failed ||
                    state is PlavioUpdateUiState.InstallFailed
                ) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
    }
}

@Composable
private fun AccentCircle(
    accent: PlavioAccent,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            Modifier
                .size(52.dp)
                .then(
                    if (selected) {
                        Modifier.border(
                            2.5.dp,
                            accent.primary,
                            CircleShape,
                        )
                    } else {
                        Modifier
                    },
                ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            // v0.3.17 (owner note 4): the caller's modifier — for
            // the first circle, the Appearance panel's opening
            // focus requester — belongs on THIS focusable Surface.
            // It used to ride the outer (non-focusable) Box: the
            // one first-focus attachment in Settings not sitting on
            // its focusable node (every sibling panel's requester
            // is on its row/button Surface directly), so the
            // Appearance panel's scripted landing had no guaranteed
            // target and the remote stayed live on whatever held
            // focus before — the capsule, whose profile button
            // opens Account/Login: the owner's "clicked Light in
            // Appearance and it opened login" report.
            modifier = modifier.size(42.dp),
            shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = accent.primary,
                    contentColor = accent.primary,
                    focusedContainerColor = accent.primary,
                    focusedContentColor = accent.primary,
                ),
            border =
                ClickableSurfaceDefaults.border(
                    focusedBorder =
                        androidx.tv.material3.Border(
                            border =
                                androidx.compose.foundation.BorderStroke(
                                    2.5.dp,
                                    LocalPlavioAccent.current.primary,
                                ),
                            shape = CircleShape,
                        ),
                    pressedBorder =
                        androidx.tv.material3.Border(
                            border =
                                androidx.compose.foundation.BorderStroke(
                                    2.5.dp,
                                    LocalPlavioAccent.current.primary,
                                ),
                            shape = CircleShape,
                        ),
                ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        ) {
            val gradient = accent.pickerGradient
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (gradient != null) {
                                Modifier.background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colorStops = gradient,
                                    ),
                                    CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        ),
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint =
                    if (accent.primary.luminance() > 0.5f) {
                        PlavioOnyx.Background
                    } else {
                        PlavioOnyx.TextPrimary
                    },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalPlavioAccent.current
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
                pressedContainerColor = MaterialTheme.colorScheme.surface,
                pressedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = plavioRowFocusBorder(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .border(
                            2.dp,
                            if (selected) accent.primary else PlavioOnyx.TextSecondary,
                            CircleShape,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier =
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent.primary),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = PlavioOnyx.GlassFill,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = PlavioOnyx.GlassFill,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
                pressedContainerColor = PlavioOnyx.GlassFill,
                pressedContentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = PlavioOnyx.GlassFill,
                disabledContentColor = PlavioOnyx.TextSecondary,
            ),
        border = plavioRowFocusBorder(RoundedCornerShape(10.dp)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** A settings row whose value cycles through its options on click. */
@Composable
private fun CycleRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
                pressedContainerColor = MaterialTheme.colorScheme.surface,
                pressedContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        border = plavioRowFocusBorder(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
