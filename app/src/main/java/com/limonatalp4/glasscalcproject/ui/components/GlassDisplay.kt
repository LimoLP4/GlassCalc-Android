package com.limonatalp4.glasscalcproject.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import com.limonatalp4.glasscalcproject.ui.theme.LocalPerformanceProfile
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import com.limonatalp4.glasscalcproject.ui.viewmodel.CalculatorDisplayState
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

private val ALLOWED_EXPRESSION_CHARS: Set<Char> = buildSet {
    addAll('0'..'9')
    // Erlaubte Operatoren, Klammern, Dezimaltrennzeichen & Parser-Symbole
    addAll(listOf('+', '-', '*', '/', '(', ')', '.', ',', '^', '%', '!', ';', '|', ' '))
    // Bestehende Taschenrechner-Operatoren & Konstanten
    addAll(listOf('−', '×', '÷', '⁄', '√', '²', '³', 'ⁿ', '∫', 'π'))
    // Buchstaben für mathematische Funktionen (sin, cos, tan, log, ln, sqrt, ...) & Variablen
    addAll('a'..'z')
    addAll('A'..'Z')
}

internal fun isAllowedCalculatorChar(ch: Char): Boolean = ch in ALLOWED_EXPRESSION_CHARS

internal fun filterCalculatorExpression(
    text: String,
    cursorPosition: Int
): Pair<String, Int> {
    val clampedCursor = cursorPosition.coerceIn(0, text.length)
    val sb = StringBuilder(text.length)
    var newCursor = 0
    text.forEachIndexed { index, ch ->
        if (isAllowedCalculatorChar(ch)) {
            sb.append(ch)
            if (index < clampedCursor) {
                newCursor++
            }
        }
    }
    return sb.toString() to newCursor
}

internal data class MathDisplayToken(
    val start: Int,
    val end: Int,
    val breakPriorityBefore: Int
)

private val BINARY_OP_CHARS = setOf('+', '−', '×', '÷', '*', '/', '⁄')
private val UNARY_PREFIX_PREV_CHARS = setOf('(', '^', ';', '+', '−', '-', '×', '÷', '*', '/', '⁄')
private val FUNCTION_NAMES = setOf(
    "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh",
    "sin", "cos", "tan", "abs", "ln", "log", "sqrt"
)

internal fun tokenizeMathExpression(expression: String): List<MathDisplayToken> {
    if (expression.isEmpty()) return emptyList()
    val tokens = ArrayList<MathDisplayToken>(expression.length / 2 + 1)
    var i = 0
    val n = expression.length

    fun isBinaryContext(pos: Int): Boolean {
        var j = pos - 1
        while (j >= 0 && expression[j] == ' ') j--
        if (j < 0) return false
        return expression[j] !in UNARY_PREFIX_PREV_CHARS
    }

    fun canBreakBeforeImplicitTerm(pos: Int): Boolean {
        var j = pos - 1
        while (j >= 0 && expression[j] == ' ') j--
        if (j < 0) return false
        val prev = expression[j]
        return prev.isDigit() || prev == ')' || prev == 'π' || prev == 'e' || prev == 'x' ||
            prev == '!' || prev == '%' || prev == '²' || prev == '³' || prev == 'ⁿ'
    }

    fun termBreakPriority(start: Int): Int {
        if (start <= 0) return 0
        val prev = expression[start - 1]
        if (prev == ';') return 3
        if (canBreakBeforeImplicitTerm(start) || prev in BINARY_OP_CHARS) return 2
        return 0
    }

    while (i < n) {
        val ch = expression[i]

        if (ch == ' ') {
            val spaceStart = i
            while (i < n && expression[i] == ' ') i++
            if (i < n) {
                val next = expression[i]
                if (expression.startsWith("mod", startIndex = i) &&
                    (i + 3 >= n || !expression[i + 3].isLetterOrDigit())
                ) {
                    val end = (i + 3 + if (i + 3 < n && expression[i + 3] == ' ') 1 else 0).coerceAtMost(n)
                    tokens.add(MathDisplayToken(spaceStart, end, breakPriorityBefore = if (spaceStart > 0) 3 else 0))
                    i = end
                    continue
                }
                if (next in BINARY_OP_CHARS || (next == '-' && isBinaryContext(i))) {
                    tokens.add(MathDisplayToken(spaceStart, i + 1, breakPriorityBefore = if (spaceStart > 0) 3 else 0))
                    i += 1
                    continue
                }
            }
            val afterSemicolon = spaceStart > 0 && expression[spaceStart - 1] == ';'
            tokens.add(
                MathDisplayToken(
                    spaceStart,
                    i,
                    breakPriorityBefore = if (afterSemicolon) 3 else if (spaceStart > 0) 2 else 0
                )
            )
            continue
        }

        if (ch.isDigit() || ch == '.' || ch == ',') {
            val start = i
            while (i < n && (expression[i].isDigit() || expression[i] == '.' || expression[i] == ',')) {
                i++
            }
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }

        if (expression.startsWith("d/dx", startIndex = i)) {
            val start = i
            i += 4
            if (i < n && expression[i] == '(') i++
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }
        if ((ch == '³' || ch == 'ⁿ') && i + 1 < n && expression[i + 1] == '√') {
            val start = i
            i += 2
            if (i < n && expression[i] == '(') i++
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }
        if (ch == '√' || ch == '∫') {
            val start = i
            i++
            if (i < n && expression[i] == '(') i++
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }

        if (ch.isLetter()) {
            val start = i
            while (i < n && expression[i].isLetter()) i++
            val word = expression.substring(start, i)
            if (word == "mod") {
                if (i < n && expression[i] == ' ') i++
                tokens.add(MathDisplayToken(start, i, breakPriorityBefore = if (start > 0) 3 else 0))
                continue
            }
            if (word in FUNCTION_NAMES || (i < n && expression[i] == '(')) {
                if (i < n && expression[i] == '(') i++
                tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
                continue
            }
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }

        if (ch in BINARY_OP_CHARS || ch == '-') {
            val start = i
            i++
            val isBinary = ch != '-' || isBinaryContext(start)
            if (!isBinary && i < n && (expression[i].isDigit() || expression[i] == '.' || expression[i] == ',')) {
                while (i < n && (expression[i].isDigit() || expression[i] == '.' || expression[i] == ',')) {
                    i++
                }
                tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            } else {
                val prio = when {
                    start == 0 -> 0
                    isBinary -> 3
                    expression[start - 1] == ';' -> 3
                    expression[start - 1] in BINARY_OP_CHARS -> 2
                    else -> 0
                }
                tokens.add(MathDisplayToken(start, i, breakPriorityBefore = prio))
            }
            continue
        }

        if (ch == ';') {
            tokens.add(MathDisplayToken(i, i + 1, breakPriorityBefore = 0))
            i++
            continue
        }

        if (ch == '(') {
            val start = i
            i++
            tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
            continue
        }

        if (ch == ')' || ch == '^' || ch == '!' || ch == '%' || ch == '²' || ch == '³' || ch == 'ⁿ' || ch == '|') {
            tokens.add(MathDisplayToken(i, i + 1, breakPriorityBefore = 0))
            i++
            continue
        }

        val start = i
        i++
        tokens.add(MathDisplayToken(start, i, breakPriorityBefore = termBreakPriority(start)))
    }

    return tokens
}

internal fun computeMathLineBreaks(
    expression: String,
    maxLineWidthPx: Float,
    measureWidthPx: (String) -> Float
): List<Int> {
    if (expression.length <= 1 || maxLineWidthPx <= 0f) return emptyList()
    if (measureWidthPx(expression) <= maxLineWidthPx) return emptyList()

    val tokens = tokenizeMathExpression(expression)
    if (tokens.isEmpty()) return emptyList()

    val breaks = ArrayList<Int>(4)
    var lineStart = 0
    var tokenIdx = 0
    var bestP3Break = -1
    var bestP3TokenIdx = -1
    var bestP2Break = -1
    var bestP2TokenIdx = -1

    while (tokenIdx < tokens.size) {
        val token = tokens[tokenIdx]
        if (token.end <= lineStart) {
            tokenIdx++
            continue
        }
        if (token.start > lineStart) {
            when (token.breakPriorityBefore) {
                3 -> {
                    bestP3Break = token.start
                    bestP3TokenIdx = tokenIdx
                }
                2 -> {
                    bestP2Break = token.start
                    bestP2TokenIdx = tokenIdx
                }
            }
        }

        val candidate = expression.substring(lineStart, token.end)
        if (measureWidthPx(candidate) <= maxLineWidthPx) {
            tokenIdx++
            continue
        }

        if (bestP3Break > lineStart) {
            breaks.add(bestP3Break)
            lineStart = bestP3Break
            tokenIdx = bestP3TokenIdx
        } else if (bestP2Break > lineStart) {
            breaks.add(bestP2Break)
            lineStart = bestP2Break
            tokenIdx = bestP2TokenIdx
        } else {
            var lo = lineStart + 1
            var hi = token.end - 1
            var fitEnd = lineStart + 1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (measureWidthPx(expression.substring(lineStart, mid)) <= maxLineWidthPx) {
                    fitEnd = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            if (fitEnd >= expression.length) break
            breaks.add(fitEnd)
            lineStart = fitEnd
            if (fitEnd >= token.end) {
                tokenIdx++
            }
        }

        bestP3Break = -1
        bestP3TokenIdx = -1
        bestP2Break = -1
        bestP2TokenIdx = -1
    }

    return breaks
}

internal fun buildMathExpressionVisualTransformation(
    expression: String,
    breakIndices: List<Int>
): VisualTransformation {
    if (breakIndices.isEmpty() || expression.isEmpty()) {
        return VisualTransformation.None
    }
    val validBreaks = breakIndices
        .asSequence()
        .filter { it in 1 until expression.length }
        .distinct()
        .sorted()
        .toList()
    if (validBreaks.isEmpty()) {
        return VisualTransformation.None
    }

    val transformedBuilder = StringBuilder(expression.length + validBreaks.size)
    var last = 0
    for (b in validBreaks) {
        transformedBuilder.append(expression, last, b)
        transformedBuilder.append('\n')
        last = b
    }
    transformedBuilder.append(expression, last, expression.length)
    val transformedString = transformedBuilder.toString()

    val offsetMapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
            val safe = offset.coerceIn(0, expression.length)
            var breaksBeforeOrAt = 0
            for (b in validBreaks) {
                if (b <= safe) breaksBeforeOrAt++ else break
            }
            return (safe + breaksBeforeOrAt).coerceIn(0, transformedString.length)
        }

        override fun transformedToOriginal(offset: Int): Int {
            val safe = offset.coerceIn(0, transformedString.length)
            var newlinesBefore = 0
            for (k in validBreaks.indices) {
                val newlinePos = validBreaks[k] + k
                if (safe > newlinePos) {
                    newlinesBefore++
                } else {
                    break
                }
            }
            return (safe - newlinesBefore).coerceIn(0, expression.length)
        }
    }

    return VisualTransformation { TransformedText(AnnotatedString(transformedString), offsetMapping) }
}

@Immutable
internal data class DisplayVisualColors(
    val surfaceBaseColor: Color,
    val topColor: Color,
    val bottomColor: Color,
    val effectiveBackground: Color,
    val sheenTopAlpha: Float,
    val sheenBottomAlpha: Float,
    val borderTopColor: Color,
    val borderMidColor: Color,
    val borderBottomColor: Color,
    val pillBgColor: Color,
    val keyboardActiveBgColor: Color,
    val pillBorderColor: Color,
    val keyboardActiveBorderColor: Color
)

internal fun resolveDisplayVisualColors(
    effectiveAccentColor: Color,
    primaryColor: Color,
    surfaceVariantColor: Color,
    screenBackgroundColor: Color,
    buttonBackgroundAlpha: Float,
    isDark: Boolean = screenBackgroundColor.luminance() < 0.45f,
    isTiefschwarz: Boolean = false,
    isMaterialYou: Boolean = false
): DisplayVisualColors {
    val accentBase = if (isMaterialYou) primaryColor else effectiveAccentColor
    val borderAccent = if (!isDark && accentBase.luminance() > 0.65f) {
        lerp(accentBase, Color.Black, 0.25f)
    } else if (isDark && accentBase.luminance() < 0.05f) {
        primaryColor
    } else {
        accentBase
    }

    val (bgTopColor, bgBottomColor) = when {
        isTiefschwarz -> Color.Black to Color.Black
        isMaterialYou && isDark -> {
            val monetGlassBase = lerp(surfaceVariantColor, primaryColor, 0.09f)
            monetGlassBase.copy(alpha = 0.34f) to monetGlassBase.copy(alpha = 0.20f)
        }
        isMaterialYou -> {
            val monetLightBase = lerp(lerp(surfaceVariantColor, Color.White, 0.38f), primaryColor, 0.05f)
            monetLightBase.copy(alpha = 0.58f) to monetLightBase.copy(alpha = 0.38f)
        }
        isDark -> {
            val darkGlassBase = lerp(surfaceVariantColor, accentBase, 0.08f)
            val topAlpha = (buttonBackgroundAlpha + 0.09f).coerceIn(0.19f, 0.30f)
            val bottomAlpha = (buttonBackgroundAlpha * 0.85f).coerceIn(0.10f, 0.18f)
            darkGlassBase.copy(alpha = topAlpha) to darkGlassBase.copy(alpha = bottomAlpha)
        }
        else -> {
            val lightGlassBase = lerp(Color.White, accentBase, 0.05f)
            val topAlpha = (buttonBackgroundAlpha * 0.78f + 0.04f).coerceIn(0.46f, 0.62f)
            val bottomAlpha = (buttonBackgroundAlpha * 0.50f + 0.02f).coerceIn(0.28f, 0.40f)
            lightGlassBase.copy(alpha = topAlpha) to lightGlassBase.copy(alpha = bottomAlpha)
        }
    }

    val surfaceBaseColor = if (isTiefschwarz) Color.Black else Color.Transparent
    val effectiveBackground = lerp(bgTopColor, bgBottomColor, 0.5f)
        .compositeOver(screenBackgroundColor)

    val (sheenTopAlpha, sheenBottomAlpha) = when {
        isTiefschwarz -> 0f to 0f
        isDark -> 0.065f to 0.02f
        else -> 0.18f to 0.06f
    }

    val topEdgeBase = if (isDark) Color.White else borderAccent
    val borderTopAlpha = if (isTiefschwarz) 0.28f else 0.34f
    val borderMidAlpha = when {
        isTiefschwarz -> 0.16f
        isDark -> 0.19f
        else -> 0.21f
    }
    val borderBottomAlpha = when {
        isTiefschwarz -> 0.09f
        isDark -> 0.10f
        else -> 0.14f
    }

    val pillAccentBase = if (isDark && accentBase.luminance() < 0.05f) primaryColor else accentBase
    val pillBgColor = when {
        isTiefschwarz -> pillAccentBase.copy(alpha = 0.10f)
        isDark -> lerp(surfaceVariantColor, pillAccentBase, 0.14f).copy(alpha = 0.32f)
        else -> lerp(Color.White, pillAccentBase, 0.08f).copy(alpha = 0.46f)
    }
    val keyboardActiveBgColor = primaryColor.copy(alpha = if (isDark) 0.24f else 0.18f)
    val pillBorderColor = borderAccent.copy(alpha = if (isDark) 0.22f else 0.24f)
    val keyboardActiveBorderColor = borderAccent.copy(alpha = 0.48f)

    return DisplayVisualColors(
        surfaceBaseColor = surfaceBaseColor,
        topColor = bgTopColor,
        bottomColor = bgBottomColor,
        effectiveBackground = effectiveBackground,
        sheenTopAlpha = sheenTopAlpha,
        sheenBottomAlpha = sheenBottomAlpha,
        borderTopColor = lerp(topEdgeBase, borderAccent, 0.45f).copy(alpha = borderTopAlpha),
        borderMidColor = borderAccent.copy(alpha = borderMidAlpha),
        borderBottomColor = borderAccent.copy(alpha = borderBottomAlpha),
        pillBgColor = pillBgColor,
        keyboardActiveBgColor = keyboardActiveBgColor,
        pillBorderColor = pillBorderColor,
        keyboardActiveBorderColor = keyboardActiveBorderColor
    )
}

/**
 * Isolated GlassDisplay collecting from a single atomic display StateFlow.
 * Displays cursor navigation for precise editing with robust crash protection.
 */
@Composable
fun GlassDisplay(
    displayStateFlow: StateFlow<CalculatorDisplayState>,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    modifier: Modifier = Modifier,
    onCursorPositionChanged: (Int) -> Unit = {},
    onExpressionChange: (String, Int) -> Unit = { _, newCursor -> onCursorPositionChanged(newCursor) },
    onEvaluate: () -> Unit = {},
    onToggleAngleMode: () -> Unit = {},
    isCompact: Boolean = false,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: LiquidGlassState? = null,
    isCalculatingFlow: StateFlow<Boolean>? = null
) {
    val state by displayStateFlow.collectAsState()
    val isCalculating = isCalculatingFlow?.collectAsState()?.value ?: false

    GlassDisplayContent(
        expression = state.expression,
        result = state.result,
        cursorPosition = state.cursorPosition,
        angleMode = angleMode,
        isScientificExpanded = isScientificExpanded,
        errorMessage = state.errorMessage,
        onCursorPositionChanged = onCursorPositionChanged,
        onExpressionChange = onExpressionChange,
        onEvaluate = onEvaluate,
        onToggleAngleMode = onToggleAngleMode,
        isCompact = isCompact,
        isPowerSaveMode = isPowerSaveMode,
        isLowPerformanceMode = isLowPerformanceMode,
        displayFontFamily = displayFontFamily,
        modifier = modifier,
        glassState = glassState,
        isCalculating = isCalculating,
        justCalculated = state.justCalculated
    )
}

/**
 * Isolated GlassDisplay collecting from StateFlows directly.
 * Displays cursor navigation for precise editing with robust crash protection.
 */
@Composable
fun GlassDisplay(
    expressionFlow: StateFlow<String>,
    resultFlow: StateFlow<String>,
    cursorPositionFlow: StateFlow<Int>,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    errorMessageFlow: StateFlow<String?>,
    modifier: Modifier = Modifier,
    onCursorPositionChanged: (Int) -> Unit = {},
    onExpressionChange: (String, Int) -> Unit = { _, newCursor -> onCursorPositionChanged(newCursor) },
    onEvaluate: () -> Unit = {},
    onToggleAngleMode: () -> Unit = {},
    isCompact: Boolean = false,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: LiquidGlassState? = null,
    isCalculatingFlow: StateFlow<Boolean>? = null
) {
    val expression by expressionFlow.collectAsState()
    val result by resultFlow.collectAsState()
    val cursorPosition by cursorPositionFlow.collectAsState()
    val errorMessage by errorMessageFlow.collectAsState()
    val isCalculating = isCalculatingFlow?.collectAsState()?.value ?: false

    GlassDisplayContent(
        expression = expression,
        result = result,
        cursorPosition = cursorPosition,
        angleMode = angleMode,
        isScientificExpanded = isScientificExpanded,
        errorMessage = errorMessage,
        onCursorPositionChanged = onCursorPositionChanged,
        onExpressionChange = onExpressionChange,
        onEvaluate = onEvaluate,
        onToggleAngleMode = onToggleAngleMode,
        isCompact = isCompact,
        isPowerSaveMode = isPowerSaveMode,
        isLowPerformanceMode = isLowPerformanceMode,
        displayFontFamily = displayFontFamily,
        modifier = modifier,
        glassState = glassState,
        isCalculating = isCalculating
    )
}

@Composable
fun GlassDisplay(
    expression: String,
    result: String,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    modifier: Modifier = Modifier,
    cursorPosition: Int = expression.length,
    errorMessage: String? = null,
    onCursorPositionChanged: (Int) -> Unit = {},
    onExpressionChange: (String, Int) -> Unit = { _, newCursor -> onCursorPositionChanged(newCursor) },
    onEvaluate: () -> Unit = {},
    onToggleAngleMode: () -> Unit = {},
    isCompact: Boolean = false,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: LiquidGlassState? = null,
    isCalculating: Boolean = false
) {
    GlassDisplayContent(
        expression = expression,
        result = result,
        cursorPosition = cursorPosition,
        angleMode = angleMode,
        isScientificExpanded = isScientificExpanded,
        errorMessage = errorMessage,
        onCursorPositionChanged = onCursorPositionChanged,
        onExpressionChange = onExpressionChange,
        onEvaluate = onEvaluate,
        onToggleAngleMode = onToggleAngleMode,
        isCompact = isCompact,
        isPowerSaveMode = isPowerSaveMode,
        isLowPerformanceMode = isLowPerformanceMode,
        displayFontFamily = displayFontFamily,
        modifier = modifier,
        glassState = glassState,
        isCalculating = isCalculating
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GlassDisplayContent(
    expression: String,
    result: String,
    cursorPosition: Int,
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onCursorPositionChanged: (Int) -> Unit = {},
    onExpressionChange: (String, Int) -> Unit = { _, newCursor -> onCursorPositionChanged(newCursor) },
    onEvaluate: () -> Unit = {},
    onToggleAngleMode: () -> Unit = {},
    isCompact: Boolean = false,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    displayFontFamily: FontFamily = FontFamily.Default,
    glassState: LiquidGlassState? = null,
    isCalculating: Boolean = false,
    justCalculated: Boolean = false
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glassProps = LocalGlassProperties.current
    val hapticFeedbackEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var isKeyboardActive by rememberSaveable { mutableStateOf(false) }
    val currentKeyboardActive by rememberUpdatedState(isKeyboardActive)
    var isTextFieldFocused by remember { mutableStateOf(false) }
    var keyboardRequestToken by remember { mutableIntStateOf(0) }
    var suppressImeTeardownUntilMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        try {
            focusRequester.requestFocus()
        } catch (_: Throwable) {
        }
        if (isKeyboardActive) {
            withFrameNanos { }
            keyboardController?.show()
        }
    }

    LaunchedEffect(expression, cursorPosition, isKeyboardActive) {
        if (!isTextFieldFocused && isKeyboardActive) {
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(keyboardRequestToken) {
        if (keyboardRequestToken > 0 && isKeyboardActive) {
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
            } catch (_: Throwable) {
            }
            keyboardController?.show()
        }
    }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isKeyboardOpen = isKeyboardActive || isImeVisible
    val currentKeyboardOpen by rememberUpdatedState(isKeyboardOpen)
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            wasImeVisible = true
        } else if (wasImeVisible) {
            wasImeVisible = false
            suppressImeTeardownUntilMs = android.os.SystemClock.uptimeMillis() + 300L
            isKeyboardActive = false
            focusManager.clearFocus()
        }
    }

    var isCopyFlashed by remember { mutableStateOf(false) }
    LaunchedEffect(isCopyFlashed) {
        if (isCopyFlashed) {
            delay(240)
            isCopyFlashed = false
        }
    }

    val copiedToastTemplate = stringResource(R.string.toast_copied, "__GLASSCALC_VAL__")
    val currentExpression by rememberUpdatedState(expression)
    val currentResult by rememberUpdatedState(result)
    val currentJustCalculated by rememberUpdatedState(justCalculated)
    val currentCursorPosition by rememberUpdatedState(cursorPosition)
    val currentOnExpressionChange by rememberUpdatedState(onExpressionChange)
    val currentOnCursorPositionChanged by rememberUpdatedState(onCursorPositionChanged)
    val currentOnEvaluate by rememberUpdatedState(onEvaluate)
    val currentOnToggleAngleMode by rememberUpdatedState(onToggleAngleMode)
    val currentHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)
    val currentHapticIntensity by rememberUpdatedState(hapticIntensity)

    val performCopy = remember(context, copiedToastTemplate) {
        {
            val exprSnap = currentExpression
            val resSnap = currentResult
            val textToCopy = if (currentJustCalculated && resSnap.isNotEmpty()) {
                resSnap
            } else if (resSnap.isNotEmpty() && resSnap != "0") {
                resSnap
            } else if (exprSnap.isNotEmpty()) {
                exprSnap
            } else {
                resSnap
            }
            if (textToCopy.isNotEmpty()) {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        val clip = ClipData.newPlainText("GlassCalc", textToCopy)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, copiedToastTemplate.replace("__GLASSCALC_VAL__", textToCopy), Toast.LENGTH_SHORT).show()
                        isCopyFlashed = true
                    }
                } catch (_: Exception) {
                    // Ignore silent failures for clipboard in release
                }
            }
        }
    }

    // Stabile, gecachte Layout- und Stilwerte ohne Layout-Thrashing durch animateContentSize
    val displayShape = remember(isCompact) {
        if (isCompact) RoundedCornerShape(28.dp) else RoundedCornerShape(36.dp)
    }
    val paddingStart = if (isCompact) 16.dp else 18.dp
    val paddingEnd = if (isCompact) 14.dp else 18.dp
    val paddingTop = if (isCompact) 8.dp else 10.dp
    val paddingBottom = if (isCompact) 6.dp else 10.dp

    val colorScheme = MaterialTheme.colorScheme
    val flashColor = colorScheme.primary
    val exprColor by animateColorAsState(
        targetValue = if (expression.isEmpty()) {
            colorScheme.primary.copy(alpha = 0.45f)
        } else {
            colorScheme.primary
        },
        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
        label = "display_expr_color"
    )
    val resultColor = MaterialTheme.colorScheme.primary
    val displayVisuals = remember(
        glassProps.effectiveAccentColor,
        colorScheme.primary,
        colorScheme.surfaceVariant,
        colorScheme.background,
        glassProps.buttonBackgroundAlpha,
        glassProps.isDark,
        glassProps.isTiefschwarz,
        glassProps.isMaterialYou
    ) {
        resolveDisplayVisualColors(
            effectiveAccentColor = glassProps.effectiveAccentColor,
            primaryColor = colorScheme.primary,
            surfaceVariantColor = colorScheme.surfaceVariant,
            screenBackgroundColor = colorScheme.background,
            buttonBackgroundAlpha = glassProps.buttonBackgroundAlpha,
            isDark = glassProps.isDark,
            isTiefschwarz = glassProps.isTiefschwarz,
            isMaterialYou = glassProps.isMaterialYou
        )
    }
    val displayBorder = remember(
        displayVisuals.borderTopColor,
        displayVisuals.borderMidColor,
        displayVisuals.borderBottomColor
    ) {
        BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    displayVisuals.borderTopColor,
                    displayVisuals.borderMidColor,
                    displayVisuals.borderBottomColor
                )
            )
        )
    }
    val displayBgBrush = remember(displayVisuals.topColor, displayVisuals.bottomColor) {
        Brush.verticalGradient(listOf(displayVisuals.topColor, displayVisuals.bottomColor))
    }
    val displaySheenBrush = remember(
        displayVisuals.sheenTopAlpha,
        displayVisuals.sheenBottomAlpha,
        glassProps.effectiveAccentColor
    ) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = displayVisuals.sheenTopAlpha),
                Color.Transparent,
                lerp(Color.White, glassProps.effectiveAccentColor, 0.35f)
                    .copy(alpha = displayVisuals.sheenBottomAlpha)
            )
        )
    }

    val onToggleKeyboard = remember<() -> Unit>(focusManager, keyboardController, focusRequester) {
        {
            HapticUtil.performAppHaptic(
                context = context,
                view = view,
                enabled = currentHapticEnabled,
                intensityLevel = currentHapticIntensity
            )
            if (currentKeyboardOpen) {
                suppressImeTeardownUntilMs = android.os.SystemClock.uptimeMillis() + 300L
                isKeyboardActive = false
                keyboardController?.hide()
                focusManager.clearFocus()
            } else {
                suppressImeTeardownUntilMs = 0L
                isKeyboardActive = true
                try {
                    focusRequester.requestFocus()
                } catch (_: Throwable) {
                }
                keyboardController?.show()
                keyboardRequestToken++
            }
        }
    }
    val onCopyClick = remember(context, view, performCopy) {
        {
            HapticUtil.performAppHaptic(
                context = context,
                view = view,
                enabled = currentHapticEnabled,
                intensityLevel = currentHapticIntensity
            )
            performCopy()
        }
    }
    val onAngleModeClick = remember(context, view) {
        {
            HapticUtil.performAppHaptic(
                context = context,
                view = view,
                enabled = currentHapticEnabled,
                intensityLevel = currentHapticIntensity
            )
            currentOnToggleAngleMode()
        }
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { })
            }
            .testTag("calculator_display"),
        glassState = glassState,
        shape = displayShape,
        borderStroke = displayBorder,
        customBgColor = displayVisuals.surfaceBaseColor,
        enableSpecularOverlay = false
    ) {
        if (!glassProps.isTiefschwarz) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(displayBgBrush, displayShape)
            )
            if (displayVisuals.sheenTopAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(displaySheenBrush, displayShape)
                )
            }
        }

        val isIdleForShimmer = (expression.isEmpty() || !isTextFieldFocused) &&
            !isPowerSaveMode &&
            !isLowPerformanceMode
        DisplayIdleShimmerOverlay(
            isIdle = isIdleForShimmer,
            isDark = glassProps.isDark,
            isTiefschwarz = glassProps.isTiefschwarz,
            primaryColor = colorScheme.primary,
            shape = displayShape,
            modifier = Modifier.matchParentSize()
        )

        DisplayFlashOverlay(
            isFlashed = isCopyFlashed,
            flashColor = flashColor,
            shape = displayShape,
            modifier = Modifier.matchParentSize()
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val hasBoundedHeight = maxHeight < androidx.compose.ui.unit.Dp.Infinity && maxHeight > 90.dp
            val isUltraCompactDisplayHeight = maxHeight < 112.dp
            val effectivePaddingTop = if (isUltraCompactDisplayHeight) 4.dp else paddingTop
            val effectivePaddingBottom = if (isUltraCompactDisplayHeight) 4.dp else paddingBottom
            val dynamicHeightScale = if (hasBoundedHeight && !isLowPerformanceMode) {
                (maxHeight.value / 135f).coerceIn(if (isCompact) 0.85f else 1.0f, 1.28f)
            } else {
                1.0f
            }
            val dynamicWidthScale = if (!isLowPerformanceMode && maxWidth < 280.dp) {
                (maxWidth.value / 280f).coerceIn(0.76f, 1.0f)
            } else {
                1.0f
            }
            val effectiveTypographyScale = if (isLowPerformanceMode) {
                1.0f
            } else {
                minOf(dynamicHeightScale, dynamicWidthScale * 1.15f).coerceIn(0.76f, 1.28f)
            }
            val isCompactStatusBar = isCompact || maxWidth < 260.dp

            val resultEstimatedHeight = if (isCompact && effectiveTypographyScale <= 1.0f) {
                with(density) { (28f * effectiveTypographyScale).coerceIn(24f, 30f).sp.toDp() } * 1.18f
            } else {
                with(density) { (40f * effectiveTypographyScale).coerceIn(28f, 50f).sp.toDp() } * 1.18f
            }
            val exprSpacingDp = if (isUltraCompactDisplayHeight) {
                2.dp
            } else {
                (4.dp * effectiveTypographyScale).coerceIn(3.dp, 8.dp)
            }
            val maxAvailableExprHeight = if (hasBoundedHeight) {
                (maxHeight - effectivePaddingTop - effectivePaddingBottom - 32.dp - resultEstimatedHeight - exprSpacingDp - 6.dp)
                    .coerceAtLeast(if (isCompact) 24.dp else 32.dp)
            } else {
                Dp.Unspecified
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (hasBoundedHeight) Modifier.fillMaxHeight() else Modifier.wrapContentHeight())
                    .padding(
                        start = paddingStart,
                        end = paddingEnd,
                        top = effectivePaddingTop,
                        bottom = effectivePaddingBottom
                    ),
                verticalArrangement = if (hasBoundedHeight) {
                    Arrangement.Top
                } else {
                    Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)
                }
            ) {
                DisplayStatusBar(
                    angleMode = angleMode,
                    isScientificExpanded = isScientificExpanded,
                    isCalculating = isCalculating,
                    errorMessage = errorMessage,
                    isKeyboardOpen = isKeyboardOpen,
                    isCompact = isCompactStatusBar,
                    displayVisuals = displayVisuals,
                    glassState = glassState,
                    onToggleAngleMode = onAngleModeClick,
                    onToggleKeyboard = onToggleKeyboard,
                    onCopyClick = onCopyClick
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (hasBoundedHeight) Modifier.weight(1f) else Modifier.wrapContentHeight()),
                    verticalArrangement = if (hasBoundedHeight) {
                        Arrangement.spacedBy(
                            exprSpacingDp,
                            Alignment.Bottom
                        )
                    } else {
                        Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)
                    }
                ) {
                    DisplayExpressionField(
                        expression = expression,
                        cursorPosition = cursorPosition,
                        isCompact = isCompact,
                        exprColor = exprColor,
                        placeholderColor = colorScheme.primary.copy(alpha = 0.45f),
                        accentCursorColor = colorScheme.primary,
                        focusRequester = focusRequester,
                        isKeyboardActiveProvider = { currentKeyboardActive },
                        canAcceptDirectInputProvider = {
                            shouldAcceptDisplayTextEdit(
                                isKeyboardOpen = currentKeyboardOpen,
                                isTextFieldFocused = isTextFieldFocused,
                                nowUptimeMs = android.os.SystemClock.uptimeMillis(),
                                suppressTeardownUntilMs = suppressImeTeardownUntilMs
                            )
                        },
                        isTextFieldFocused = isTextFieldFocused,
                        onFocusChanged = { focused ->
                            val hadFocus = isTextFieldFocused
                            isTextFieldFocused = focused
                            if (hadFocus && !focused) {
                                isKeyboardActive = false
                            }
                        },
                        onExpressionChange = { text, cursor -> currentOnExpressionChange(text, cursor) },
                        onCursorPositionChanged = { cursor -> currentOnCursorPositionChanged(cursor) },
                        onDoneEvaluate = {
                            suppressImeTeardownUntilMs = android.os.SystemClock.uptimeMillis() + 300L
                            isKeyboardActive = false
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            currentOnEvaluate()
                        },
                        heightScale = effectiveTypographyScale,
                        maxAvailableHeight = maxAvailableExprHeight
                    )

                    DisplayResultText(
                        result = result,
                        isCompact = isCompact,
                        resultColor = resultColor,
                        displayFontFamily = displayFontFamily,
                        isPowerSaveMode = isPowerSaveMode,
                        isLowPerformanceMode = isLowPerformanceMode,
                        heightScale = effectiveTypographyScale
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayFlashOverlay(
    isFlashed: Boolean,
    flashColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val flashAlphaState = animateFloatAsState(
        targetValue = if (isFlashed) 0.35f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "display_copy_flash"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = flashAlphaState.value
            }
            .background(color = flashColor, shape = shape)
    )
}

@Composable
private fun DisplayIdleShimmerOverlay(
    isIdle: Boolean,
    isDark: Boolean,
    isTiefschwarz: Boolean,
    primaryColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (isIdle) 1f else 0f,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "display_idle_shimmer_visibility"
    )
    if (visibilityAlpha <= 0.005f) return

    val infiniteTransition = rememberInfiniteTransition(label = "display_idle_shimmer_transition")
    val shimmerProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 5600
                0f at 0 using CubicBezierEasing(0.35f, 0.0f, 0.25f, 1.0f)
                1f at 3000
                1f at 5600
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "display_idle_shimmer_progress"
    )

    val outerHighlightColor = remember(isDark, isTiefschwarz) {
        val alpha = when {
            isTiefschwarz -> 0.012f
            isDark -> 0.020f
            else -> 0.032f
        }
        Color.White.copy(alpha = alpha)
    }
    val softHighlightColor = remember(isDark, isTiefschwarz) {
        val alpha = when {
            isTiefschwarz -> 0.028f
            isDark -> 0.045f
            else -> 0.072f
        }
        Color.White.copy(alpha = alpha)
    }
    val peakHighlightColor = remember(isDark, isTiefschwarz, primaryColor) {
        val alpha = when {
            isTiefschwarz -> 0.048f
            isDark -> 0.072f
            else -> 0.105f
        }
        primaryColor.copy(alpha = alpha)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .graphicsLayer { alpha = visibilityAlpha }
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) {
                    return@drawWithCache onDrawBehind { }
                }

                // Exact perpendicular projection of the diagonal gradient so all 4 corners remain
                // strictly outside the visible band at progress 0f and 1f on any aspect ratio.
                val bandWidth = (w * 0.56f).coerceAtLeast(h * 0.90f)
                val slantPad = (h * h) / bandWidth
                val safetyMargin = 4f
                val offLeftStartX = -bandWidth - slantPad - safetyMargin
                val offRightStartX = w + slantPad + safetyMargin
                val travel = offRightStartX - offLeftStartX

                val transparentArgb = Color.Transparent.toArgb()
                val colors = intArrayOf(
                    transparentArgb,
                    outerHighlightColor.toArgb(),
                    softHighlightColor.toArgb(),
                    peakHighlightColor.toArgb(),
                    softHighlightColor.toArgb(),
                    outerHighlightColor.toArgb(),
                    transparentArgb
                )
                val positions = floatArrayOf(0.0f, 0.18f, 0.36f, 0.50f, 0.64f, 0.82f, 1.0f)

                val shimmerShader = LinearGradient(
                    0f,
                    0f,
                    bandWidth,
                    h,
                    colors,
                    positions,
                    Shader.TileMode.CLAMP
                )
                val translateMatrix = Matrix()
                val shimmerBrush = object : ShaderBrush() {
                    override fun createShader(size: Size): Shader = shimmerShader
                }

                onDrawBehind {
                    val progress = shimmerProgressState.value.coerceIn(0f, 1f)
                    if (progress <= 0f || progress >= 1f) return@onDrawBehind
                    translateMatrix.setTranslate(offLeftStartX + travel * progress, 0f)
                    shimmerShader.setLocalMatrix(translateMatrix)
                    drawRect(brush = shimmerBrush)
                }
            }
    )
}

@Composable
private fun DisplayStatusBar(
    angleMode: AngleMode,
    isScientificExpanded: Boolean,
    isCalculating: Boolean,
    errorMessage: String?,
    isKeyboardOpen: Boolean,
    isCompact: Boolean,
    displayVisuals: DisplayVisualColors,
    glassState: LiquidGlassState?,
    onToggleAngleMode: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onCopyClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillShape = GlassDialogDefaults.UnifiedPillShape
    val badgeFontSize = if (isCompact) 10.sp else 11.sp
    val errorFontSize = if (isCompact) 11.sp else 12.sp

    val angleBadgeStyle = remember(badgeFontSize, colorScheme.primary) {
        TextStyle(
            fontSize = badgeFontSize,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary,
            fontFamily = FontFamily.Monospace
        )
    }
    val sciBadgeStyle = remember(badgeFontSize, colorScheme.tertiary) {
        TextStyle(
            fontSize = badgeFontSize,
            fontWeight = FontWeight.Bold,
            color = colorScheme.tertiary,
            fontFamily = FontFamily.Monospace
        )
    }

    val pillBorder = remember(displayVisuals.pillBorderColor) {
        BorderStroke(width = 0.75.dp, color = displayVisuals.pillBorderColor)
    }
    val keyboardBtnBgColor = if (isKeyboardOpen) {
        displayVisuals.keyboardActiveBgColor
    } else {
        displayVisuals.pillBgColor
    }
    val keyboardBtnBorder = remember(
        isKeyboardOpen,
        displayVisuals.keyboardActiveBorderColor,
        pillBorder
    ) {
        if (isKeyboardOpen) {
            BorderStroke(width = 0.75.dp, color = displayVisuals.keyboardActiveBorderColor)
        } else {
            pillBorder
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val angleBtnInteraction = remember { MutableInteractionSource() }
            val angleToggleCd = stringResource(R.string.cd_toggle_angle_mode, angleMode.name)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = angleBtnInteraction,
                        indication = ripple(bounded = true),
                        role = Role.Button,
                        onClick = onToggleAngleMode
                    )
                    .semantics { contentDescription = angleToggleCd }
                    .testTag("btn_toggle_angle_mode")
            ) {
                GlassSurface(
                    shape = CircleShape,
                    customBgColor = displayVisuals.pillBgColor,
                    borderStroke = pillBorder,
                    glassState = glassState,
                    enableBorderGlow = false,
                    enableSpecularOverlay = false,
                    modifier = Modifier
                        .size(width = if (isCompact) 46.dp else 52.dp, height = 32.dp)
                        .pressScale(angleBtnInteraction)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = angleMode.name,
                            transitionSpec = {
                                (fadeIn(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(durationMillis = 130, easing = FastOutSlowInEasing)) { it / 3 })
                                    .togetherWith(
                                        fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)) +
                                            slideOutVertically(tween(durationMillis = 90, easing = FastOutLinearInEasing)) { -it / 3 }
                                    )
                                    .using(SizeTransform(clip = false) { _, _ -> snap() })
                            },
                            label = "angle_mode_badge"
                        ) { modeName ->
                            Text(
                                text = modeName,
                                style = angleBadgeStyle,
                                modifier = Modifier.testTag("badge_angle_mode")
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isScientificExpanded,
                enter = fadeIn(tween(durationMillis = 140, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(durationMillis = 100, easing = FastOutLinearInEasing)) +
                    scaleOut(targetScale = 0.92f, animationSpec = tween(durationMillis = 100, easing = FastOutLinearInEasing))
            ) {
                val sciBadgeCd = stringResource(R.string.cd_badge_scientific)
                Text(
                    text = "SCI",
                    style = sciBadgeStyle,
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .semantics { contentDescription = sciBadgeCd }
                )
            }

            AnimatedVisibility(
                visible = isCalculating,
                enter = fadeIn(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)) +
                    scaleOut(targetScale = 0.88f, animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing))
            ) {
                val calculatingCd = stringResource(R.string.cd_calculating)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(14.dp)
                        .semantics { contentDescription = calculatingCd }
                        .testTag("display_calculating_indicator"),
                    strokeWidth = 1.8.dp,
                    color = colorScheme.primary
                )
            }
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = errorMessage != null,
                modifier = Modifier.weight(1f, fill = false),
                enter = fadeIn(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)) +
                    scaleOut(targetScale = 0.94f, animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing))
            ) {
                val safeErr = errorMessage ?: ""
                val errorCd = if (safeErr.isNotEmpty()) stringResource(R.string.cd_display_error, safeErr) else ""
                Text(
                    text = safeErr,
                    fontSize = errorFontSize,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.error,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .semantics {
                            if (errorCd.isNotEmpty()) {
                                contentDescription = errorCd
                            }
                        }
                        .testTag("display_error_message")
                )
            }

            val keyboardBtnInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onToggleKeyboard,
                interactionSource = keyboardBtnInteraction,
                modifier = Modifier.testTag("btn_open_keyboard")
            ) {
                GlassSurface(
                    shape = pillShape,
                    customBgColor = keyboardBtnBgColor,
                    borderStroke = keyboardBtnBorder,
                    glassState = glassState,
                    enableBorderGlow = false,
                    enableSpecularOverlay = false,
                    modifier = Modifier
                        .size(32.dp)
                        .pressScale(keyboardBtnInteraction)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = stringResource(R.string.btn_open_keyboard),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            val copyBtnInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onCopyClick,
                interactionSource = copyBtnInteraction,
                modifier = Modifier.testTag("btn_copy_clipboard")
            ) {
                GlassSurface(
                    shape = pillShape,
                    customBgColor = displayVisuals.pillBgColor,
                    borderStroke = pillBorder,
                    glassState = glassState,
                    enableBorderGlow = false,
                    enableSpecularOverlay = false,
                    modifier = Modifier
                        .size(32.dp)
                        .pressScale(copyBtnInteraction)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.btn_copy_clipboard),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun shouldAcceptDisplayTextEdit(
    isKeyboardOpen: Boolean,
    isTextFieldFocused: Boolean,
    nowUptimeMs: Long,
    suppressTeardownUntilMs: Long
): Boolean = isKeyboardOpen || (isTextFieldFocused && nowUptimeMs >= suppressTeardownUntilMs)

internal data class DisplaySelectionOverride(
    val text: String,
    val pendingPrevCursor: Int?,
    val targetCursor: Int,
    val range: TextRange
)

internal fun resolveEffectiveDisplaySelection(
    override: DisplaySelectionOverride?,
    expression: String,
    cursorPosition: Int
): TextRange {
    val safeSelection = cursorPosition.coerceIn(0, expression.length)
    if (override != null &&
        override.text == expression &&
        (safeSelection == override.targetCursor ||
            (override.pendingPrevCursor != null && safeSelection == override.pendingPrevCursor))
    ) {
        return TextRange(
            override.range.start.coerceIn(0, expression.length),
            override.range.end.coerceIn(0, expression.length)
        )
    }
    return TextRange(safeSelection)
}

internal fun reconcileDisplaySelectionOverride(
    override: DisplaySelectionOverride?,
    expression: String,
    cursorPosition: Int
): DisplaySelectionOverride? {
    if (override == null || override.text != expression) return null
    val safeSelection = cursorPosition.coerceIn(0, expression.length)
    return when {
        safeSelection == override.targetCursor ->
            if (override.pendingPrevCursor != null) override.copy(pendingPrevCursor = null) else override
        override.pendingPrevCursor != null && safeSelection == override.pendingPrevCursor ->
            override
        else -> null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DisplayExpressionField(
    expression: String,
    cursorPosition: Int,
    isCompact: Boolean,
    exprColor: Color,
    placeholderColor: Color,
    accentCursorColor: Color,
    focusRequester: FocusRequester,
    isKeyboardActiveProvider: () -> Boolean,
    canAcceptDirectInputProvider: () -> Boolean,
    isTextFieldFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onExpressionChange: (String, Int) -> Unit,
    onCursorPositionChanged: (Int) -> Unit,
    onDoneEvaluate: () -> Unit,
    heightScale: Float = 1.0f,
    maxAvailableHeight: Dp = Dp.Unspecified
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val scrollState = rememberScrollState()

    val exprTopPadding = if (isCompact) 0.dp else 2.dp
    val exprMinHeight = if (isCompact) 22.dp else 28.dp
    val exprFontSize = remember(isCompact, heightScale) {
        if (isCompact && heightScale <= 1.0f) {
            (18f * heightScale).coerceIn(16f, 19f).sp
        } else {
            (20f * heightScale).coerceIn(17f, 23f).sp
        }
    }
    val exprLineHeight = remember(exprFontSize) { exprFontSize * 1.24f }
    val twoLineTargetHeight = with(density) { (exprLineHeight * 2).toDp() } + 4.dp
    val maxViewportHeight = if (maxAvailableHeight != Dp.Unspecified) {
        minOf(twoLineTargetHeight, maxAvailableHeight).coerceAtLeast(exprMinHeight)
    } else {
        twoLineTargetHeight.coerceAtLeast(exprMinHeight)
    }

    val exprTextStyle = remember(exprFontSize, exprLineHeight, exprColor) {
        TextStyle(
            fontSize = exprFontSize,
            lineHeight = exprLineHeight,
            fontWeight = FontWeight.Normal,
            color = exprColor,
            textAlign = TextAlign.End,
            textDirection = TextDirection.Ltr,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }
    val placeholderTextStyle = remember(exprFontSize, exprLineHeight, placeholderColor) {
        TextStyle(
            fontSize = exprFontSize,
            lineHeight = exprLineHeight,
            fontWeight = FontWeight.Normal,
            color = placeholderColor,
            textAlign = TextAlign.End,
            textDirection = TextDirection.Ltr,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }
    val cursorBrush = remember(accentCursorColor) { SolidColor(accentCursorColor) }

    val keyboardOptions = remember {
        KeyboardOptions(
            keyboardType = KeyboardType.Ascii,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done
        )
    }

    val currentExpression by rememberUpdatedState(expression)
    val currentCursorPosition by rememberUpdatedState(cursorPosition)
    val currentOnExpressionChange by rememberUpdatedState(onExpressionChange)
    val currentOnCursorPositionChanged by rememberUpdatedState(onCursorPositionChanged)
    val currentOnDoneEvaluate by rememberUpdatedState(onDoneEvaluate)
    val currentOnFocusChanged by rememberUpdatedState(onFocusChanged)

    val keyboardActions = remember {
        KeyboardActions(
            onDone = { currentOnDoneEvaluate() }
        )
    }
    var selectionOverride by remember { mutableStateOf<DisplaySelectionOverride?>(null) }
    val onTextValueChange = remember {
        { newValue: TextFieldValue ->
            val (filteredText, filteredCursor) = filterCalculatorExpression(
                text = newValue.text,
                cursorPosition = newValue.selection.start
            )
            if (!canAcceptDirectInputProvider()) {
                selectionOverride = null
                // Während des Soft-IME-Teardowns dürfen veraltete TextField-Callbacks den Keypad-Input nicht überschreiben
                if (filteredText == currentExpression && filteredCursor != currentCursorPosition) {
                    currentOnCursorPositionChanged(filteredCursor)
                }
                return@remember
            }
            if (filteredText != currentExpression) {
                selectionOverride = null
                currentOnExpressionChange(filteredText, filteredCursor)
            } else if (!newValue.selection.collapsed) {
                val start = newValue.selection.start.coerceIn(0, filteredText.length)
                val end = newValue.selection.end.coerceIn(0, filteredText.length)
                val prevCursor = currentCursorPosition.coerceIn(0, filteredText.length)
                selectionOverride = DisplaySelectionOverride(
                    text = filteredText,
                    pendingPrevCursor = prevCursor.takeIf { it != start },
                    targetCursor = start,
                    range = TextRange(start, end)
                )
                if (start != currentCursorPosition) {
                    currentOnCursorPositionChanged(start)
                }
            } else {
                selectionOverride = null
                if (filteredCursor != currentCursorPosition) {
                    currentOnCursorPositionChanged(filteredCursor)
                }
            }
        }
    }

    val effectiveSelection = resolveEffectiveDisplaySelection(
        override = selectionOverride,
        expression = expression,
        cursorPosition = cursorPosition
    )
    SideEffect {
        val reconciled = reconcileDisplaySelectionOverride(
            override = selectionOverride,
            expression = expression,
            cursorPosition = cursorPosition
        )
        if (reconciled != selectionOverride) {
            selectionOverride = reconciled
        }
    }
    val textFieldValue = remember(expression, effectiveSelection) {
        TextFieldValue(
            text = expression,
            selection = effectiveSelection
        )
    }

    val placeholderAlphaState = animateFloatAsState(
        targetValue = if (expression.isEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "display_placeholder_alpha"
    )

    val expressionCd = if (expression.isEmpty()) {
        stringResource(R.string.cd_display_expression_empty)
    } else {
        stringResource(R.string.cd_display_expression, expression)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = exprTopPadding)
        ) {
        val fieldWidthPx = with(density) { (maxWidth - 4.dp).coerceAtLeast(1.dp).toPx() }
        val lineBreaks = remember(expression, fieldWidthPx, exprTextStyle, textMeasurer) {
            computeMathLineBreaks(
                expression = expression,
                maxLineWidthPx = fieldWidthPx
            ) { slice ->
                textMeasurer.measure(
                    text = AnnotatedString(slice),
                    style = exprTextStyle,
                    maxLines = 1,
                    softWrap = false
                ).size.width.toFloat()
            }
        }
        val exprVisualTransformation = remember(expression, lineBreaks) {
            buildMathExpressionVisualTransformation(expression, lineBreaks)
        }
        val activeCursorOffset = effectiveSelection.end.coerceIn(0, expression.length)
        val transformedCursor = remember(activeCursorOffset, exprVisualTransformation) {
            var breaksBeforeOrAt = 0
            for (b in lineBreaks) {
                if (b <= activeCursorOffset) breaksBeforeOrAt++ else break
            }
            activeCursorOffset + breaksBeforeOrAt
        }
        val maxViewportPx = with(density) { maxViewportHeight.toPx() }

        LaunchedEffect(transformedCursor, expression, textLayoutResult, maxViewportPx) {
            val layout = textLayoutResult ?: return@LaunchedEffect
            if (expression.isEmpty()) {
                if (scrollState.value != 0) scrollState.scrollTo(0)
                return@LaunchedEffect
            }
            val safeTransformed = transformedCursor.coerceIn(0, layout.layoutInput.text.length)
            val rect = runCatching { layout.getCursorRect(safeTransformed) }.getOrNull() ?: return@LaunchedEffect
            val viewportH = maxViewportPx.coerceAtLeast(1f)
            val currentScroll = scrollState.value.toFloat()
            val targetScroll = when {
                rect.bottom > currentScroll + viewportH -> (rect.bottom - viewportH).roundToInt().coerceAtLeast(0)
                rect.top < currentScroll -> rect.top.roundToInt().coerceAtLeast(0)
                else -> null
            }
            if (targetScroll != null && targetScroll != scrollState.value) {
                scrollState.animateScrollTo(targetScroll)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = exprMinHeight, max = maxViewportHeight)
                .verticalScroll(scrollState)
        ) {
            InterceptPlatformTextInput(
                interceptor = { request, nextHandler ->
                    if (!isKeyboardActiveProvider()) {
                        snapshotFlow { isKeyboardActiveProvider() }.first { it }
                    }
                    nextHandler.startInputMethod(request)
                }
            ) {
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = onTextValueChange,
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    visualTransformation = exprVisualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    textStyle = exprTextStyle,
                    cursorBrush = cursorBrush,
                    onTextLayout = { textLayoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = exprMinHeight)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused) {
                                selectionOverride = null
                            }
                            currentOnFocusChanged(focusState.isFocused)
                        }
                        .semantics { contentDescription = expressionCd }
                        .testTag("display_expression_text"),
                    decorationBox = { innerTextField ->
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = exprMinHeight),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Text(
                                text = "0",
                                style = placeholderTextStyle,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .graphicsLayer {
                                        alpha = placeholderAlphaState.value
                                    }
                            )
                            innerTextField()
                            if (!isTextFieldFocused) {
                                val layout = textLayoutResult
                                val cursorWidthPx = with(density) { 2.dp.toPx() }
                                val maxWidthPx = with(density) { maxWidth.toPx() }
                                val cursorRect = if (expression.isEmpty() || layout == null) {
                                    null
                                } else {
                                    val safePos = transformedCursor.coerceIn(0, layout.layoutInput.text.length)
                                    runCatching { layout.getCursorRect(safePos) }.getOrNull()
                                }
                                val distanceFromRightPx = if (cursorRect != null && layout != null) {
                                    (layout.size.width - cursorRect.left)
                                        .coerceIn(0f, (maxWidthPx - cursorWidthPx).coerceAtLeast(0f))
                                        .roundToInt()
                                } else {
                                    0
                                }
                                val topOffsetPx = cursorRect?.top?.roundToInt()?.coerceAtLeast(0) ?: 0
                                val fallbackCursorHeight = cursorRect?.let {
                                    with(density) { it.height.toDp() }
                                }?.takeIf { it > 0.dp } ?: if (isCompact) 20.dp else 25.dp

                                BlinkingFallbackCursor(
                                    color = accentCursorColor,
                                    distanceFromRightPx = distanceFromRightPx,
                                    topOffsetPx = topOffsetPx,
                                    cursorHeight = fallbackCursorHeight,
                                    modifier = Modifier.align(if (cursorRect != null) Alignment.TopEnd else Alignment.CenterEnd)
                                )
                            }
                        }
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun BlinkingFallbackCursor(
    color: Color,
    distanceFromRightPx: Int,
    topOffsetPx: Int = 0,
    cursorHeight: Dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlphaState = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    Box(
        modifier = modifier
            .offset { IntOffset(x = -distanceFromRightPx, y = topOffsetPx) }
            .width(2.dp)
            .height(cursorHeight)
            .graphicsLayer {
                alpha = cursorAlphaState.value
            }
            .background(color = color)
    )
}

@Composable
private fun DisplayResultText(
    result: String,
    isCompact: Boolean,
    resultColor: Color = MaterialTheme.colorScheme.primary,
    displayFontFamily: FontFamily = FontFamily.Default,
    isPowerSaveMode: Boolean = false,
    isLowPerformanceMode: Boolean = false,
    heightScale: Float = 1.0f
) {
    val perfProfile = LocalPerformanceProfile.current
    val allowOdometer = perfProfile.allowOdometerResult && !isLowPerformanceMode && !isPowerSaveMode

    val resultTopPadding = if (isCompact) 0.dp else 2.dp
    val resultMinHeight = if (isCompact) 28.dp else 38.dp
    val resultFontSize = remember(isCompact, heightScale) {
        if (isCompact && heightScale <= 1.0f) {
            (28f * heightScale).coerceIn(24f, 30f).sp
        } else {
            (40f * heightScale).coerceIn(28f, 50f).sp
        }
    }
    val resultTextStyle = remember(resultFontSize, resultColor, displayFontFamily, allowOdometer) {
        TextStyle(
            fontSize = resultFontSize,
            fontWeight = FontWeight.Bold,
            color = resultColor,
            fontFamily = displayFontFamily,
            fontFeatureSettings = if (allowOdometer) "tnum" else null,
            textAlign = TextAlign.End,
            textDirection = TextDirection.Ltr,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(top = resultTopPadding)
                .heightIn(min = resultMinHeight),
            contentAlignment = Alignment.CenterEnd
        ) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val fitsSingleLine = remember(result, resultTextStyle, maxWidthPx, allowOdometer, textMeasurer, density.fontScale) {
            if (!allowOdometer || result.isEmpty() || result.length > 18 || maxWidthPx <= 0f) {
                false
            } else {
                val measured = textMeasurer.measure(
                    text = AnnotatedString(result),
                    style = resultTextStyle,
                    maxLines = 1
                )
                measured.size.width <= maxWidthPx
            }
        }

        if (allowOdometer && fitsSingleLine) {
            val resultCd = stringResource(R.string.cd_display_result, result)
            val digitSampleMetrics = remember(resultTextStyle, textMeasurer, density.fontScale) {
                textMeasurer.measure(AnnotatedString("0"), style = resultTextStyle, maxLines = 1)
            }
            val slotHeightPx = digitSampleMetrics.size.height.coerceAtLeast(1)
            val slotHeightDp = with(density) { slotHeightPx.toDp() }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                // Semantics & layout-preserving hidden Text node for TalkBack and testTag("display_result_text")
                Text(
                    text = result,
                    style = resultTextStyle.copy(color = Color.Transparent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = resultCd }
                        .testTag("display_result_text")
                )

                // Visual Odometer digit-rolling row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    result.forEachIndexed { index, ch ->
                        val slotFromRight = result.length - 1 - index
                        key(slotFromRight) {
                            OdometerCharacterSlot(
                                targetChar = ch,
                                style = resultTextStyle,
                                slotHeightPx = slotHeightPx,
                                slotHeightDp = slotHeightDp
                            )
                        }
                    }
                }
            }
        } else {
            // LOW_END / API < 31 / overflow: Gentle crossfade only (no digit rolling)
            AnimatedContent(
                targetState = result,
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                        .togetherWith(
                            fadeOut(animationSpec = tween(durationMillis = 100, easing = FastOutLinearInEasing))
                        )
                        .using(SizeTransform(clip = false) { _, _ -> snap() })
                },
                label = "result_text_anim",
                modifier = Modifier.fillMaxWidth()
            ) { targetResult ->
                val resultCd = stringResource(R.string.cd_display_result, targetResult)
                Text(
                    text = targetResult,
                    color = resultColor,
                    style = resultTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = resultCd }
                        .testTag("display_result_text")
                )
            }
        }
        }
    }
}

@Composable
private fun OdometerCharacterSlot(
    targetChar: Char,
    style: TextStyle,
    slotHeightPx: Int,
    slotHeightDp: Dp
) {
    var settledChar by remember { mutableStateOf(targetChar) }
    var drumChars by remember { mutableStateOf<List<Char>>(emptyList()) }
    var rollForward by remember { mutableStateOf(true) }
    val rollProgress = remember { Animatable(0f) }

    LaunchedEffect(targetChar) {
        val prev = settledChar
        if (prev == targetChar) {
            drumChars = emptyList()
            return@LaunchedEffect
        }
        if (prev.isDigit() && targetChar.isDigit()) {
            val oldDigit = prev - '0'
            val newDigit = targetChar - '0'
            val forwardSteps = (newDigit - oldDigit + 10) % 10
            val backwardSteps = (oldDigit - newDigit + 10) % 10
            val forward = forwardSteps <= backwardSteps
            rollForward = forward

            val stepsCount = if (forward) forwardSteps else backwardSteps
            val sequence = buildList(stepsCount + 1) {
                for (i in 0..stepsCount) {
                    val d = if (forward) (oldDigit + i) % 10 else (oldDigit - i + 10) % 10
                    add(('0'.code + d).toChar())
                }
            }
            drumChars = if (forward) sequence else sequence.reversed()
            try {
                rollProgress.snapTo(if (forward) 0f else stepsCount.toFloat())
                rollProgress.animateTo(
                    targetValue = if (forward) stepsCount.toFloat() else 0f,
                    animationSpec = tween(
                        durationMillis = (130 + stepsCount * 28).coerceAtMost(280),
                        easing = FastOutSlowInEasing
                    )
                )
                settledChar = targetChar
                drumChars = emptyList()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                settledChar = targetChar
                drumChars = emptyList()
                throw ce
            }
        } else {
            settledChar = targetChar
            drumChars = emptyList()
        }
    }

    val activeDrum = drumChars
    if (activeDrum.size > 1) {
        Box(
            modifier = Modifier
                .height(slotHeightDp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    translationY = -rollProgress.value * slotHeightPx.toFloat()
                }
            ) {
                activeDrum.forEach { drumChar ->
                    Text(
                        text = drumChar.toString(),
                        style = style,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    } else {
        AnimatedContent(
            targetState = targetChar,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(durationMillis = 130, easing = FastOutSlowInEasing)) { it / 2 })
                    .togetherWith(
                        fadeOut(tween(durationMillis = 90, easing = FastOutLinearInEasing)) +
                            slideOutVertically(tween(durationMillis = 90, easing = FastOutLinearInEasing)) { -it / 2 }
                    )
                    .using(SizeTransform(clip = false) { _, _ -> snap() })
            },
            label = "odometer_non_digit_slot"
        ) { ch ->
            Text(
                text = ch.toString(),
                style = style,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

