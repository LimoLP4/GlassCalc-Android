package com.limonatalp4.glasscalcproject.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderIconButton
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberDialogTransitionController
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun formatHistoryTimestamp(
    timestamp: Long,
    locale: Locale,
    nowMillis: Long = System.currentTimeMillis(),
    timeFormat: DateFormat = SimpleDateFormat("HH:mm:ss", locale),
    dateOnlyFormat: DateFormat = DateFormat.getDateInstance(DateFormat.SHORT, locale)
): String {
    val date = Date(timestamp)
    val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val itemCal = Calendar.getInstance().apply { time = date }
    val isSameDay = itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
        itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
    return if (isSameDay) {
        timeFormat.format(date)
    } else {
        "${dateOnlyFormat.format(date)} ${timeFormat.format(date)}"
    }
}

@Composable
fun HistorySheet(
    history: List<CalculationHistoryItem>,
    @Suppress("UNUSED_PARAMETER") currentTheme: AppTheme,
    glassState: LiquidGlassState? = null,
    onSelect: (CalculationHistoryItem) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onBackPressed: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val activeLocale = androidx.core.os.ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.getDefault()
    val timeFormat = remember(activeLocale) { SimpleDateFormat("HH:mm:ss", activeLocale) }
    val dateOnlyFormat = remember(activeLocale) { DateFormat.getDateInstance(DateFormat.SHORT, activeLocale) }

    fun triggerHaptic() {
        HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
    }

    val glassProps = LocalGlassProperties.current
    val pillShape = GlassDialogDefaults.DialogShellShape
    val pillBackgroundColor = GlassDialogDefaults.dialogShellBackgroundColor(glassProps)
    val pillBorder = GlassDialogDefaults.dialogShellGlassBorder(glassProps)
    val hairlineBorder = GlassDialogDefaults.hairlineBorderStroke(glassProps)
    val subtlePillBg = GlassDialogDefaults.subtlePillBackgroundColor(glassProps)
    val itemCardBackground = GlassDialogDefaults.cardBackgroundColor()
    val itemCardBorder = hairlineBorder

    val transitionController = rememberDialogTransitionController(onDismiss)

    val scrimAlpha by animateFloatAsState(
        targetValue = if (transitionController.visibleState.targetState) {
            if (glassProps.isDark) 0.45f else 0.25f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 200),
        label = "history_scrim_alpha"
    )

    BackHandler(enabled = transitionController.visibleState.targetState) {
        if (onBackPressed != null) {
            transitionController.dismissWith(onBackPressed)
        } else {
            transitionController.dismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(15f)
    ) {
        // Dimmed outside-tap scrim (dismisses on outside click)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.scrim.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    transitionController.dismiss()
                }
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.navigationBars)
                        .union(WindowInsets.displayCutout)
                        .union(WindowInsets.ime)
                )
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
                maxWidth > maxHeight
            val isCompactLandscape = isLandscape && maxHeight < 560.dp

            val panelHeightModifier = if (isCompactLandscape) {
                Modifier.heightIn(
                    min = 180.dp.coerceAtMost(maxHeight * 0.72f),
                    max = maxHeight * 0.80f
                )
            } else {
                Modifier.height(maxHeight * 0.55f)
            }

            AnimatedVisibility(
                visibleState = transitionController.visibleState,
                enter = slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 200)
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { it / 3 },
                    animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 150)
                ) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
                )
            ) {
                GlassSurface(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .then(panelHeightModifier)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent()
                                }
                            }
                        },
                    glassState = glassState,
                    shape = pillShape,
                    customBgColor = pillBackgroundColor,
                    borderStroke = pillBorder,
                    shadowElevation = 20.dp,
                    glowScale = 0.60f
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(GlassDialogDefaults.dialogShellSheenBrush(glassProps))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCompactLandscape) {
                                    Modifier.animateContentSize(
                                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                    )
                                } else {
                                    Modifier.fillMaxHeight()
                                }
                            )
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = if (isCompactLandscape) 16.dp else 20.dp,
                                bottom = if (isCompactLandscape) 16.dp else 20.dp
                            )
                            .testTag("history_sheet")
                    ) {
                        // Header Bar (Title on left, optional Clear + X Close Pill on right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Pill Badge Title
                            GlassSurface(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp),
                                shape = GlassDialogDefaults.UnifiedPillShape,
                                customBgColor = subtlePillBg,
                                borderStroke = hairlineBorder,
                                enableBorderGlow = false
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.title_history),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (history.isNotEmpty()) {
                                    val clearHistoryInteraction = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = {
                                            triggerHaptic()
                                            onClear()
                                        },
                                        interactionSource = clearHistoryInteraction,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = colorScheme.error
                                        ),
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        border = BorderStroke(0.75.dp, colorScheme.error.copy(alpha = 0.45f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .pressScale(clearHistoryInteraction)
                                            .testTag("btn_clear_history")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.btn_history_clear),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Liquid-Glass Pill Close Button ("X")
                                GlassHeaderIconButton(
                                    onClick = {
                                        HapticUtil.performAppHaptic(
                                            context = context,
                                            view = view,
                                            enabled = hapticFeedbackEnabled,
                                            intensityLevel = hapticIntensity
                                        )
                                        transitionController.dismiss()
                                    },
                                    icon = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.nav_close),
                                    containerColor = subtlePillBg,
                                    borderStroke = hairlineBorder,
                                    modifier = Modifier.testTag("btn_close_history")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isCompactLandscape) 12.dp else 16.dp))

                        if (history.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isCompactLandscape) {
                                            Modifier
                                                .verticalScroll(rememberScrollState())
                                                .padding(vertical = 24.dp)
                                        } else {
                                            Modifier
                                                .weight(1f, fill = true)
                                                .verticalScroll(rememberScrollState())
                                                .padding(vertical = 32.dp)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = colorScheme.primary.copy(alpha = 0.65f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.history_empty),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("text_history_empty")
                                    )
                                }
                            }
                        } else {
                            val nowMillis = remember(history) { System.currentTimeMillis() }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                            ) {
                                items(history, key = { it.id }) { item ->
                                    val itemInteraction = remember { MutableInteractionSource() }
                                    val historyItemCd = stringResource(R.string.cd_history_item, item.expression, item.result)
                                    GlassSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .pressScale(itemInteraction)
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = historyItemCd
                                            }
                                            .testTag("history_item_${item.id}"),
                                        shape = GlassDialogDefaults.UnifiedPillShape,
                                        borderStroke = itemCardBorder,
                                        customBgColor = itemCardBackground,
                                        glowScale = 0.45f,
                                        role = Role.Button,
                                        onClick = {
                                            triggerHaptic()
                                            onSelect(item)
                                            transitionController.dismiss()
                                        },
                                        interactionSource = itemInteraction
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.expression,
                                                    fontSize = 16.sp,
                                                    color = colorScheme.primary,
                                                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                val formattedTimestamp = formatHistoryTimestamp(
                                                    timestamp = item.timestamp,
                                                    locale = activeLocale,
                                                    nowMillis = nowMillis,
                                                    timeFormat = timeFormat,
                                                    dateOnlyFormat = dateOnlyFormat
                                                )
                                                Text(
                                                    text = formattedTimestamp,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = "= ${item.result}",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colorScheme.primary,
                                                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textAlign = TextAlign.End
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
