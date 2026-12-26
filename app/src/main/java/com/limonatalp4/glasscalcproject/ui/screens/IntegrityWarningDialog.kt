package com.limonatalp4.glasscalcproject.ui.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.ui.components.DialogAnimatedContent
import com.limonatalp4.glasscalcproject.ui.components.GlassCardContainer
import com.limonatalp4.glasscalcproject.ui.components.GlassDialogDefaults
import com.limonatalp4.glasscalcproject.ui.components.GlassHeaderIconButton
import com.limonatalp4.glasscalcproject.ui.components.GlassSurface
import com.limonatalp4.glasscalcproject.ui.components.pressScale
import com.limonatalp4.glasscalcproject.ui.components.rememberDialogTransitionController
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrityWarningDialog(
    onExitApp: () -> Unit,
    onContinueRestricted: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val context = LocalContext.current
    val view = LocalView.current

    fun triggerHaptic() {
        HapticUtil.performAppHaptic(context, view, hapticFeedbackEnabled, hapticIntensity)
    }

    val dialogTransition = rememberDialogTransitionController(onContinueRestricted)
    val borderAccent = GlassDialogDefaults.borderAccentColor(glassProps)

    val shellBorder = remember(colorScheme.error, borderAccent, glassProps.isDark) {
        BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    colorScheme.error.copy(alpha = if (glassProps.isDark) 0.42f else 0.34f),
                    colorScheme.error.copy(alpha = if (glassProps.isDark) 0.22f else 0.20f),
                    borderAccent.copy(alpha = if (glassProps.isDark) 0.16f else 0.18f)
                )
            )
        )
    }

    val warningBadgeBg = remember(colorScheme.error, glassProps.isDark) {
        colorScheme.error.copy(alpha = if (glassProps.isDark) 0.18f else 0.12f)
    }

    val warningBadgeBorder = remember(colorScheme.error, glassProps.isDark) {
        BorderStroke(
            width = 0.75.dp,
            color = colorScheme.error.copy(alpha = if (glassProps.isDark) 0.40f else 0.32f)
        )
    }

    val messageCardBorder = remember(colorScheme.error, glassProps.isDark) {
        BorderStroke(
            width = 0.75.dp,
            color = colorScheme.error.copy(alpha = if (glassProps.isDark) 0.26f else 0.22f)
        )
    }

    val messageCardBg = remember(colorScheme.error, glassProps.isDark) {
        colorScheme.error.copy(alpha = if (glassProps.isDark) 0.08f else 0.05f)
    }

    BasicAlertDialog(
        onDismissRequest = { dialogTransition.dismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        modifier = Modifier.testTag("dialog_integrity_warning")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Transparent outside-tap scrim matching other Liquid Glass dialogs
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        dialogTransition.dismiss()
                    }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxDialogHeight = maxHeight * 0.9f
                DialogAnimatedContent(visibleState = dialogTransition.visibleState) {
                    GlassSurface(
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .heightIn(max = maxDialogHeight)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent()
                                    }
                                }
                            },
                        shape = GlassDialogDefaults.DialogShellShape,
                        customBgColor = GlassDialogDefaults.dialogShellBackgroundColor(glassProps),
                        borderStroke = shellBorder,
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
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    GlassSurface(
                                        shape = CircleShape,
                                        customBgColor = warningBadgeBg,
                                        borderStroke = warningBadgeBorder,
                                        enableBorderGlow = false,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.security_integrity_title),
                                        color = colorScheme.primary,
                                        fontSize = 18.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                GlassHeaderIconButton(
                                    onClick = {
                                        triggerHaptic()
                                        dialogTransition.dismiss()
                                    },
                                    icon = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.nav_close),
                                    glassProps = glassProps,
                                    shape = GlassDialogDefaults.PillShape
                                )
                            }

                            // Message card
                            GlassCardContainer(
                                glassProps = glassProps,
                                shape = GlassDialogDefaults.UnifiedPillShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                                backgroundColor = messageCardBg,
                                borderStroke = messageCardBorder,
                                glowScale = 0.0f
                            ) {
                                Text(
                                    text = stringResource(R.string.security_integrity_message),
                                    color = colorScheme.primary.copy(alpha = 0.92f),
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp,
                                    textAlign = TextAlign.Start
                                )
                            }

                            // Action pills
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val exitInteraction = remember { MutableInteractionSource() }
                                val exitBg = remember(colorScheme.error) {
                                    colorScheme.error.copy(alpha = 0.92f)
                                }
                                val exitBorder = remember(colorScheme.error) {
                                    BorderStroke(
                                        width = 0.75.dp,
                                        color = colorScheme.error.copy(alpha = 0.35f)
                                    )
                                }
                                CompositionLocalProvider(LocalContentColor provides colorScheme.onError) {
                                    GlassSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                                            .pressScale(exitInteraction)
                                            .testTag("btn_integrity_exit"),
                                        shape = GlassDialogDefaults.PrimaryActionButtonShape,
                                        customBgColor = exitBg,
                                        borderStroke = exitBorder,
                                        onClick = {
                                            triggerHaptic()
                                            onExitApp()
                                        },
                                        role = Role.Button,
                                        interactionSource = exitInteraction,
                                        glowScale = 0.0f
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = GlassDialogDefaults.PrimaryActionButtonHeight)
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(R.string.security_integrity_exit),
                                                fontSize = 14.5.sp,
                                                lineHeight = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onError,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                val continueInteraction = remember { MutableInteractionSource() }
                                GlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = GlassDialogDefaults.ActionButtonMinHeight)
                                        .pressScale(continueInteraction)
                                        .testTag("btn_integrity_continue"),
                                    shape = GlassDialogDefaults.PillShape,
                                    customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                    onClick = {
                                        triggerHaptic()
                                        dialogTransition.dismiss()
                                    },
                                    role = Role.Button,
                                    interactionSource = continueInteraction,
                                    glowScale = 0.0f
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = GlassDialogDefaults.ActionButtonMinHeight)
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.security_integrity_continue_restricted),
                                            fontSize = 14.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.primary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
