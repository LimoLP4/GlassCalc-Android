package com.limonatalp4.glasscalcproject.security

import android.content.Intent
import android.net.Uri
import java.util.Locale

sealed class ValidatedAssistantAction {
    data class Calculate(val expression: String) : ValidatedAssistantAction()
    data object OpenExchangeRate : ValidatedAssistantAction()
}

object AssistantQueryValidator {

    const val ACTION_ASSISTANT_CALCULATE = "actions.intent.CALCULATE"
    const val ACTION_ASSISTANT_EXCHANGE_RATE = "actions.intent.GET_EXCHANGE_RATE"

    const val EXTRA_QUERY = "query"
    const val EXTRA_CALCULATION_EXPRESSION = "calculationExpression"
    const val EXTRA_FROM_CURRENCY = "from_currency"
    const val EXTRA_TO_CURRENCY = "to_currency"

    private const val MAX_RAW_QUERY_LENGTH = 160
    private const val MAX_SANITIZED_EXPRESSION_LENGTH = 80

    private val FORBIDDEN_PATTERN = Regex(
        """\b(sum|prod|int|for|iff|while|eval|exec|script|system|runtime)\b""",
        RegexOption.IGNORE_CASE
    )

    private val DANGEROUS_CHARS = setOf(
        '<', '>', ';', '{', '}', '[', ']', '"', '\'', '\\', '$', '@', '#', '&', '|', ':'
    )

    private val ALLOWED_IDENTIFIERS = setOf(
        "sin", "cos", "tan",
        "asin", "acos", "atan",
        "sinh", "cosh", "tanh",
        "asinh", "acosh", "atanh",
        "ln", "log", "log10", "log2", "exp",
        "sqrt", "cbrt", "abs",
        "floor", "ceil", "round",
        "pi", "e"
    )

    private val ALLOWED_CHARS_REGEX = Regex(
        """^[0-9a-zA-Z.,+\-−×*÷/^%!()π√\s]+$"""
    )

    private val TOKEN_SCAN_REGEX = Regex(
        """(?:\d+(?:[.,]\d*)?|[.,]\d+)(?:[eE][+-]?\d+)?|([a-zA-Z_][a-zA-Z0-9_]*)"""
    )
    private val SPOKEN_ROOT_PREFIX_REGEX = Regex(
        """\b(?:quadratwurzel aus|wurzel aus|square root of|wurzel von|quadratwurzel von)\b"""
    )
    private val SINGLE_OPERAND_REGEX = Regex(
        """^\s*([+\-]?\s*(?:\d+(?:[.,]\d+)?(?:[eE][+-]?\d+)?|pi|π|e))(?![a-zA-Z0-9_])"""
    )
    private val FUNCTION_NAMES_PATTERN = ALLOWED_IDENTIFIERS
        .filter { it != "pi" && it != "e" }
        .sortedByDescending { it.length }
        .joinToString("|")
    private val SPACED_FUNCTION_PAREN_REGEX = Regex(
        """\b($FUNCTION_NAMES_PATTERN)\s+\("""
    )
    private val SPACED_FUNCTION_ARG_REGEX = Regex(
        """\b($FUNCTION_NAMES_PATTERN)\s+([+\-]\s*(?:\d+(?:[.,]\d+)?(?:[eE][+-]?\d+)?|pi|π|e)|(?:\d+(?:[.,]\d+)?(?:[eE][+-]?\d+)?|pi|π|e))(?![a-zA-Z0-9_])"""
    )
    private val OPERATOR_COLLAPSE_REGEX = Regex("""([+\-*/^])\s*([+\-*/^])""")
    private val TRIPLE_OPERATOR_REGEX = Regex("""[+\-*/^](?:\s*[+\-*/^]){2,}""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun parseAndValidateIntent(intent: Intent?): ValidatedAssistantAction? {
        if (intent == null) return null

        val action = intent.action?.trim().orEmpty()
        val data: Uri? = intent.data
        val host = data?.host?.lowercase(Locale.ROOT)
        val scheme = data?.scheme?.lowercase(Locale.ROOT)
        val isAssistantComponent = intent.component?.className?.endsWith("MainActivityAssistant") == true

        if (action == ACTION_ASSISTANT_EXCHANGE_RATE ||
            (scheme == "glasscalc" && host == "exchange_rate")
        ) {
            return ValidatedAssistantAction.OpenExchangeRate
        }

        val hasCurrencyExtras = safeHasExtra(intent, EXTRA_FROM_CURRENCY) ||
            safeHasExtra(intent, EXTRA_TO_CURRENCY)
        val rawQuery = extractRawQuery(intent, data)

        if (hasCurrencyExtras && rawQuery.isNullOrBlank()) {
            return ValidatedAssistantAction.OpenExchangeRate
        }

        if (isAssistantComponent && action == Intent.ACTION_VIEW && data == null && rawQuery.isNullOrBlank()) {
            return ValidatedAssistantAction.OpenExchangeRate
        }

        val isActionViewExtraQuery = action == Intent.ACTION_VIEW && data == null
        val isExplicitAssistantCalculate = action == ACTION_ASSISTANT_CALCULATE ||
            (scheme == "glasscalc" && host == "calculate") ||
            isActionViewExtraQuery

        if (!isExplicitAssistantCalculate || rawQuery.isNullOrBlank()) {
            return null
        }

        val lowerRaw = rawQuery.lowercase(Locale.ROOT)
        if (lowerRaw.contains("wechselkurs") || lowerRaw.contains("exchange rate") || lowerRaw.contains("währungsrechner")) {
            return ValidatedAssistantAction.OpenExchangeRate
        }

        val sanitized = validateAndSanitizeExpression(rawQuery) ?: return null
        return ValidatedAssistantAction.Calculate(sanitized)
    }

    fun clearAssistantIntentPayload(intent: Intent?) {
        if (intent == null) return
        val hasQueryExtra = safeHasExtra(intent, EXTRA_QUERY) ||
            safeHasExtra(intent, EXTRA_CALCULATION_EXPRESSION) ||
            safeHasExtra(intent, "expression") ||
            safeHasExtra(intent, "q") ||
            safeHasExtra(intent, "text") ||
            safeHasExtra(intent, EXTRA_FROM_CURRENCY) ||
            safeHasExtra(intent, EXTRA_TO_CURRENCY)
        if (intent.action == ACTION_ASSISTANT_CALCULATE ||
            intent.action == ACTION_ASSISTANT_EXCHANGE_RATE ||
            intent.data?.scheme.equals("glasscalc", ignoreCase = true) ||
            (intent.action == Intent.ACTION_VIEW && intent.data == null &&
                (hasQueryExtra || intent.component?.className?.endsWith("MainActivityAssistant") == true))
        ) {
            intent.action = Intent.ACTION_MAIN
            intent.data = null
        }
        safeRemoveExtra(intent, EXTRA_QUERY)
        safeRemoveExtra(intent, EXTRA_CALCULATION_EXPRESSION)
        safeRemoveExtra(intent, "expression")
        safeRemoveExtra(intent, "q")
        safeRemoveExtra(intent, "text")
        safeRemoveExtra(intent, EXTRA_FROM_CURRENCY)
        safeRemoveExtra(intent, EXTRA_TO_CURRENCY)
    }

    private fun safeHasExtra(intent: Intent, key: String): Boolean =
        runCatching { intent.hasExtra(key) }.getOrDefault(false)

    private fun safeRemoveExtra(intent: Intent, key: String) {
        try {
            intent.removeExtra(key)
        } catch (_: Throwable) {
        }
    }

    fun validateAndSanitizeExpression(rawQuery: String?): String? {
        if (rawQuery.isNullOrBlank()) return null
        val trimmed = rawQuery.trim()
        if (trimmed.length > MAX_RAW_QUERY_LENGTH) return null

        // Reject control characters and injection delimiters immediately
        for (ch in trimmed) {
            if (ch.code < 0x20 || ch.code == 0x7F || ch in DANGEROUS_CHARS) {
                return null
            }
        }

        // Reject forbidden evaluator / scripting identifiers before any normalization
        if (FORBIDDEN_PATTERN.containsMatchIn(trimmed)) {
            return null
        }

        var expr = trimmed.lowercase(Locale.ROOT)
            .replace("=", " ")
            .replace("?", " ")
            .trim()

        // Strip common conversational Assistant wrapper prefixes/suffixes safely
        val prefixes = listOf(
            "frag glasscalc was ist ",
            "frag glasscalc, was ist ",
            "frag glasscalc wie viel ist ",
            "frag glasscalc, wie viel ist ",
            "frag glasscalc wieviel ist ",
            "frag glasscalc was ",
            "frag glasscalc, was ",
            "frag glasscalc wie viel ",
            "frag glasscalc, wie viel ",
            "frag glasscalc wieviel ",
            "frag glasscalc ",
            "ask glasscalc what is ",
            "ask glasscalc ",
            "was ist ",
            "wie viel ist ",
            "wieviel ist ",
            "berechne ",
            "rechne ",
            "what is ",
            "calculate ",
            "compute ",
            "die ",
            "der ",
            "das ",
            "the "
        )
        var changed = true
        while (changed) {
            changed = false
            for (prefix in prefixes) {
                if (expr.startsWith(prefix)) {
                    expr = expr.removePrefix(prefix).trim()
                    changed = true
                }
            }
        }
        val suffixes = listOf(" ist", " equals", " bitte", " please")
        changed = true
        while (changed) {
            changed = false
            for (suffix in suffixes) {
                if (expr.endsWith(suffix)) {
                    expr = expr.removeSuffix(suffix).trim()
                    changed = true
                }
            }
        }

        if (expr.isEmpty()) return null

        // Normalize spoken math phrases to canonical operators
        expr = expr
            .replace(Regex("""\b(?:der zahl|die zahl)\b"""), " ")
            .replace(Regex("""\b(geteilt durch|divided by|durch|over)\b"""), "/")
            .replace(Regex("""\b(multipliziert mit|multiplied by|mal|times)\b"""), "*")
            .replace(Regex("""\b(plus|add|und)\b"""), "+")
            .replace(Regex("""\b(weniger|minus|subtract)\b"""), "-")
            .replace(Regex("""\b(to the power of|power|hoch)\b"""), "^")
            .replace(Regex("""\b(prozent|percent)\b"""), "%")
            .replace(Regex("""\b(klammer auf|open parenthesis)\b"""), "(")
            .replace(Regex("""\b(klammer zu|close parenthesis)\b"""), ")")
            .replace(Regex("""(\d)\s+komma\s+(\d)"""), "$1,$2")
            .replace(Regex("""(\d)\s+point\s+(\d)"""), "$1.$2")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .let { normalizeSpokenRoots(it) }
            .replace(Regex("""\b(quadratwurzel|wurzel|square root)\b"""), "sqrt")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .replace(SPACED_FUNCTION_PAREN_REGEX, "$1(")
            .replace(SPACED_FUNCTION_ARG_REGEX) { match ->
                "${match.groupValues[1]}(${match.groupValues[2].replace(" ", "")})"
            }

        // Validate identifiers before stripping spaces so words like "sin foo" or "si n 30" never merge accidentally
        if (!areIdentifiersAllowed(expr)) {
            return null
        }

        // Remove spaces around operators for clean calculator display formatting (e.g. "15 * 4" -> "15*4")
        val compact = expr.replace(" ", "")
        if (compact.isEmpty() || compact.length > MAX_SANITIZED_EXPRESSION_LENGTH) {
            return null
        }

        // Strict character whitelist
        if (!ALLOWED_CHARS_REGEX.matches(compact)) {
            return null
        }

        // Must contain at least one digit or mathematical constant
        val hasNumericContent = compact.any { it.isDigit() || it == 'π' } ||
            Regex("""\b(pi|e)\b""").containsMatchIn(compact)
        if (!hasNumericContent) {
            return null
        }

        // Validate every alphabetical identifier against ALLOWED_IDENTIFIERS after compaction as well
        if (!areIdentifiersAllowed(compact)) {
            return null
        }

        // Check balanced parentheses
        var parenDepth = 0
        for (ch in compact) {
            when (ch) {
                '(' -> parenDepth++
                ')' -> {
                    parenDepth--
                    if (parenDepth < 0) return null
                }
            }
        }
        if (parenDepth != 0 || compact.contains("()")) {
            return null
        }

        // Reject malformed trailing/leading binary operators or stacked operators (except unary +/- after '(' or start)
        if (compact.first() in setOf('*', '/', '^', '%', ')') ||
            compact.last() in setOf('+', '-', '*', '/', '^', '(')
        ) {
            return null
        }
        if (TRIPLE_OPERATOR_REGEX.containsMatchIn(compact)) {
            return null
        }
        if (OPERATOR_COLLAPSE_REGEX.containsMatchIn(compact)) {
            // Allow only clean unary +/- as the second operator (e.g. 5*-2); reject stacked *, /, ^, or 3+ ops
            val hasUnsafeDoubleOp = OPERATOR_COLLAPSE_REGEX.findAll(compact).any { match ->
                val second = match.groupValues[2]
                second != "-" && second != "+"
            }
            if (hasUnsafeDoubleOp) return null
        }

        // Convert to GlassCalc UI symbols (* -> ×, / -> ÷) while keeping valid math
        val uiFormatted = compact
            .replace('*', '×')
            .replace('/', '÷')

        return uiFormatted
    }

    private fun areIdentifiersAllowed(text: String): Boolean {
        return TOKEN_SCAN_REGEX.findAll(text).all { match ->
            val ident = match.groups[1]?.value ?: return@all true
            ident in ALLOWED_IDENTIFIERS
        }
    }

    private fun normalizeSpokenRoots(input: String): String {
        var current = input
        var searchStart = 0
        while (searchStart < current.length) {
            val match = SPOKEN_ROOT_PREFIX_REGEX.find(current, searchStart) ?: break
            var argStart = match.range.last + 1
            while (argStart < current.length && current[argStart].isWhitespace()) {
                argStart++
            }
            if (argStart < current.length && current[argStart] == '(') {
                var depth = 1
                var cursor = argStart + 1
                while (cursor < current.length && depth > 0) {
                    when (current[cursor]) {
                        '(' -> depth++
                        ')' -> depth--
                    }
                    cursor++
                }
                if (depth == 0) {
                    val inner = current.substring(argStart, cursor)
                    val replacement = "sqrt$inner"
                    current = current.substring(0, match.range.first) + replacement + current.substring(cursor)
                    searchStart = match.range.first + "sqrt(".length
                    continue
                }
            } else {
                val operandMatch = SINGLE_OPERAND_REGEX.find(current.substring(match.range.last + 1))
                if (operandMatch != null) {
                    val operand = operandMatch.groupValues[1].replace(" ", "")
                    val endIdx = match.range.last + 1 + operandMatch.range.last + 1
                    val replacement = "sqrt($operand)"
                    current = current.substring(0, match.range.first) + replacement + current.substring(endIdx)
                    searchStart = match.range.first + replacement.length
                    continue
                }
            }
            searchStart = match.range.last + 1
        }
        return current
    }

    private fun extractRawQuery(intent: Intent, data: Uri?): String? {
        val extrasOrder = listOf(
            EXTRA_QUERY,
            EXTRA_CALCULATION_EXPRESSION,
            "expression",
            "q",
            "text"
        )
        for (key in extrasOrder) {
            val value = runCatching { intent.getStringExtra(key)?.trim() }.getOrNull()
            if (!value.isNullOrEmpty()) return value
        }
        if (data != null && data.isHierarchical && data.scheme.equals("glasscalc", ignoreCase = true)) {
            for (param in listOf("query", "calculationExpression", "expression", "q")) {
                val value = runCatching { data.getQueryParameter(param)?.trim() }.getOrNull()
                if (!value.isNullOrEmpty()) return value
            }
        }
        return null
    }
}
