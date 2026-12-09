package com.omnicalc.ultra

import java.util.Locale
import kotlin.math.*

class ScientificEngine {
    var angleMode: String = "DEG" // DEG, RAD, GRAD
    var lastAns: Double = 0.0
    var memory: Double = 0.0
    var precision: Int = 8
    var scientificNotation: Boolean = true

    private fun toRadians(x: Double): Double = when (angleMode) {
        "DEG" -> Math.toRadians(x)
        "GRAD" -> x * (PI / 200.0)
        else -> x
    }

    private fun fromRadians(x: Double): Double = when (angleMode) {
        "DEG" -> Math.toDegrees(x)
        "GRAD" -> x * (200.0 / PI)
        else -> x
    }

    private fun preprocessPercentages(raw: String): String {
        var s = raw
        // A + B% -> (A + (A * B / 100)) and A - B% -> (A - (A * B / 100))
        val addSubRegex = Regex("""(\d+(?:\.\d+)?|\([^()]+\))\s*([+\-])\s*(\d+(?:\.\d+)?)%""")
        s = addSubRegex.replace(s) { m ->
            val a = m.groupValues[1]
            val op = m.groupValues[2]
            val b = m.groupValues[3]
            "($a $op ($a * $b / 100.0))"
        }
        // Standalone or multiplicative X% -> (X/100.0)
        val pctRegex = Regex("""(\d+(?:\.\d+)?)%""")
        s = pctRegex.replace(s) { m -> "(${m.groupValues[1]}/100.0)" }
        return s
    }

    fun evaluate(rawExpr: String, lang: String = "fa"): String {
        if (rawExpr.isBlank()) return "0"
        if (rawExpr.length > 500) {
            throw IllegalArgumentException(if (lang == "fa") "طول عبارت بیش از حد مجاز است" else "Expression too long")
        }
        var cleaned = rawExpr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("∛(", "cbrt(")
            .replace("ANS", "($lastAns)")

        cleaned = preprocessPercentages(cleaned)
        val parser = ExprParser(cleaned, lang)
        val res = parser.parse()
        if (res.isNaN() || res.isInfinite()) {
            throw ArithmeticException(if (lang == "fa") "سرریز عددی یا خارج از دامنه" else "Numeric overflow or undefined")
        }
        lastAns = res
        return formatNumber(res)
    }

    fun formatNumber(v: Double): String {
        if (v.isNaN()) return "NaN"
        if (v.isInfinite()) return if (v > 0) "Infinity" else "-Infinity"
        if (v == 0.0) return "0"
        if (scientificNotation && (abs(v) >= 1e12 || (abs(v) > 0.0 && abs(v) < 1e-6))) {
            return String.format(Locale.US, "%.${precision}e", v)
        }
        if (abs(v - round(v)) < 1e-11 && abs(v) < 1e15) {
            return round(v).toLong().toString()
        }
        val formatted = String.format(Locale.US, "%.${precision}f", v)
            .trimEnd('0')
            .trimEnd('.')
        return if (formatted.isEmpty() || formatted == "-0") "0" else formatted
    }

    private inner class ExprParser(private val str: String, private val lang: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression(0)
            if (pos < str.length) {
                throw IllegalArgumentException(if (lang == "fa") "خطای نگارشی در فرمول" else "Syntax Error")
            }
            return x
        }

        private fun parseExpression(depth: Int): Double {
            if (depth > 60) throw IllegalArgumentException("Nesting too deep")
            var x = parseTerm(depth + 1)
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm(depth + 1)
                    eat('-'.code) -> x - parseTerm(depth + 1)
                    else -> return x
                }
            }
        }

        private fun parseTerm(depth: Int): Double {
            var x = parsePower(depth + 1)
            while (true) {
                if (eat('*'.code)) {
                    x *= parsePower(depth + 1)
                } else if (eat('/'.code)) {
                    val denom = parsePower(depth + 1)
                    if (denom == 0.0) {
                        throw ArithmeticException(if (lang == "fa") "تقسیم بر صفر مجاز نیست" else "Cannot divide by zero")
                    }
                    x /= denom
                } else {
                    return x
                }
            }
        }

        private fun parsePower(depth: Int): Double {
            var x = parseUnary(depth + 1)
            if (eat('^'.code)) {
                val exp = parsePower(depth + 1)
                if (abs(exp) > 10000 && abs(x) > 1.0) {
                    throw ArithmeticException(if (lang == "fa") "سرریز عددی در توان" else "Power overflow")
                }
                x = x.pow(exp)
            }
            return x
        }

        private fun parseUnary(depth: Int): Double {
            if (eat('+'.code)) return parseUnary(depth + 1)
            if (eat('-'.code)) return -parseUnary(depth + 1)
            return parseFactor(depth + 1)
        }

        private fun parseFactor(depth: Int): Double {
            val startPos = pos
            if (eat('('.code)) {
                val x = parseExpression(depth + 1)
                if (!eat(')'.code)) throw IllegalArgumentException(if (lang == "fa") "پرانتز بسته نشده است" else "Missing closing parenthesis")
                return x
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code || ch == 'E'.code) nextChar()
                return str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code || ch in '0'.code..'9'.code) nextChar()
                val name = str.substring(startPos, pos)
                when (name) {
                    "pi" -> return PI
                    "e" -> return E
                    "tau" -> return 2.0 * PI
                    "phi" -> return (1.0 + sqrt(5.0)) / 2.0
                }
                if (!eat('('.code)) throw IllegalArgumentException("Expected '(' after $name")
                val arg1 = parseExpression(depth + 1)
                var arg2: Double? = null
                if (eat(','.code)) {
                    arg2 = parseExpression(depth + 1)
                }
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                return applyFunc(name, arg1, arg2)
            }
            throw IllegalArgumentException(if (lang == "fa") "خطای نگارشی در فرمول" else "Syntax Error")
        }

        private fun applyFunc(fn: String, a: Double, b: Double?): Double {
            return when (fn) {
                "sin" -> if (angleMode == "DEG" && a % 180.0 == 0.0) 0.0 else sin(toRadians(a))
                "cos" -> if (angleMode == "DEG" && a % 180.0 == 90.0) 0.0 else cos(toRadians(a))
                "tan" -> {
                    if (angleMode == "DEG" && a % 180.0 == 90.0) throw IllegalArgumentException("Domain Error")
                    tan(toRadians(a))
                }
                "asin" -> {
                    if (a < -1.0 || a > 1.0) throw IllegalArgumentException("Domain Error")
                    fromRadians(asin(a))
                }
                "acos" -> {
                    if (a < -1.0 || a > 1.0) throw IllegalArgumentException("Domain Error")
                    fromRadians(acos(a))
                }
                "atan" -> fromRadians(atan(a))
                "sinh" -> sinh(a)
                "cosh" -> cosh(a)
                "tanh" -> tanh(a)
                "log" -> {
                    if (a <= 0.0) throw IllegalArgumentException("Domain Error")
                    log10(a)
                }
                "ln" -> {
                    if (a <= 0.0) throw IllegalArgumentException("Domain Error")
                    ln(a)
                }
                "sqrt" -> {
                    if (a < 0.0) throw IllegalArgumentException("Domain Error")
                    sqrt(a)
                }
                "cbrt" -> cbrt(a)
                "abs" -> abs(a)
                "exp" -> exp(a)
                "floor" -> floor(a)
                "ceil" -> ceil(a)
                "fact" -> {
                    if (a < 0.0 || floor(a) != a || a > 170.0) throw IllegalArgumentException("Domain Error")
                    var f = 1.0
                    for (i in 2..a.toInt()) f *= i.toDouble()
                    f
                }
                "nCr" -> {
                    val r = b ?: throw IllegalArgumentException("nCr requires 2 args")
                    if (a < 0 || r < 0 || r > a) throw IllegalArgumentException("Domain Error")
                    var res = 1.0
                    val k = min(r.toInt(), (a - r).toInt())
                    for (i in 1..k) res = res * (a - i + 1) / i
                    res
                }
                else -> throw IllegalArgumentException("Unknown function: $fn")
            }
        }
    }

    // Advanced Algebra, Statistics, Matrix & Calculus
    fun solveQuadratic(a: Double, b: Double, c: Double, lang: String): String {
        val isFa = lang == "fa"
        if (a == 0.0) {
            if (b == 0.0) throw IllegalArgumentException(if (isFa) "ضرایب a و b نمی‌توانند صفر باشند" else "a and b cannot both be zero")
            val x = -c / b
            return if (isFa) "معادله خطی: x = ${formatNumber(x)}" else "Linear Root: x = ${formatNumber(x)}"
        }
        val delta = b * b - 4.0 * a * c
        return when {
            delta > 0 -> {
                val x1 = (-b + sqrt(delta)) / (2.0 * a)
                val x2 = (-b - sqrt(delta)) / (2.0 * a)
                if (isFa) "دلتا (Δ) = ${formatNumber(delta)} > 0\nx₁ = ${formatNumber(x1)}\nx₂ = ${formatNumber(x2)}"
                else "Discriminant (Δ) = ${formatNumber(delta)} > 0\nx₁ = ${formatNumber(x1)}\nx₂ = ${formatNumber(x2)}"
            }
            delta == 0.0 -> {
                val x = -b / (2.0 * a)
                if (isFa) "دلتا (Δ) = 0 (ریشه مضاعف)\nx₁ = x₂ = ${formatNumber(x)}"
                else "Discriminant (Δ) = 0 (Repeated Root)\nx₁ = x₂ = ${formatNumber(x)}"
            }
            else -> {
                val re = -b / (2.0 * a)
                val im = sqrt(abs(delta)) / (2.0 * a)
                if (isFa) "دلتا (Δ) = ${formatNumber(delta)} < 0 (ریشه مختلط)\nx₁ = ${formatNumber(re)} + ${formatNumber(im)}i\nx₂ = ${formatNumber(re)} - ${formatNumber(im)}i"
                else "Discriminant (Δ) = ${formatNumber(delta)} < 0 (Complex Roots)\nx₁ = ${formatNumber(re)} + ${formatNumber(im)}i\nx₂ = ${formatNumber(re)} - ${formatNumber(im)}i"
            }
        }
    }

    fun computeStatistics(raw: String, lang: String): String {
        val isFa = lang == "fa"
        val nums = raw.split(',', ' ', ';').mapNotNull { it.trim().toDoubleOrNull() }
        if (nums.size < 2) throw IllegalArgumentException(if (isFa) "حداقل ۲ عدد وارد کنید" else "Enter at least 2 numbers")
        val n = nums.size
        val mean = nums.average()
        val sorted = nums.sorted()
        val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        val varSample = nums.sumOf { (it - mean).pow(2) } / (n - 1)
        val sdSample = sqrt(varSample)
        return if (isFa) {
            "تعداد (n): $n | مجموع: ${formatNumber(nums.sum())}\n" +
            "میانگین (Mean): ${formatNumber(mean)}\n" +
            "میانه (Median): ${formatNumber(median)}\n" +
            "واریانس نمونه (s²): ${formatNumber(varSample)}\n" +
            "انحراف معیار نمونه (s): ${formatNumber(sdSample)}"
        } else {
            "Count (n): $n | Sum: ${formatNumber(nums.sum())}\n" +
            "Mean: ${formatNumber(mean)}\n" +
            "Median: ${formatNumber(median)}\n" +
            "Sample Variance (s²): ${formatNumber(varSample)}\n" +
            "Sample Std Dev (s): ${formatNumber(sdSample)}"
        }
    }

    fun solveMatrix2x2(a11: Double, a12: Double, a21: Double, a22: Double, lang: String): String {
        val isFa = lang == "fa"
        val det = a11 * a22 - a12 * a21
        if (abs(det) < 1e-14) {
            return if (isFa) "دترمینان (det) = 0 — ماتریس معکوس‌پذیر نیست." else "Determinant = 0 — Singular matrix (no inverse)."
        }
        val i11 = a22 / det
        val i12 = -a12 / det
        val i21 = -a21 / det
        val i22 = a11 / det
        return if (isFa) {
            "دترمینان (det) = ${formatNumber(det)}\nماتریس معکوس (A⁻¹):\n[ ${formatNumber(i11)}   ${formatNumber(i12)} ]\n[ ${formatNumber(i21)}   ${formatNumber(i22)} ]"
        } else {
            "Determinant (det) = ${formatNumber(det)}\nInverse Matrix (A⁻¹):\n[ ${formatNumber(i11)}   ${formatNumber(i12)} ]\n[ ${formatNumber(i21)}   ${formatNumber(i22)} ]"
        }
    }

    fun numericalCalculus(funcExpr: String, x0: Double, a: Double, b: Double, lang: String): String {
        val isFa = lang == "fa"
        fun f(xVal: Double): Double {
            val sub = Regex("""\bx\b""").replace(funcExpr, "($xVal)")
            return evaluate(sub, lang).toDouble()
        }
        val h = 1e-6
        val deriv = (f(x0 + h) - f(x0 - h)) / (2.0 * h)
        val n = 200
        val step = (b - a) / n
        var total = f(a) + f(b)
        for (i in 1 until n) {
            val coeff = if (i % 2 == 1) 4.0 else 2.0
            total += coeff * f(a + i * step)
        }
        val integral = (step / 3.0) * total
        return if (isFa) {
            "تابع: f(x) = $funcExpr\nمشتق عددی در x = ${formatNumber(x0)}: f'(x) ≈ ${formatNumber(deriv)}\nانتگرال معین [${formatNumber(a)}, ${formatNumber(b)}]: ≈ ${formatNumber(integral)}"
        } else {
            "f(x) = $funcExpr\nDerivative at x = ${formatNumber(x0)}: f'(x) ≈ ${formatNumber(deriv)}\nDefinite Integral [${formatNumber(a)}, ${formatNumber(b)}]: ≈ ${formatNumber(integral)}"
        }
    }
}
