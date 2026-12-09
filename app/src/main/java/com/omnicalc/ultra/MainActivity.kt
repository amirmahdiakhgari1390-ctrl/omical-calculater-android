package com.omnicalc.ultra

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ListView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private lateinit var toolbar: Toolbar
    private lateinit var topMemText: TextView
    private lateinit var angleBtn: Button
    private lateinit var langBtn: Button

    // Containers for the Hamburger Menu Sections
    private lateinit var sectionScientific: View
    private lateinit var sectionGeometry: View
    private lateinit var sectionCivil: View
    private lateinit var sectionConverter: View
    private lateinit var sectionProgrammer: View
    private lateinit var sectionHistory: View
    private lateinit var sectionSettings: View
    private lateinit var sectionAbout: View

    private val sciEngine = ScientificEngine()
    private var currentExpr = ""
    private var lang = "fa"
    private var themeKey = "midnight"
    private var hapticEnabled = true
    private var autoRotate3D = true
    private var currentSectionId = R.id.nav_scientific

    data class HistRecord(val text: String, var fav: Boolean)
    private val historyList = mutableListOf<HistRecord>()

    private lateinit var geomView: InteractiveGeometryView
    private val animHandler = Handler(Looper.getMainLooper())
    private val animRunnable = object : Runnable {
        override fun run() {
            if (autoRotate3D && ::geomView.isInitialized && sectionGeometry.visibility == View.VISIBLE) {
                geomView.yaw += 0.03f
                geomView.invalidate()
            }
            animHandler.postDelayed(this, 40L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadPersistentData()
        applyLayoutDirection()
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        toolbar = findViewById(R.id.toolbar)
        topMemText = findViewById(R.id.top_mem_text)
        angleBtn = findViewById(R.id.btn_angle_mode)
        langBtn = findViewById(R.id.btn_lang_toggle)

        setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            android.R.string.ok, android.R.string.cancel
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        sectionScientific = findViewById(R.id.section_scientific)
        sectionGeometry = findViewById(R.id.section_geometry)
        sectionCivil = findViewById(R.id.section_civil)
        sectionConverter = findViewById(R.id.section_converter)
        sectionProgrammer = findViewById(R.id.section_programmer)
        sectionHistory = findViewById(R.id.section_history)
        sectionSettings = findViewById(R.id.section_settings)
        sectionAbout = findViewById(R.id.section_about)

        setupTopBarControls()
        setupHamburgerMenu()
        setupScientificSection()
        setupGeometrySection()
        setupCivilSection()
        setupConverterSection()
        setupProgrammerSection()
        setupHistorySection()
        setupSettingsSection()

        applyCurrentThemeAndLocalization()
        showSection(currentSectionId)
        animHandler.post(animRunnable)
    }

    private fun applyLayoutDirection() {
        window.decorView.layoutDirection = if (lang == "fa") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    }

    private fun loadPersistentData() {
        val prefs = getSharedPreferences("omnicalc_ultra_prefs", Context.MODE_PRIVATE)
        lang = prefs.getString("lang", "fa") ?: "fa"
        themeKey = prefs.getString("theme", "midnight") ?: "midnight"
        sciEngine.precision = prefs.getInt("precision", 8)
        sciEngine.scientificNotation = prefs.getBoolean("sci_notation", true)
        sciEngine.memory = prefs.getFloat("memory", 0f).toDouble()
        hapticEnabled = prefs.getBoolean("haptic", true)
        autoRotate3D = prefs.getBoolean("auto_rotate", true)

        historyList.clear()
        val rawJson = prefs.getString("history_json", "[]") ?: "[]"
        try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                historyList.add(HistRecord(obj.getString("text"), obj.optBoolean("fav", false)))
            }
        } catch (_: Exception) {
        }
    }

    private fun savePersistentData() {
        val prefs = getSharedPreferences("omnicalc_ultra_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray()
        historyList.take(300).forEach {
            val obj = JSONObject()
            obj.put("text", it.text)
            obj.put("fav", it.fav)
            arr.put(obj)
        }
        prefs.edit()
            .putString("lang", lang)
            .putString("theme", themeKey)
            .putInt("precision", sciEngine.precision)
            .putBoolean("sci_notation", sciEngine.scientificNotation)
            .putFloat("memory", sciEngine.memory.toFloat())
            .putBoolean("haptic", hapticEnabled)
            .putBoolean("auto_rotate", autoRotate3D)
            .putString("history_json", arr.toString())
            .apply()
    }

    private fun addHistory(text: String) {
        historyList.add(0, HistRecord(text, false))
        savePersistentData()
        refreshHistoryListView()
    }

    private fun vibrateClick() {
        if (!hapticEnabled) return
        try {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v?.vibrate(18)
            }
        } catch (_: Exception) {
        }
    }

    private fun copyText(txt: String) {
        vibrateClick()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("OmniCalc", txt))
        Toast.makeText(this, Localization.get(lang, "copied_msg"), Toast.LENGTH_SHORT).show()
    }

    private fun makeRoundedDrawable(fillColor: Int, strokeColor: Int, radiusDp: Float = 14f): GradientDrawable {
        val density = resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * density
            setColor(fillColor)
            setStroke((1.5f * density).toInt(), strokeColor)
        }
    }

    private fun setupTopBarControls() {
        findViewById<Button>(R.id.btn_wipe_mem).setOnClickListener {
            vibrateClick()
            sciEngine.memory = 0.0
            savePersistentData()
            updateMemLabel()
        }
        angleBtn.setOnClickListener {
            vibrateClick()
            val modes = listOf("DEG", "RAD", "GRAD")
            sciEngine.angleMode = modes[(modes.indexOf(sciEngine.angleMode) + 1) % modes.size]
            angleBtn.text = sciEngine.angleMode
        }
        langBtn.setOnClickListener {
            vibrateClick()
            lang = if (lang == "fa") "en" else "fa"
            savePersistentData()
            recreate()
        }
    }

    private fun updateMemLabel() {
        topMemText.text = "M: ${sciEngine.formatNumber(sciEngine.memory)}"
    }

    private fun setupHamburgerMenu() {
        navView.setNavigationItemSelectedListener { item ->
            vibrateClick()
            showSection(item.itemId)
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun showSection(menuId: Int) {
        currentSectionId = menuId
        sectionScientific.visibility = if (menuId == R.id.nav_scientific) View.VISIBLE else View.GONE
        sectionGeometry.visibility = if (menuId == R.id.nav_geometry) View.VISIBLE else View.GONE
        sectionCivil.visibility = if (menuId == R.id.nav_civil) View.VISIBLE else View.GONE
        sectionConverter.visibility = if (menuId == R.id.nav_converter) View.VISIBLE else View.GONE
        sectionProgrammer.visibility = if (menuId == R.id.nav_programmer) View.VISIBLE else View.GONE
        sectionHistory.visibility = if (menuId == R.id.nav_history) View.VISIBLE else View.GONE
        sectionSettings.visibility = if (menuId == R.id.nav_settings) View.VISIBLE else View.GONE
        sectionAbout.visibility = if (menuId == R.id.nav_about) View.VISIBLE else View.GONE

        val titleKey = when (menuId) {
            R.id.nav_scientific -> "nav_scientific"
            R.id.nav_geometry -> "nav_geometry"
            R.id.nav_civil -> "nav_civil"
            R.id.nav_converter -> "nav_converter"
            R.id.nav_programmer -> "nav_programmer"
            R.id.nav_history -> "nav_history"
            R.id.nav_settings -> "nav_settings"
            else -> "nav_about"
        }
        toolbar.title = Localization.get(lang, titleKey)
    }

    // ---------------- SECTION 1: SCIENTIFIC + QUICK ALGEBRA/STATS ----------------
    private fun setupScientificSection() {
        val exprTv = findViewById<TextView>(R.id.tv_expression)
        val resTv = findViewById<TextView>(R.id.tv_result)
        findViewById<Button>(R.id.btn_copy_sci).setOnClickListener { copyText(resTv.text.toString()) }

        val grid = findViewById<GridLayout>(R.id.sci_keypad_grid)
        val keys = listOf(
            listOf("MC", "MR", "M+", "M-", "(", ")", "C", "⌫"),
            listOf("sin", "cos", "tan", "π", "7", "8", "9", "÷"),
            listOf("asin", "acos", "atan", "e", "4", "5", "6", "×"),
            listOf("ln", "log", "√", "x^y", "1", "2", "3", "−"),
            listOf("n!", "1/x", "|x|", "%", "0", ".", "ANS", "+"),
            listOf("sinh", "cosh", "tanh", "x²", "x³", "∛", "nCr(", "=")
        )

        val t = ThemeManager.THEMES[themeKey]!!
        grid.removeAllViews()
        for (r in keys.indices) {
            for (c in keys[r].indices) {
                val label = keys[r][c]
                val btn = Button(this).apply {
                    text = label
                    textSize = 13f
                    isAllCaps = false
                    val (bg, fg) = when {
                        label == "=" -> Pair(t.btnEqBg, t.btnEqFg)
                        label in listOf("C", "⌫", "MC") -> Pair(t.btnClrBg, t.btnClrFg)
                        label in listOf("÷", "×", "−", "+") -> Pair(t.btnOpBg, t.btnOpFg)
                        label[0].isDigit() || label == "." -> Pair(t.btnNumBg, t.btnNumFg)
                        else -> Pair(t.btnSciBg, t.btnSciFg)
                    }
                    setTextColor(fg)
                    background = makeRoundedDrawable(bg, t.borderSubtle, 12f)
                    setOnClickListener {
                        vibrateClick()
                        when (label) {
                            "C" -> {
                                currentExpr = ""
                                exprTv.text = ""
                                resTv.text = "0"
                            }
                            "⌫" -> {
                                currentExpr = currentExpr.dropLast(1)
                                exprTv.text = currentExpr
                            }
                            "=" -> {
                                try {
                                    val ans = sciEngine.evaluate(currentExpr, lang)
                                    resTv.text = ans
                                    val rec = "$currentExpr = $ans"
                                    addHistory(rec)
                                    exprTv.text = rec
                                    currentExpr = ans
                                } catch (e: Exception) {
                                    resTv.text = e.message ?: "Error"
                                }
                            }
                            "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "ln", "log" -> {
                                currentExpr += "$label("
                                exprTv.text = currentExpr
                            }
                            "√" -> {
                                currentExpr += "sqrt("
                                exprTv.text = currentExpr
                            }
                            "∛" -> {
                                currentExpr += "cbrt("
                                exprTv.text = currentExpr
                            }
                            "x^y" -> {
                                currentExpr += "^"
                                exprTv.text = currentExpr
                            }
                            "x²" -> {
                                currentExpr += "^2"
                                exprTv.text = currentExpr
                            }
                            "x³" -> {
                                currentExpr += "^3"
                                exprTv.text = currentExpr
                            }
                            "n!" -> {
                                currentExpr += "fact("
                                exprTv.text = currentExpr
                            }
                            "1/x" -> {
                                currentExpr = if (currentExpr.isEmpty()) "1/(" else "1/($currentExpr)"
                                exprTv.text = currentExpr
                            }
                            "|x|" -> {
                                currentExpr += "abs("
                                exprTv.text = currentExpr
                            }
                            "MC" -> {
                                sciEngine.memory = 0.0
                                savePersistentData()
                                updateMemLabel()
                            }
                            "MR" -> {
                                currentExpr += sciEngine.formatNumber(sciEngine.memory)
                                exprTv.text = currentExpr
                            }
                            "M+" -> {
                                resTv.text.toString().toDoubleOrNull()?.let {
                                    sciEngine.memory += it
                                    savePersistentData()
                                    updateMemLabel()
                                }
                            }
                            "M-" -> {
                                resTv.text.toString().toDoubleOrNull()?.let {
                                    sciEngine.memory -= it
                                    savePersistentData()
                                    updateMemLabel()
                                }
                            }
                            else -> {
                                currentExpr += label
                                exprTv.text = currentExpr
                            }
                        }
                    }
                }
                val params = GridLayout.LayoutParams(GridLayout.spec(r, 1f), GridLayout.spec(c, 1f)).apply {
                    width = 0
                    height = (46 * resources.displayMetrics.density).toInt()
                    setMargins(4, 4, 4, 4)
                }
                grid.addView(btn, params)
            }
        }

        val toolSpinner = findViewById<Spinner>(R.id.spinner_adv_tool)
        val toolItems = if (lang == "fa") {
            listOf(
                "حل معادله درجه دوم (a, b, c)",
                "آمار (اعداد با کاما)",
                "ماتریس ۲×۲ (a11, a12, a21, a22)",
                "مشتق و انتگرال عددی (f(x), x0, a, b)"
            )
        } else {
            listOf(
                "Quadratic Eq (a, b, c)",
                "Statistics (comma-separated)",
                "2x2 Matrix (a11, a12, a21, a22)",
                "Calculus Deriv & Integral (f(x), x0, a, b)"
            )
        }
        toolSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, toolItems)
        val advInput = findViewById<EditText>(R.id.et_adv_input)
        val advOut = findViewById<TextView>(R.id.tv_adv_output)

        toolSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                advInput.setText(
                    when (pos) {
                        0 -> "1, -5, 6"
                        1 -> "12, 15, 18, 22, 25"
                        2 -> "4, 7, 2, 6"
                        else -> "x^2 + 3*x, 2, 0, 4"
                    }
                )
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btn_adv_solve).setOnClickListener {
            vibrateClick()
            try {
                val raw = advInput.text.toString()
                val res = when (toolSpinner.selectedItemPosition) {
                    0 -> {
                        val p = raw.split(",").map { it.trim().toDouble() }
                        sciEngine.solveQuadratic(p[0], p[1], p[2], lang)
                    }
                    1 -> sciEngine.computeStatistics(raw, lang)
                    2 -> {
                        val p = raw.split(",").map { it.trim().toDouble() }
                        sciEngine.solveMatrix2x2(p[0], p[1], p[2], p[3], lang)
                    }
                    else -> {
                        val p = raw.split(",").map { it.trim() }
                        sciEngine.numericalCalculus(p[0], p[1].toDouble(), p[2].toDouble(), p[3].toDouble(), lang)
                    }
                }
                advOut.text = res
                addHistory(res.lines().first())
            } catch (e: Exception) {
                advOut.text = "⚠ ${e.message}"
            }
        }
    }

    // ---------------- SECTION 2: SMART REVERSE GEOMETRY + 3D INTERACTIVE ----------------
    private fun setupGeometrySection() {
        geomView = findViewById(R.id.geom_canvas_view)
        val shapeSpinner = findViewById<Spinner>(R.id.spinner_geom_shape)
        val etR = findViewById<EditText>(R.id.et_geom_r)
        val etL = findViewById<EditText>(R.id.et_geom_l)
        val etW = findViewById<EditText>(R.id.et_geom_w)
        val etH = findViewById<EditText>(R.id.et_geom_h)
        val etArea = findViewById<EditText>(R.id.et_geom_area)
        val etVol = findViewById<EditText>(R.id.et_geom_vol)
        val outTv = findViewById<TextView>(R.id.tv_geom_result)

        findViewById<TextView>(R.id.tv_geom_hint).text = Localization.get(lang, "geom_hint")
        findViewById<Button>(R.id.btn_reset_3d).text = Localization.get(lang, "reset_cam")
        findViewById<Button>(R.id.btn_geom_solve).text = Localization.get(lang, "solve_btn")
        findViewById<Button>(R.id.btn_geom_clear).text = Localization.get(lang, "clear_btn")

        etR.hint = Localization.get(lang, "geom_hint_r_d")
        etL.hint = Localization.get(lang, "geom_hint_l_a")
        etW.hint = Localization.get(lang, "geom_hint_w_b")
        etH.hint = Localization.get(lang, "geom_hint_h_c")
        etArea.hint = Localization.get(lang, "geom_hint_area")
        etVol.hint = Localization.get(lang, "geom_hint_vol")

        val shapes = if (lang == "fa") {
            listOf(
                "دایره (2D)",
                "مستطیل (2D)",
                "مثلث - حاده و منفرجه (2D)",
                "ذوزنقه متساوی‌الساقین (2D)",
                "ذوزنقه عمومی (2D)",
                "کره (3D)",
                "استوانه (3D)",
                "مخروط (3D)",
                "مکعب (3D)",
                "مکعب مستطیل (3D)"
            )
        } else {
            listOf(
                "Circle (2D)",
                "Rectangle (2D)",
                "Triangle - Acute/Obtuse (2D)",
                "Isosceles Trapezoid (2D)",
                "General Trapezoid (2D)",
                "Sphere (3D)",
                "Cylinder (3D)",
                "Cone (3D)",
                "Cube (3D)",
                "Rectangular Prism (3D)"
            )
        }
        shapeSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, shapes)

        shapeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                geomView.shapeIndex = pos
                geomView.invalidate()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btn_reset_3d).setOnClickListener {
            vibrateClick()
            geomView.yaw = 0.55f
            geomView.pitch = 0.38f
            geomView.zoom = 1.0f
            geomView.invalidate()
        }

        findViewById<Button>(R.id.btn_geom_clear).setOnClickListener {
            vibrateClick()
            listOf(etR, etL, etW, etH, etArea, etVol).forEach { it.setText("") }
            geomView.dims = emptyMap()
            geomView.invalidate()
            outTv.text = ""
        }

        findViewById<Button>(R.id.btn_geom_solve).setOnClickListener {
            vibrateClick()
            val idx = shapeSpinner.selectedItemPosition
            val params = mutableMapOf<String, Double?>()
            val rv = etR.text.toString().toDoubleOrNull()
            val lv = etL.text.toString().toDoubleOrNull()
            val wv = etW.text.toString().toDoubleOrNull()
            val hv = etH.text.toString().toDoubleOrNull()
            val av = etArea.text.toString().toDoubleOrNull()
            val vv = etVol.text.toString().toDoubleOrNull()

            params["r"] = rv
            params["l"] = lv
            params["w"] = wv
            params["h"] = hv
            params["a"] = lv
            params["b"] = wv
            params["c"] = hv
            params["area"] = av
            params["vol"] = vv

            try {
                val sol = GeometryEngine.solve(idx, params, lang)
                outTv.text = sol.report
                geomView.dims = sol.values
                geomView.invalidate()
                addHistory(sol.report.lines().take(2).joinToString(" | "))
            } catch (e: Exception) {
                outTv.text = "⚠ ${e.message}"
            }
        }
    }

    // ---------------- SECTION 3: CIVIL ENGINEERING & SURVEYING ----------------
    private fun setupCivilSection() {
        val modSpinner = findViewById<Spinner>(R.id.spinner_civil_mod)
        val mods = if (lang == "fa") {
            listOf(
                "حجم بتن‌ریزی و پرت",
                "محاسبه وزن و طول میلگرد",
                "برآورد مصالح (بلوک، کاشی، رنگ)",
                "خاک‌برداری و خاک‌ریزی",
                "نقشه‌برداری (مختصات، آزیموت، مساحت زمین)",
                "تحلیل مقدماتی تیر ساده"
            )
        } else {
            listOf(
                "Concrete Volume & Waste",
                "Rebar Weight & Length",
                "Building Materials Takeoff",
                "Earthwork Excavation & Fill",
                "Surveying & Parcel Area",
                "Simply Supported Beam"
            )
        }
        modSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, mods)

        val et1 = findViewById<EditText>(R.id.et_civil_1)
        val et2 = findViewById<EditText>(R.id.et_civil_2)
        val et3 = findViewById<EditText>(R.id.et_civil_3)
        val et4 = findViewById<EditText>(R.id.et_civil_4)
        val et5 = findViewById<EditText>(R.id.et_civil_5)
        val etMulti = findViewById<EditText>(R.id.et_civil_multiline)
        val outTv = findViewById<TextView>(R.id.tv_civil_result)

        modSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                etMulti.visibility = if (pos == 1 || pos == 4) View.VISIBLE else View.GONE
                when (pos) {
                    0 -> {
                        et1.hint = "Length L (m)"; et1.setText("4.0")
                        et2.hint = "Width W (m)"; et2.setText("0.5")
                        et3.hint = "Height H (m)"; et3.setText("0.5")
                        et4.hint = "Count"; et4.setText("6")
                        et5.hint = "Waste %"; et5.setText("5")
                    }
                    1 -> {
                        et1.hint = "Waste %"; et1.setText("3")
                        et2.setText("0"); et3.setText("0"); et4.setText("0"); et5.setText("0")
                        etMulti.setText("16, 12, 8\n14, 6.5, 12\n10, 1.4, 35")
                    }
                    2 -> {
                        et1.hint = "Wall Length (m)"; et1.setText("6.0")
                        et2.hint = "Wall Height (m)"; et2.setText("3.0")
                        et3.hint = "Openings (m²)"; et3.setText("2.4")
                        et4.hint = "Paint Cov (m²/L)"; et4.setText("10")
                        et5.hint = "Waste %"; et5.setText("7")
                    }
                    3 -> {
                        et1.hint = "Area A1 (m²)"; et1.setText("18.5")
                        et2.hint = "Area A2 (m²)"; et2.setText("24.0")
                        et3.hint = "Distance (m)"; et3.setText("20.0")
                        et4.hint = "Swell"; et4.setText("1.25")
                        et5.hint = "Shrink"; et5.setText("0.90")
                    }
                    4 -> {
                        et1.hint = "X1 (m)"; et1.setText("100")
                        et2.hint = "Y1 (m)"; et2.setText("200")
                        et3.hint = "Z1 (m)"; et3.setText("1250.4")
                        et4.hint = "X2 (m)"; et4.setText("145")
                        et5.hint = "Y2 (m)"; et5.setText("260")
                        etMulti.setText("0, 0\n25, 0\n25, 18\n0, 18")
                    }
                    5 -> {
                        et1.hint = "Span L (m)"; et1.setText("6.0")
                        et2.hint = "UDL w (kN/m)"; et2.setText("12.0")
                        et3.hint = "Point Load P (kN)"; et3.setText("20.0")
                        et4.hint = "Pos a (m)"; et4.setText("2.5")
                        et5.hint = "Modulus Z (cm³)"; et5.setText("250")
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btn_civil_calc).setOnClickListener {
            vibrateClick()
            try {
                val v1 = et1.text.toString().toDoubleOrNull() ?: 0.0
                val v2 = et2.text.toString().toDoubleOrNull() ?: 0.0
                val v3 = et3.text.toString().toDoubleOrNull() ?: 0.0
                val v4 = et4.text.toString().toDoubleOrNull() ?: 0.0
                val v5 = et5.text.toString().toDoubleOrNull() ?: 0.0
                val rep = when (modSpinner.selectedItemPosition) {
                    0 -> CivilEngineeringEngine.calculateConcrete(v1, v2, v3, v4.toInt(), v5, 350.0, lang)
                    1 -> CivilEngineeringEngine.calculateRebarBatch(etMulti.text.toString(), v1, lang)
                    2 -> CivilEngineeringEngine.calculateMaterials(v1, v2, v3, 40.0, 20.0, v4, v5, lang)
                    3 -> CivilEngineeringEngine.calculateEarthwork(v1, v2, v3, v4, v5, lang)
                    4 -> CivilEngineeringEngine.calculateSurveying(v1, v2, v3, v4, v5, v3 + 2.7, etMulti.text.toString(), lang)
                    else -> CivilEngineeringEngine.calculateBeam(v1, v2, v3, v4, v5, lang)
                }
                outTv.text = rep
                addHistory(rep.lines().take(2).joinToString(" | "))
            } catch (e: Exception) {
                outTv.text = "⚠ ${e.message}"
            }
        }
    }

    // ---------------- SECTION 4: UNIT CONVERTER ----------------
    private fun setupConverterSection() {
        val catSpin = findViewById<Spinner>(R.id.spinner_conv_cat)
        val fromSpin = findViewById<Spinner>(R.id.spinner_conv_from)
        val toSpin = findViewById<Spinner>(R.id.spinner_conv_to)
        val inputEt = findViewById<EditText>(R.id.et_conv_val)
        val outTv = findViewById<TextView>(R.id.tv_conv_out)

        val cats = if (lang == "fa") UnitConverterEngine.CATEGORIES_FA else UnitConverterEngine.CATEGORIES_EN
        catSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cats)

        fun updateUnits() {
            val units = UnitConverterEngine.getUnits(catSpin.selectedItemPosition).map {
                if (lang == "fa") it.labelFa else it.labelEn
            }
            fromSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, units)
            toSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, units)
            if (units.size > 1) toSpin.setSelection(1)
        }

        fun runConv() {
            val v = inputEt.text.toString().toDoubleOrNull()
            if (v == null) {
                outTv.text = "—"
                return
            }
            try {
                val res = UnitConverterEngine.convert(
                    catSpin.selectedItemPosition,
                    fromSpin.selectedItemPosition,
                    toSpin.selectedItemPosition,
                    v,
                    lang
                )
                val unitLabel = toSpin.selectedItem?.toString() ?: ""
                outTv.text = "${sciEngine.formatNumber(res)}  $unitLabel"
            } catch (e: Exception) {
                outTv.text = "⚠ ${e.message}"
            }
        }

        catSpin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                updateUnits()
                runConv()
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        val recalcListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                runConv()
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        fromSpin.onItemSelectedListener = recalcListener
        toSpin.onItemSelectedListener = recalcListener
        inputEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = runConv()
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
        findViewById<Button>(R.id.btn_conv_swap).setOnClickListener {
            vibrateClick()
            val f = fromSpin.selectedItemPosition
            fromSpin.setSelection(toSpin.selectedItemPosition)
            toSpin.setSelection(f)
            runConv()
        }
        updateUnits()
    }

    // ---------------- SECTION 5: PROGRAMMER BASE CONVERTER ----------------
    private fun setupProgrammerSection() {
        val inputEt = findViewById<EditText>(R.id.et_prog_input)
        val decTv = findViewById<TextView>(R.id.tv_prog_dec)
        val hexTv = findViewById<TextView>(R.id.tv_prog_hex)
        val octTv = findViewById<TextView>(R.id.tv_prog_oct)
        val binTv = findViewById<TextView>(R.id.tv_prog_bin)

        fun updateBases() {
            val raw = inputEt.text.toString().trim()
            try {
                val n = when {
                    raw.startsWith("0x", true) -> raw.substring(2).toLong(16)
                    raw.startsWith("0b", true) -> raw.substring(2).toLong(2)
                    raw.startsWith("0o", true) -> raw.substring(2).toLong(8)
                    else -> raw.toLong(10)
                }
                decTv.text = "DEC: $n"
                hexTv.text = "HEX: 0x${n.toString(16).uppercase()}"
                octTv.text = "OCT: 0o${n.toString(8)}"
                binTv.text = "BIN: 0b${n.toString(2)}"
            } catch (_: Exception) {
                decTv.text = "DEC: —"
                hexTv.text = "HEX: —"
                octTv.text = "OCT: —"
                binTv.text = "BIN: —"
            }
        }
        inputEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = updateBases()
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
        updateBases()
    }

    // ---------------- SECTION 6: SEARCHABLE HISTORY & FAVORITES ----------------
    private lateinit var histListView: ListView
    private lateinit var histSearchEt: EditText
    private lateinit var favOnlyCb: CheckBox
    private val filteredIndices = mutableListOf<Int>()

    private fun setupHistorySection() {
        histListView = findViewById(R.id.lv_history)
        histSearchEt = findViewById(R.id.et_hist_search)
        favOnlyCb = findViewById(R.id.cb_fav_only)

        histSearchEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = refreshHistoryListView()
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })
        favOnlyCb.setOnCheckedChangeListener { _, _ -> refreshHistoryListView() }

        histListView.setOnItemClickListener { _, _, pos, _ ->
            if (pos < filteredIndices.size) {
                val realIdx = filteredIndices[pos]
                historyList[realIdx].fav = !historyList[realIdx].fav
                savePersistentData()
                refreshHistoryListView()
            }
        }
        histListView.setOnItemLongClickListener { _, _, pos, _ ->
            if (pos < filteredIndices.size) {
                val realIdx = filteredIndices[pos]
                historyList.removeAt(realIdx)
                savePersistentData()
                refreshHistoryListView()
            }
            true
        }
        findViewById<Button>(R.id.btn_hist_clear).setOnClickListener {
            vibrateClick()
            historyList.clear()
            savePersistentData()
            refreshHistoryListView()
        }
        findViewById<Button>(R.id.btn_hist_export).setOnClickListener {
            vibrateClick()
            val body = historyList.joinToString("\n") { (if (it.fav) "★ " else "• ") + it.text }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
            }
            startActivity(Intent.createChooser(sendIntent, "OmniCalc History"))
        }
        refreshHistoryListView()
    }

    private fun refreshHistoryListView() {
        if (!::histListView.isInitialized) return
        val q = histSearchEt.text.toString().trim().lowercase()
        val favOnly = favOnlyCb.isChecked
        filteredIndices.clear()
        val display = mutableListOf<String>()
        for (i in historyList.indices) {
            val item = historyList[i]
            if (favOnly && !item.fav) continue
            if (q.isNotEmpty() && !item.text.lowercase().contains(q)) continue
            filteredIndices.add(i)
            display.add((if (item.fav) "⭐ " else "• ") + item.text)
        }
        histListView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, display)
    }

    // ---------------- SECTION 7: SETTINGS & THEMES ----------------
    private fun setupSettingsSection() {
        val themeSpin = findViewById<Spinner>(R.id.spinner_theme)
        val themeKeys = listOf("midnight", "nordic", "emerald", "solar", "royal")
        val themeLabels = themeKeys.map { Localization.get(lang, "theme_$it") }
        themeSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeLabels)
        themeSpin.setSelection(themeKeys.indexOf(themeKey).coerceAtLeast(0))

        themeSpin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val chosen = themeKeys[pos]
                if (chosen != themeKey) {
                    themeKey = chosen
                    savePersistentData()
                    recreate()
                }
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        val precSeek = findViewById<SeekBar>(R.id.seek_precision)
        val precTv = findViewById<TextView>(R.id.tv_prec_val)
        precSeek.progress = sciEngine.precision
        precTv.text = "${Localization.get(lang, "prec_label")} ${sciEngine.precision}"
        precSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val p = progress.coerceAtLeast(2)
                sciEngine.precision = p
                precTv.text = "${Localization.get(lang, "prec_label")} $p"
                savePersistentData()
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val cbSci = findViewById<CheckBox>(R.id.cb_sci_not).apply { isChecked = sciEngine.scientificNotation }
        val cbHap = findViewById<CheckBox>(R.id.cb_haptic).apply { isChecked = hapticEnabled }
        val cbAnim = findViewById<CheckBox>(R.id.cb_anim).apply { isChecked = autoRotate3D }

        cbSci.setOnCheckedChangeListener { _, b ->
            sciEngine.scientificNotation = b
            savePersistentData()
        }
        cbHap.setOnCheckedChangeListener { _, b ->
            hapticEnabled = b
            savePersistentData()
        }
        cbAnim.setOnCheckedChangeListener { _, b ->
            autoRotate3D = b
            savePersistentData()
        }
    }

    private fun applyCurrentThemeAndLocalization() {
        val t = ThemeManager.THEMES[themeKey]!!
        drawerLayout.setBackgroundColor(t.bgMain)
        toolbar.setBackgroundColor(t.bgSecondary)
        toolbar.setTitleTextColor(t.accent)
        navView.setBackgroundColor(t.bgSecondary)
        geomView.theme = t

        langBtn.text = if (lang == "fa") "EN" else "فا"
        angleBtn.text = sciEngine.angleMode
        updateMemLabel()

        val menu = navView.menu
        menu.findItem(R.id.nav_scientific).title = Localization.get(lang, "nav_scientific")
        menu.findItem(R.id.nav_geometry).title = Localization.get(lang, "nav_geometry")
        menu.findItem(R.id.nav_civil).title = Localization.get(lang, "nav_civil")
        menu.findItem(R.id.nav_converter).title = Localization.get(lang, "nav_converter")
        menu.findItem(R.id.nav_programmer).title = Localization.get(lang, "nav_programmer")
        menu.findItem(R.id.nav_history).title = Localization.get(lang, "nav_history")
        menu.findItem(R.id.nav_settings).title = Localization.get(lang, "nav_settings")
        menu.findItem(R.id.nav_about).title = Localization.get(lang, "nav_about")
        findViewById<TextView>(R.id.tv_about_title).text = Localization.get(lang, "about_full_title")
        findViewById<TextView>(R.id.tv_about_body).text = Localization.get(lang, "about_full_body")
    }
}
