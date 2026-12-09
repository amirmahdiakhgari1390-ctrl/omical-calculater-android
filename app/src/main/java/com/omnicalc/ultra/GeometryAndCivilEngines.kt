package com.omnicalc.ultra

import kotlin.math.*

data class GeometrySolution(
    val values: Map<String, Double>,
    val report: String
)

object GeometryEngine {
    fun solve(shapeIndex: Int, p: Map<String, Double?>, lang: String): GeometrySolution {
        val isFa = lang == "fa"
        val nonNull = p.filterValues { it != null }.mapValues { it.value!! }
        if (nonNull.isEmpty()) {
            throw IllegalArgumentException(if (isFa) "حداقل یکی از ابعاد، مساحت یا حجم را وارد کنید." else "Enter at least one dimension, area, or volume.")
        }
        if (nonNull.values.any { it <= 0.0 || it.isNaN() || it.isInfinite() }) {
            throw IllegalArgumentException(if (isFa) "تمام مقادیر باید بزرگ‌تر از صفر باشند." else "All values must be positive (> 0).")
        }

        return when (shapeIndex) {
            0 -> { // Circle
                val r = when {
                    nonNull.containsKey("r") -> nonNull["r"]!!
                    nonNull.containsKey("d") -> nonNull["d"]!! / 2.0
                    nonNull.containsKey("area") -> sqrt(nonNull["area"]!! / PI)
                    nonNull.containsKey("perim") -> nonNull["perim"]!! / (2.0 * PI)
                    else -> throw IllegalArgumentException(if (isFa) "شعاع، قطر، مساحت یا محیط را وارد کنید." else "Provide r, d, Area, or Perimeter.")
                }
                val d = 2.0 * r
                val area = PI * r * r
                val perim = 2.0 * PI * r
                val rep = if (isFa) {
                    "★ دایره\nشعاع (r): ${fmt(r)}\nقطر (d): ${fmt(d)}\nمساحت (A = πr²): ${fmt(area)}\nمحیط (P = 2πr): ${fmt(perim)}"
                } else {
                    "★ Circle\nRadius (r): ${fmt(r)}\nDiameter (d): ${fmt(d)}\nArea (A = πr²): ${fmt(area)}\nCircumference (P = 2πr): ${fmt(perim)}"
                }
                GeometrySolution(mapOf("r" to r, "d" to d, "area" to area, "perim" to perim), rep)
            }
            1 -> { // Rectangle
                var l = nonNull["l"]
                var w = nonNull["w"]
                val d = nonNull["d"]
                val area = nonNull["area"]
                val perim = nonNull["perim"]
                when {
                    l != null && w != null -> {}
                    l != null && area != null -> w = area / l
                    w != null && area != null -> l = area / w
                    l != null && perim != null -> {
                        w = perim / 2.0 - l
                        if (w <= 0) throw IllegalArgumentException(if (isFa) "محیط باید بزرگ‌تر از 2l باشد." else "Perimeter must exceed 2l.")
                    }
                    w != null && perim != null -> {
                        l = perim / 2.0 - w
                        if (l <= 0) throw IllegalArgumentException(if (isFa) "محیط باید بزرگ‌تر از 2w باشد." else "Perimeter must exceed 2w.")
                    }
                    l != null && d != null -> {
                        if (d <= l) throw IllegalArgumentException(if (isFa) "قطر باید از طول بزرگ‌تر باشد." else "Diagonal must exceed length.")
                        w = sqrt(d * d - l * l)
                    }
                    w != null && d != null -> {
                        if (d <= w) throw IllegalArgumentException(if (isFa) "قطر باید از عرض بزرگ‌تر باشد." else "Diagonal must exceed width.")
                        l = sqrt(d * d - w * w)
                    }
                    else -> throw IllegalArgumentException(if (isFa) "حداقل ۲ مقدار معلوم (مثلاً طول+مساحت یا طول+قطر) وارد کنید." else "Provide any 2 known values.")
                }
                val calcArea = l!! * w!!
                val calcPerim = 2.0 * (l + w)
                val calcDiag = hypot(l, w)
                val rep = if (isFa) {
                    "★ مستطیل\nطول (l): ${fmt(l)}\nعرض (w): ${fmt(w)}\nمساحت (A = l×w): ${fmt(calcArea)}\nمحیط (P): ${fmt(calcPerim)}\nقطر (d): ${fmt(calcDiag)}"
                } else {
                    "★ Rectangle\nLength (l): ${fmt(l)}\nWidth (w): ${fmt(w)}\nArea (A = l×w): ${fmt(calcArea)}\nPerimeter: ${fmt(calcPerim)}\nDiagonal: ${fmt(calcDiag)}"
                }
                GeometrySolution(mapOf("l" to l, "w" to w, "d" to calcDiag, "area" to calcArea, "perim" to calcPerim), rep)
            }
            2 -> { // Triangle (with Acute + Obtuse ambiguity detection!)
                var a = nonNull["a"]
                var b = nonNull["b"]
                var c = nonNull["c"]
                val area = nonNull["area"]
                val perim = nonNull["perim"]
                var cObtuse: Double? = null
                var note = ""

                when {
                    a != null && b != null && c != null -> {
                        note = if (isFa) "فرمول هرون: A = √[s(s-a)(s-b)(s-c)]" else "Heron's Formula"
                    }
                    a != null && b != null && perim != null -> c = perim - a - b
                    a != null && c != null && perim != null -> b = perim - a - c
                    b != null && c != null && perim != null -> a = perim - b - c
                    a != null && b != null && area != null -> {
                        val sinC = (2.0 * area) / (a * b)
                        if (sinC > 1.0 + 1e-12) {
                            throw IllegalArgumentException(if (isFa) "مساحت ناممکن است (حداکثر مساحت: ${fmt(0.5 * a * b)})" else "Impossible area")
                        }
                        val cosAbs = sqrt(max(0.0, 1.0 - min(1.0, sinC).pow(2)))
                        c = sqrt(a * a + b * b - 2.0 * a * b * cosAbs)
                        if (cosAbs > 1e-9) {
                            cObtuse = sqrt(a * a + b * b + 2.0 * a * b * cosAbs)
                            note = if (isFa) "⚠ ابهام هندسی (۲ جواب معتبر): ضلع سوم هم برای زاویه حاده و هم زاویه منفرجه محاسبه شد."
                            else "⚠ Ambiguous Case: Both acute and obtuse third-side solutions exist."
                        }
                    }
                    a != null && b == null && c == null && area == null && perim == null -> {
                        b = a; c = a
                        note = if (isFa) "فرض مثلث متساوی‌الاضلاع (a = b = c)" else "Equilateral fallback"
                    }
                    else -> throw IllegalArgumentException(if (isFa) "سه ضلع یا دو ضلع + مساحت/محیط را وارد کنید." else "Provide 3 sides or 2 sides + Area/Perimeter.")
                }

                if (a!! <= 0 || b!! <= 0 || c!! <= 0 || a + b <= c || a + c <= b || b + c <= a) {
                    throw IllegalArgumentException(if (isFa) "نامساوی مثلث برقرار نیست." else "Triangle inequality violated.")
                }
                val s = (a + b + c) / 2.0
                val calcArea = sqrt(s * (s - a) * (s - b) * (s - c))
                val altStr = if (cObtuse != null) {
                    if (isFa) "\nضلع سوم (حالت دوم - منفرجه): ${fmt(cObtuse)}" else "\nSide c (Obtuse Case 2): ${fmt(cObtuse)}"
                } else ""
                val rep = if (isFa) {
                    "★ مثلث\nضلع سوم (حالت اول - حاده): ${fmt(c)}$altStr\nمساحت (A): ${fmt(calcArea)}\nمحیط (P): ${fmt(a + b + c)}\n$note"
                } else {
                    "★ Triangle\nSide c (Acute Case 1): ${fmt(c)}$altStr\nArea (A): ${fmt(calcArea)}\nPerimeter (P): ${fmt(a + b + c)}\n$note"
                }
                GeometrySolution(mapOf("a" to a, "b" to b, "c" to c, "area" to calcArea, "perim" to (a + b + c)), rep)
            }
            3 -> { // Isosceles Trapezoid
                var a = nonNull["a"]
                var b = nonNull["b"]
                var h = nonNull["h"]
                val area = nonNull["area"]
                when {
                    a != null && b != null && h != null -> {}
                    a != null && b != null && area != null -> h = (2.0 * area) / (a + b)
                    a != null && h != null && area != null -> b = (2.0 * area) / h - a
                    b != null && h != null && area != null -> a = (2.0 * area) / h - b
                    else -> throw IllegalArgumentException(if (isFa) "۳ مورد از قاعده بالا، قاعده پایین، ارتفاع و مساحت را وارد کنید." else "Provide 3 of: a, b, h, Area.")
                }
                if (a!! <= 0 || b!! <= 0 || h!! <= 0) throw IllegalArgumentException(if (isFa) "ابعاد نامعتبر است." else "Invalid dimensions.")
                val calcArea = ((a + b) / 2.0) * h
                val leg = hypot(abs(b - a) / 2.0, h)
                val rep = if (isFa) {
                    "★ ذوزنقه متساوی‌الساقین\nارتفاع (h): ${fmt(h)}\nمساحت (A): ${fmt(calcArea)}\nمحیط (P = a+b+2c): ${fmt(a + b + 2 * leg)}\nفرض هندسی: ساق‌ها برابر (c = d = ${fmt(leg)})"
                } else {
                    "★ Isosceles Trapezoid\nHeight (h): ${fmt(h)}\nArea (A): ${fmt(calcArea)}\nPerimeter: ${fmt(a + b + 2 * leg)}\nAssumption: equal legs c = d = ${fmt(leg)}"
                }
                GeometrySolution(mapOf("a" to a, "b" to b, "h" to h, "area" to calcArea), rep)
            }
            4 -> { // General Trapezoid (explicit legs, no false perimeter assumption)
                val a = nonNull["a"] ?: throw IllegalArgumentException(if (isFa) "قاعده بالا (a) الزامی است." else "Base a required.")
                val b = nonNull["b"] ?: throw IllegalArgumentException(if (isFa) "قاعده پایین (b) الزامی است." else "Base b required.")
                val c = nonNull["c"]
                val d = nonNull["d"]
                val h = nonNull["h"]
                val area = nonNull["area"]

                val sb = StringBuilder(if (isFa) "★ ذوزنقه عمومی\n" else "★ General Trapezoid\n")
                val outMap = mutableMapOf("a" to a, "b" to b)
                if (h != null) {
                    val ar = ((a + b) / 2.0) * h
                    outMap["h"] = h; outMap["area"] = ar
                    sb.append(if (isFa) "مساحت (A): ${fmt(ar)}\n" else "Area (A): ${fmt(ar)}\n")
                } else if (area != null) {
                    val hc = (2.0 * area) / (a + b)
                    outMap["h"] = hc; outMap["area"] = area
                    sb.append(if (isFa) "ارتفاع (h): ${fmt(hc)}\nمساحت (A): ${fmt(area)}\n" else "Height (h): ${fmt(hc)}\nArea: ${fmt(area)}\n")
                }
                if (c != null && d != null) {
                    outMap["perim"] = a + b + c + d
                    sb.append(if (isFa) "محیط (P = a+b+c+d): ${fmt(a + b + c + d)}\n" else "Perimeter: ${fmt(a + b + c + d)}\n")
                } else {
                    sb.append(if (isFa) "⚠ محیط محاسبه نشد: در ذوزنقه عمومی، بدون داشتن طول هر دو ساق (c و d)، محیط یکتا نیست." else "⚠ Perimeter omitted: both legs c and d are required.")
                }
                GeometrySolution(outMap, sb.toString().trim())
            }
            5 -> { // Sphere (3D)
                val r = when {
                    nonNull.containsKey("r") -> nonNull["r"]!!
                    nonNull.containsKey("d") -> nonNull["d"]!! / 2.0
                    nonNull.containsKey("vol") -> ((3.0 * nonNull["vol"]!!) / (4.0 * PI)).pow(1.0 / 3.0)
                    nonNull.containsKey("surf") -> sqrt(nonNull["surf"]!! / (4.0 * PI))
                    else -> throw IllegalArgumentException(if (isFa) "شعاع، قطر، حجم یا مساحت رویه را وارد کنید." else "Provide r, d, Volume, or Surface Area.")
                }
                val vol = (4.0 / 3.0) * PI * r.pow(3)
                val surf = 4.0 * PI * r * r
                val rep = if (isFa) {
                    "★ کره سه‌بعدی\nشعاع (r): ${fmt(r)}\nقطر (d): ${fmt(2 * r)}\nحجم (V = 4/3 πr³): ${fmt(vol)}\nمساحت رویه (S = 4πr²): ${fmt(surf)}"
                } else {
                    "★ 3D Sphere\nRadius (r): ${fmt(r)}\nDiameter (d): ${fmt(2 * r)}\nVolume (V): ${fmt(vol)}\nSurface Area (S): ${fmt(surf)}"
                }
                GeometrySolution(mapOf("r" to r, "vol" to vol, "surf" to surf), rep)
            }
            6 -> { // Cylinder (3D)
                var r = nonNull["r"]
                var h = nonNull["h"]
                val vol = nonNull["vol"]
                when {
                    r != null && h != null -> {}
                    r != null && vol != null -> h = vol / (PI * r * r)
                    h != null && vol != null -> r = sqrt(vol / (PI * h))
                    else -> throw IllegalArgumentException(if (isFa) "حداقل ۲ مقدار (شعاع، ارتفاع یا حجم) وارد کنید." else "Provide any 2 of r, h, Volume.")
                }
                val calcVol = PI * r!! * r * h!!
                val lat = 2.0 * PI * r * h
                val surf = lat + 2.0 * PI * r * r
                val rep = if (isFa) {
                    "★ استوانه سه‌بعدی\nشعاع (r): ${fmt(r)}\nارتفاع (h): ${fmt(h)}\nحجم (V = πr²h): ${fmt(calcVol)}\nمساحت جانبی: ${fmt(lat)}\nمساحت کل: ${fmt(surf)}"
                } else {
                    "★ 3D Cylinder\nRadius (r): ${fmt(r)}\nHeight (h): ${fmt(h)}\nVolume: ${fmt(calcVol)}\nLateral Area: ${fmt(lat)}\nTotal Area: ${fmt(surf)}"
                }
                GeometrySolution(mapOf("r" to r, "h" to h, "vol" to calcVol, "surf" to surf), rep)
            }
            7 -> { // Cone (3D)
                var r = nonNull["r"]
                var h = nonNull["h"]
                val vol = nonNull["vol"]
                when {
                    r != null && h != null -> {}
                    r != null && vol != null -> h = (3.0 * vol) / (PI * r * r)
                    h != null && vol != null -> r = sqrt((3.0 * vol) / (PI * h))
                    else -> throw IllegalArgumentException(if (isFa) "حداقل ۲ مقدار (شعاع، ارتفاع یا حجم) وارد کنید." else "Provide any 2 of r, h, Volume.")
                }
                val slant = hypot(r!!, h!!)
                val calcVol = (1.0 / 3.0) * PI * r * r * h
                val surf = PI * r * (r + slant)
                val rep = if (isFa) {
                    "★ مخروط سه‌بعدی\nشعاع (r): ${fmt(r)}\nارتفاع (h): ${fmt(h)}\nیال (l): ${fmt(slant)}\nحجم (V = 1/3 πr²h): ${fmt(calcVol)}\nمساحت کل: ${fmt(surf)}"
                } else {
                    "★ 3D Cone\nRadius (r): ${fmt(r)}\nHeight (h): ${fmt(h)}\nSlant Height (l): ${fmt(slant)}\nVolume: ${fmt(calcVol)}\nTotal Area: ${fmt(surf)}"
                }
                GeometrySolution(mapOf("r" to r, "h" to h, "vol" to calcVol, "surf" to surf), rep)
            }
            8 -> { // Cube (3D)
                val s = when {
                    nonNull.containsKey("l") -> nonNull["l"]!!
                    nonNull.containsKey("vol") -> nonNull["vol"]!!.pow(1.0 / 3.0)
                    nonNull.containsKey("surf") -> sqrt(nonNull["surf"]!! / 6.0)
                    else -> throw IllegalArgumentException(if (isFa) "طول ضلع، حجم یا مساحت کل را وارد کنید." else "Provide side length, Volume, or Surface Area.")
                }
                val vol = s.pow(3)
                val surf = 6.0 * s * s
                val diag = s * sqrt(3.0)
                val rep = if (isFa) {
                    "★ مکعب سه‌بعدی\nضلع (s): ${fmt(s)}\nحجم (V = s³): ${fmt(vol)}\nمساحت کل (S = 6s²): ${fmt(surf)}\nقطر داخلی (s√3): ${fmt(diag)}"
                } else {
                    "★ 3D Cube\nSide (s): ${fmt(s)}\nVolume: ${fmt(vol)}\nSurface Area: ${fmt(surf)}\nDiagonal: ${fmt(diag)}"
                }
                GeometrySolution(mapOf("l" to s, "w" to s, "h" to s, "vol" to vol, "surf" to surf), rep)
            }
            else -> { // Rectangular Prism (3D)
                var l = nonNull["l"]
                var w = nonNull["w"]
                var h = nonNull["h"]
                val vol = nonNull["vol"]
                when {
                    l != null && w != null && h != null -> {}
                    l != null && w != null && vol != null -> h = vol / (l * w)
                    l != null && h != null && vol != null -> w = vol / (l * h)
                    w != null && h != null && vol != null -> l = vol / (w * h)
                    else -> throw IllegalArgumentException(if (isFa) "حداقل ۳ مقدار از طول، عرض، ارتفاع و حجم را وارد کنید." else "Provide any 3 of l, w, h, Volume.")
                }
                val calcVol = l!! * w!! * h!!
                val surf = 2.0 * (l * w + l * h + w * h)
                val rep = if (isFa) {
                    "★ مکعب مستطیل سه‌بعدی\nطول: ${fmt(l)} | عرض: ${fmt(w)} | ارتفاع: ${fmt(h)}\nحجم (V): ${fmt(calcVol)}\nمساحت کل (S): ${fmt(surf)}"
                } else {
                    "★ 3D Rectangular Prism\nL: ${fmt(l)} | W: ${fmt(w)} | H: ${fmt(h)}\nVolume: ${fmt(calcVol)}\nSurface Area: ${fmt(surf)}"
                }
                GeometrySolution(mapOf("l" to l, "w" to w, "h" to h, "vol" to calcVol, "surf" to surf), rep)
            }
        }
    }

    private fun fmt(v: Double): String = String.format(java.util.Locale.US, "%.4f", v).trimEnd('0').trimEnd('.')
}

object UnitConverterEngine {
    data class UnitItem(val labelFa: String, val labelEn: String, val factor: Double)

    val CATEGORIES_FA = listOf(
        "طول و مسافت",
        "جرم و وزن",
        "دما (با کنترل صفر مطلق)",
        "مساحت",
        "حجم و گنجایش",
        "سرعت",
        "حافظه دیجیتال — باینری IEC (۱۰۲۴)",
        "حافظه دیجیتال — ده‌دهی SI (۱۰۰۰)",
        "فشار و تنش مهندسی (MPa, bar, psi)",
        "نیرو و بار مهندسی (N, kN, kgf, tf)"
    )

    val CATEGORIES_EN = listOf(
        "Length & Distance",
        "Mass & Weight",
        "Temperature (Absolute Zero Guard)",
        "Area",
        "Volume & Capacity",
        "Speed & Velocity",
        "Digital Storage — Binary IEC (1024)",
        "Digital Storage — Decimal SI (1000)",
        "Engineering Pressure & Stress",
        "Engineering Force"
    )

    fun getUnits(catIdx: Int): List<UnitItem> = when (catIdx) {
        0 -> listOf(
            UnitItem("متر (m)", "Meter (m)", 1.0),
            UnitItem("کیلومتر (km)", "Kilometer (km)", 1000.0),
            UnitItem("سانتی‌متر (cm)", "Centimeter (cm)", 0.01),
            UnitItem("میلی‌متر (mm)", "Millimeter (mm)", 0.001),
            UnitItem("فوت (ft)", "Foot (ft)", 0.3048),
            UnitItem("اینچ (in)", "Inch (in)", 0.0254),
            UnitItem("مایل (mi)", "Mile (mi)", 1609.344)
        )
        1 -> listOf(
            UnitItem("کیلوگرم (kg)", "Kilogram (kg)", 1.0),
            UnitItem("گرم (g)", "Gram (g)", 0.001),
            UnitItem("تن متریک (t)", "Metric Ton (t)", 1000.0),
            UnitItem("پوند (lb)", "Pound (lb)", 0.45359237),
            UnitItem("اونس (oz)", "Ounce (oz)", 0.028349523125)
        )
        2 -> listOf(
            UnitItem("درجه سانتی‌گراد (°C)", "Celsius (°C)", 1.0),
            UnitItem("درجه فارنهایت (°F)", "Fahrenheit (°F)", 1.0),
            UnitItem("کلوین (K)", "Kelvin (K)", 1.0)
        )
        3 -> listOf(
            UnitItem("مترمربع (m²)", "Square Meter (m²)", 1.0),
            UnitItem("کیلومترمربع (km²)", "Square Kilometer (km²)", 1e6),
            UnitItem("هکتار (ha)", "Hectare (ha)", 10000.0),
            UnitItem("فوت‌مربع (ft²)", "Square Foot (ft²)", 0.09290304)
        )
        4 -> listOf(
            UnitItem("مترمکعب (m³)", "Cubic Meter (m³)", 1.0),
            UnitItem("لیتر (L)", "Liter (L)", 0.001),
            UnitItem("میلی‌لیتر (mL)", "Milliliter (mL)", 1e-6),
            UnitItem("گالن آمریکایی (gal)", "US Gallon (gal)", 0.003785411784)
        )
        5 -> listOf(
            UnitItem("متر بر ثانیه (m/s)", "Meter/second (m/s)", 1.0),
            UnitItem("کیلومتر بر ساعت (km/h)", "Kilometer/hour (km/h)", 1.0 / 3.6),
            UnitItem("مایل بر ساعت (mph)", "Mile/hour (mph)", 0.44704),
            UnitItem("گره دریایی (kn)", "Knot (kn)", 0.514444)
        )
        6 -> listOf(
            UnitItem("بایت (B)", "Byte (B)", 1.0),
            UnitItem("کیبی‌بایت (KiB - ۱۰۲۴)", "Kibibyte (KiB)", 1024.0),
            UnitItem("مبی‌بایت (MiB - ۱۰۲۴²)", "Mebibyte (MiB)", 1024.0.pow(2)),
            UnitItem("گیبی‌بایت (GiB - ۱۰۲۴³)", "Gibibyte (GiB)", 1024.0.pow(3)),
            UnitItem("تبی‌بایت (TiB - ۱۰۲۴⁴)", "Tebibyte (TiB)", 1024.0.pow(4))
        )
        7 -> listOf(
            UnitItem("بایت (B)", "Byte (B)", 1.0),
            UnitItem("کیلوبایت (KB - ۱۰۰۰)", "Kilobyte (KB)", 1000.0),
            UnitItem("مگابایت (MB - ۱۰۰۰²)", "Megabyte (MB)", 1e6),
            UnitItem("گیگابایت (GB - ۱۰۰۰³)", "Gigabyte (GB)", 1e9),
            UnitItem("ترابایت (TB - ۱۰۰۰⁴)", "Terabyte (TB)", 1e12)
        )
        8 -> listOf(
            UnitItem("پاسکال (Pa)", "Pascal (Pa)", 1.0),
            UnitItem("کیلوپاسکال (kPa)", "Kilopascal (kPa)", 1000.0),
            UnitItem("مگاپاسکال (MPa)", "Megapascal (MPa)", 1e6),
            UnitItem("بار (bar)", "Bar (bar)", 100000.0),
            UnitItem("پوند بر اینچ مربع (psi)", "PSI (lbf/in²)", 6894.757293168),
            UnitItem("kgf/cm²", "kgf/cm²", 98066.5)
        )
        else -> listOf(
            UnitItem("نیوتن (N)", "Newton (N)", 1.0),
            UnitItem("کیلونیوتن (kN)", "Kilonewton (kN)", 1000.0),
            UnitItem("کیلوگرم‌نیرو (kgf)", "Kilogram-force (kgf)", 9.80665),
            UnitItem("تن‌نیرو (tf)", "Metric Ton-force (tf)", 9806.65),
            UnitItem("پوندنیرو (lbf)", "Pound-force (lbf)", 4.448221615)
        )
    }

    fun convert(catIdx: Int, fromIdx: Int, toIdx: Int, value: Double, lang: String): Double {
        val isFa = lang == "fa"
        if (catIdx == 2) {
            val c = when (fromIdx) {
                0 -> value
                1 -> (value - 32.0) * 5.0 / 9.0
                else -> value - 273.15
            }
            if (c < -273.15 - 1e-9) {
                throw IllegalArgumentException(if (isFa) "دما نمی‌تواند پایین‌تر از صفر مطلق (-273.15 °C) باشد." else "Below absolute zero (-273.15 °C).")
            }
            return when (toIdx) {
                0 -> c
                1 -> c * 9.0 / 5.0 + 32.0
                else -> c + 273.15
            }
        }
        val units = getUnits(catIdx)
        val baseVal = value * units[fromIdx].factor
        return baseVal / units[toIdx].factor
    }
}

object CivilEngineeringEngine {
    private const val STEEL_DENSITY = 7850.0 // kg/m³

    fun calculateConcrete(l: Double, w: Double, h: Double, count: Int, waste: Double, cementGrade: Double, lang: String): String {
        val isFa = lang == "fa"
        if (l <= 0 || w <= 0 || h <= 0 || count < 1) throw IllegalArgumentException(if (isFa) "ابعاد و تعداد باید مثبت باشند." else "Dimensions must be positive.")
        val netVol = l * w * h * count
        val totVol = netVol * (1.0 + waste / 100.0)
        val cementKg = totVol * cementGrade
        val bags = cementKg / 50.0
        val formwork = 2.0 * (l + w) * h * count
        return if (isFa) {
            "★ گزارش بتن‌ریزی و قالب‌بندی\n" +
            "حجم خالص بتن ($count عدد): %.4f m³\n".format(netVol) +
            "حجم کل با احتساب %.1f%% پرت: %.4f m³\n".format(waste, totVol) +
            "سیمان مورد نیاز (عیار %.0f): %.1f kg (%.1f کیسه ۵۰ کیلویی)\n".format(cementGrade, cementKg, bags) +
            "مساحت قالب‌بندی جانبی: %.3f m²".format(formwork)
        } else {
            "★ Concrete & Formwork Report\n" +
            "Net Volume ($count pcs): %.4f m³\n".format(netVol) +
            "Total Volume (incl. %.1f%% waste): %.4f m³\n".format(waste, totVol) +
            "Cement (grade %.0f): %.1f kg (%.1f bags of 50 kg)\n".format(cementGrade, cementKg, bags) +
            "Lateral Formwork Area: %.3f m²".format(formwork)
        }
    }

    fun calculateRebarBatch(linesRaw: String, waste: Double, lang: String): String {
        val isFa = lang == "fa"
        var netKg = 0.0
        var totalLen = 0.0
        val details = mutableListOf<String>()

        for (raw in linesRaw.lines()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.replace("*", ",").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 3) throw IllegalArgumentException(if (isFa) "فرمت هر خط: قطر(mm), طول(m), تعداد" else "Format: diameter_mm, length_m, count")
            val d = parts[0].toDouble()
            val len = parts[1].toDouble()
            val cnt = parts[2].toDouble().toInt()
            if (d <= 0 || len <= 0 || cnt <= 0) throw IllegalArgumentException(if (isFa) "مقادیر میلگرد باید مثبت باشند." else "Values must be positive.")
            val unitW = (PI * (d / 1000.0).pow(2) / 4.0) * STEEL_DENSITY
            val rowLen = len * cnt
            val rowW = rowLen * unitW
            totalLen += rowLen
            netKg += rowW
            details.add(if (isFa) "• نمره ${d.toInt()} | $cnt شاخه × ${len}m = %.2fm → %.2f kg".format(rowLen, rowW) else "• Ø${d.toInt()}mm | $cnt × ${len}m = %.2fm → %.2f kg".format(rowLen, rowW))
        }
        if (details.isEmpty()) throw IllegalArgumentException(if (isFa) "حداقل یک ردیف میلگرد وارد کنید." else "Enter at least one rebar row.")
        val totKg = netKg * (1.0 + waste / 100.0)
        return if (isFa) {
            "★ گزارش وزن و طول آرماتور (چگالی 7850 kg/m³)\n" +
            "مجموع طول: %.2f متر (%.2f شاخه ۱۲ متری)\n".format(totalLen, totalLen / 12.0) +
            "وزن خالص: %.2f kg (%.3f تن)\n".format(netKg, netKg / 1000.0) +
            "وزن کل با %.1f%% پرت: %.2f kg\n".format(waste, totKg) +
            details.joinToString("\n")
        } else {
            "★ Rebar Schedule Report\n" +
            "Total Length: %.2f m (%.2f bars of 12m)\n".format(totalLen, totalLen / 12.0) +
            "Net Weight: %.2f kg (%.3f tons)\n".format(netKg, netKg / 1000.0) +
            "Total Weight (incl. %.1f%% waste): %.2f kg\n".format(waste, totKg) +
            details.joinToString("\n")
        }
    }

    fun calculateMaterials(wLen: Double, wH: Double, openArea: Double, bLenCm: Double, bHCm: Double, paintCov: Double, waste: Double, lang: String): String {
        val isFa = lang == "fa"
        val gross = wLen * wH
        if (gross <= 0 || openArea < 0 || openArea >= gross) throw IllegalArgumentException(if (isFa) "ابعاد دیوار یا بازشو نامعتبر است." else "Invalid wall/opening dimensions.")
        val net = gross - openArea
        val unitArea = ((bLenCm + 1.5) / 100.0) * ((bHCm + 1.5) / 100.0)
        val blocks = ceil((net / unitArea) * (1.0 + waste / 100.0)).toInt()
        val tiles = net * (1.0 + waste / 100.0)
        val paintL = ((net * 2.0) / paintCov) * (1.0 + waste / 100.0)
        return if (isFa) {
            "★ برآورد مصالح ساختمانی\nمساحت ناخالص: %.2f m² | خالص: %.2f m²\n".format(gross, net) +
            "تعداد بلوک/آجر با پرت: $blocks عدد\n" +
            "کاشی/سرامیک مورد نیاز: %.2f m²\n".format(tiles) +
            "رنگ مورد نیاز (۲ دست): %.2f لیتر".format(paintL)
        } else {
            "★ Building Materials Takeoff\nGross: %.2f m² | Net: %.2f m²\n".format(gross, net) +
            "Blocks/Bricks (incl. waste): $blocks pcs\n" +
            "Tiles/Ceramic: %.2f m²\n".format(tiles) +
            "Paint (2 coats): %.2f Liters".format(paintL)
        }
    }

    fun calculateEarthwork(a1: Double, a2: Double, dist: Double, swell: Double, shrink: Double, lang: String): String {
        val isFa = lang == "fa"
        if (a1 < 0 || a2 < 0 || dist <= 0) throw IllegalArgumentException(if (isFa) "مقادیر مقطع و فاصله نامعتبر است." else "Invalid section areas or distance.")
        val bank = ((a1 + a2) / 2.0) * dist
        val am = ((sqrt(a1) + sqrt(a2)) / 2.0).pow(2)
        val prism = (dist / 6.0) * (a1 + 4.0 * am + a2)
        return if (isFa) {
            "★ محاسبات خاک‌برداری و خاک‌ریزی\n" +
            "حجم برجا (میانگین دو انتها): %.3f m³\n".format(bank) +
            "حجم دقیق منشوری (Prismoidal): %.3f m³\n".format(prism) +
            "حجم خاک‌برداری متورم (ضریب $swell): %.3f m³\n".format(bank * swell) +
            "حجم خاک‌ریزی کوبیده (ضریب $shrink): %.3f m³".format(bank * shrink)
        } else {
            "★ Earthwork Volume Report\n" +
            "Bank Volume (End-Area): %.3f m³\n".format(bank) +
            "Prismoidal Volume: %.3f m³\n".format(prism) +
            "Loose Haulage (Swell $swell): %.3f m³\n".format(bank * swell) +
            "Compacted Fill (Shrink $shrink): %.3f m³".format(bank * shrink)
        }
    }

    fun calculateSurveying(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double, polyRaw: String, lang: String): String {
        val isFa = lang == "fa"
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val hDist = hypot(dx, dy)
        val sDist = sqrt(dx * dx + dy * dy + dz * dz)
        val azDeg = (Math.toDegrees(atan2(dx, dy)) + 360.0) % 360.0
        val slopePct = if (hDist > 1e-12) (dz / hDist) * 100.0 else 0.0

        val sb = StringBuilder()
        if (isFa) {
            sb.append("★ گزارش نقشه‌برداری و نقشه‌کشی\n")
            sb.append("فاصله افقی (2D): %.4f m | فاصله مایل (3D): %.4f m\n".format(hDist, sDist))
            sb.append("اختلاف ارتفاع (ΔZ): %+.4f m | شیب: %+.3f%%\n".format(dz, slopePct))
            sb.append("آزیموت از شمال: %.4f° (%.4f گراد)\n".format(azDeg, azDeg * 400.0 / 360.0))
        } else {
            sb.append("★ Surveying & Drafting Report\n")
            sb.append("Horizontal Dist (2D): %.4f m | Slope Dist (3D): %.4f m\n".format(hDist, sDist))
            sb.append("Elevation Diff (ΔZ): %+.4f m | Grade: %+.3f%%\n".format(dz, slopePct))
            sb.append("Azimuth (from North): %.4f° (%.4f grad)\n".format(azDeg, azDeg * 400.0 / 360.0))
        }

        val pts = polyRaw.lines().mapNotNull { line ->
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#")) null
            else {
                val xy = t.split(",").mapNotNull { it.trim().toDoubleOrNull() }
                if (xy.size >= 2) Pair(xy[0], xy[1]) else null
            }
        }
        if (pts.size >= 3) {
            var sum = 0.0
            var perim = 0.0
            for (i in pts.indices) {
                val p1 = pts[i]
                val p2 = pts[(i + 1) % pts.size]
                sum += p1.first * p2.second - p2.first * p1.second
                perim += hypot(p2.first - p1.first, p2.second - p1.second)
            }
            val area = abs(sum) / 2.0
            sb.append(
                if (isFa) "مساحت زمین (${pts.size} رأس - گوس): %.4f m² | محیط: %.4f m".format(area, perim)
                else "Polygon Area (${pts.size} vertices): %.4f m² | Perimeter: %.4f m".format(area, perim)
            )
        }
        return sb.toString().trim()
    }

    fun calculateBeam(spanL: Double, udlW: Double, pointP: Double, distA: Double, modZ: Double, lang: String): String {
        val isFa = lang == "fa"
        if (spanL <= 0 || udlW < 0 || pointP < 0 || modZ <= 0) throw IllegalArgumentException(if (isFa) "پارامترهای تیر نامعتبر است." else "Invalid beam parameters.")
        if (pointP > 0 && (distA < 0 || distA > spanL)) throw IllegalArgumentException(if (isFa) "فاصله بار متمرکز باید بین 0 و L باشد." else "Point load position must be within [0, L].")

        val distB = spanL - distA
        val ra = (udlW * spanL / 2.0) + (pointP * distB / spanL)
        val rb = (udlW * spanL / 2.0) + (pointP * distA / spanL)
        val vMax = max(abs(ra), abs(rb))

        val candidates = mutableListOf(0.0, spanL)
        if (pointP > 0) candidates.add(distA)
        if (udlW > 1e-12) {
            val x1 = ra / udlW
            if (x1 in 0.0..(if (pointP > 0) distA else spanL)) candidates.add(x1)
            val x2 = (ra - pointP) / udlW
            if (pointP > 0 && x2 in distA..spanL) candidates.add(x2)
        }
        var mMax = 0.0
        for (x in candidates) {
            var m = ra * x - 0.5 * udlW * x * x
            if (pointP > 0 && x > distA) m -= pointP * (x - distA)
            if (m > mMax) mMax = m
        }
        val stressMpa = (mMax * 1000.0) / modZ
        return if (isFa) {
            "★ تحلیل مقدماتی تیر دوسر ساده (L = ${spanL}m)\n" +
            "واکنش تکیه‌گاه چپ (Ra): %.3f kN | راست (Rb): %.3f kN\n".format(ra, rb) +
            "حداکثر نیروی برشی (V_max): %.3f kN\n".format(vMax) +
            "حداکثر لنگر خمشی (M_max): %.3f kN·m\n".format(mMax) +
            "تنش خمشی حداکثر (σ = M/Z): %.2f MPa".format(stressMpa)
        } else {
            "★ Simply Supported Beam Analysis (L = ${spanL}m)\n" +
            "Left Reaction (Ra): %.3f kN | Right (Rb): %.3f kN\n".format(ra, rb) +
            "Max Shear (V_max): %.3f kN\n".format(vMax) +
            "Max Moment (M_max): %.3f kN·m\n".format(mMax) +
            "Max Bending Stress (σ = M/Z): %.2f MPa".format(stressMpa)
        }
    }
}
