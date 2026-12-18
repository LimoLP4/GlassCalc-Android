package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorDisplayState
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import kotlinx.coroutines.flow.StateFlow

/**
 * In-window floating input bar shown strictly on short/narrow landscape screens
 * when the system soft keyboard covers the left-side GlassDisplay.
 * Mirrors the real display StateFlow without stealing IME focus from DisplayExpressionField.
 */
@Composable
fun LandscapeImeInputPopup(
    visible: Boolean,
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    angleMode: AngleMode,
    displayFontFamily: FontFamily,
    glassState: LiquidGlassState?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 140, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 110, easing = FastOutLinearInEasing)),
        modifier = modifier
            .fillMaxSize()
            .zIndex(8f)
    ) {
        val displayState by displayStateFlow.collectAsState()
        val expression = displayState.expression
        val result = displayState.result
        val errorMessage = displayState.errorMessage
        val safeCursor = displayState.cursorPosition.coerceIn(0, expression.length)
        val beforeCursor = expression.substring(0, safeCursor)
        val afterCursor = expression.substring(safeCursor)
        val scrollState = rememberScrollState()

        LaunchedEffect(expression, safeCursor) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }

        val infiniteTransition = rememberInfiniteTransition(label = "ime_popup_cursor_blink")
        val cursorAlpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ime_popup_cursor_alpha"
        )

        val displayBackgroundColor = remember(glassProps.isTiefschwarz) {
            if (glassProps.isTiefschwarz) Color.Black else null
        }
        val confirmBgColor = remember(colorScheme.primary) {
            colorScheme.primary.copy(alpha = 0.22f)
        }
        val confirmBorder = remember(colorScheme.primary) {
            BorderStroke(width = 1.dp, color = colorScheme.primary.copy(alpha = 0.55f))
        }
        val badgeBgColor = remember(colorScheme.surfaceVariant) {
            colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
        val scrimColor = remember(glassProps.isTiefschwarz, colorScheme.background) {
            if (glassProps.isTiefschwarz) {
                Color.Black.copy(alpha = 0.84f)
            } else {
                colorScheme.background.copy(alpha = 0.82f)
            }
        }
        val cursorShape = remember { RoundedCornerShape(1.dp) }
        val confirmInteraction = remember { MutableInteractionSource() }
        val exprCd = if (expression.isEmpty()) {
            stringResource(R.string.cd_display_expression_empty)
        } else {
            stringResource(R.string.cd_display_expression, expression)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Backdrop scrim above the keyboard so peeking keypad buttons blend softly behind the glass pill
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            // Floating full-pill input bar docked cleanly right above the soft keyboard
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .animateEnterExit(
                        enter = slideInVertically(tween(durationMillis = 160, easing = FastOutSlowInEasing)) { it / 2 },
                        exit = slideOutVertically(tween(durationMillis = 120, easing = FastOutLinearInEasing)) { it / 2 }
                    )
                    .windowInsetsPadding(
                        WindowInsets.ime
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("landscape_ime_input_popup"),
                glassState = glassState,
                shape = CircleShape,
                borderStroke = glassProps.containerBorderStroke,
                customBgColor = displayBackgroundColor,
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Angle mode pill matching DisplayStatusBar styling
                    GlassSurface(
                        modifier = Modifier.size(width = 48.dp, height = 32.dp),
                        shape = CircleShape,
                        customBgColor = badgeBgColor,
                        borderStroke = glassProps.containerBorderStroke,
                        glassState = glassState
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = angleMode.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Live mirrored expression with blinking cursor at the exact insertion point
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState)
                            .semantics { contentDescription = exprCd }
                            .testTag("ime_popup_expression_text"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        if (expression.isEmpty()) {
                            Text(
                                text = "0",
                                fontSize = 20.sp,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .padding(start = 1.dp)
                                    .width(2.dp)
                                    .height(22.dp)
                                    .graphicsLayer { alpha = cursorAlpha }
                                    .background(colorScheme.primary, cursorShape)
                            )
                        } else {
                            if (beforeCursor.isNotEmpty()) {
                                Text(
                                    text = beforeCursor,
                                    fontSize = 20.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(22.dp)
                                    .graphicsLayer { alpha = cursorAlpha }
                                    .background(colorScheme.primary, cursorShape)
                            )
                            if (afterCursor.isNotEmpty()) {
                                Text(
                                    text = afterCursor,
                                    fontSize = 20.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Live result preview or inline error
                    if (!errorMessage.isNullOrEmpty()) {
                        Text(
                            text = errorMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.error,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                    } else if (result.isNotEmpty() && expression.isNotEmpty()) {
                        Text(
                            text = "= $result",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = displayFontFamily,
                            color = colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 160.dp)
                                .testTag("ime_popup_result_text")
                        )
                    }

                    // Confirm button: 48.dp touch target wrapping a centered 38.dp glass accent circle
                    IconButton(
                        onClick = onConfirm,
                        interactionSource = confirmInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_ime_popup_confirm")
                    ) {
                        GlassSurface(
                            modifier = Modifier
                                .size(38.dp)
                                .pressScale(confirmInteraction),
                            shape = CircleShape,
                            customBgColor = confirmBgColor,
                            borderStroke = confirmBorder,
                            glassState = glassState
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.cd_btn_equals),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
