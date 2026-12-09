package com.omnicalc.ultra

object Localization {
    private val EN = mapOf(
        "app_name" to "OmniCalc Ultra v5.0",
        "subtitle" to "Scientific, Geometry, Civil & Surveying",
        "nav_scientific" to "Scientific & Algebra",
        "nav_geometry" to "Smart Geometry (2D & 3D)",
        "nav_civil" to "Civil & Surveying",
        "nav_converter" to "Unit Converter (SI / IEC)",
        "nav_programmer" to "Programmer (DEC/HEX/OCT/BIN)",
        "nav_history" to "Saved History & Favorites",
        "nav_settings" to "Settings & Themes",
        "nav_about" to "About Us",
        "copy_btn" to "Copy",
        "copied_msg" to "Copied to clipboard!",
        "wipe_mem" to "Wipe M",
        "solve_btn" to "Calculate & Solve",
        "clear_btn" to "Clear Fields",
        "reset_cam" to "Reset 3D View",
        "geom_hint" to "Leave unknown fields blank! Fill in known values (e.g. Area + Side, or Volume + Height) to reverse-solve missing dimensions. Ambiguous triangles display both acute and obtuse solutions.",
        "geom_hint_r_d" to "Radius (r) or Diameter (d)",
        "geom_hint_l_a" to "Length (l) or Side a",
        "geom_hint_w_b" to "Width (w) or Side b",
        "geom_hint_h_c" to "Height (h) or Side c",
        "geom_hint_area" to "Area (A)",
        "geom_hint_vol" to "Volume (V)",
        "civil_disclaimer" to "Engineering Notice: Preliminary estimation only. Does not replace stamped designs by a licensed civil/structural engineer.",
        "search_hint" to "Search saved history...",
        "fav_only" to "Favorites Only",
        "clear_hist" to "Wipe All History",
        "export_hist" to "Share / Export",
        "lang_label" to "Language / زبان:",
        "theme_label" to "Color Theme:",
        "prec_label" to "Decimal Precision:",
        "sci_not_label" to "Scientific Notation for extreme values",
        "haptic_label" to "Haptic Vibration on Keypress",
        "anim_label" to "Auto-Rotate 3D Wireframe Models",
        "theme_midnight" to "Midnight Cyberpunk (Neon Dark)",
        "theme_nordic" to "Nordic Frost (Light)",
        "theme_emerald" to "Emerald Matrix (Forest Dark)",
        "theme_solar" to "Solar Amber (Warm Dark)",
        "theme_royal" to "Royal Obsidian & Gold",
        "about_full_title" to "About OmniCalc Ultra v5.0",
        "about_full_body" to """OmniCalc Ultra v5.0 is a comprehensive scientific, algebraic, geometric, surveying, and civil engineering calculator built for high accuracy and everyday technical work.

• Scientific & Algebra Engine:
  Supports arithmetic with consistent percentage rules (50%, 200*10%, 200+10%, 200-10%), DEG / RAD / GRAD trigonometry and inverse/hyperbolic functions, logarithms, factorials, combinations (nCr), memory (M), ANS, quadratic equations (real & complex roots), statistics (mean, median, variance, standard deviation), 2x2 matrix determinant & inverse, and numerical derivatives & Simpson integrals.

• Smart Reverse Geometry & Interactive 3D View:
  Solves missing dimensions from partial inputs across 2D shapes and 3D solids, detects ambiguous acute/obtuse triangle cases, separates isosceles from general trapezoids, and renders dimension-scaled 2D/3D wireframes with touch rotation and pinch zoom.

• Civil Engineering & Surveying:
  Includes concrete volume & cement bag estimation with waste factor, multi-line rebar weight & length schedules (7850 kg/m³), wall/block/tile/paint takeoffs, prismoidal & end-area earthwork volumes, surveying coordinates/azimuth/slope/Shoelace parcel area, and preliminary simply-supported beam analysis.

• Unit Converter, Programmer Mode & Local Storage:
  Converts length, mass, temperature (with absolute-zero validation), area, volume, speed, pressure, force, and separate IEC (1024) vs SI (1000) storage units, plus DEC/HEX/OCT/BIN base conversion and local persistent history & favorites."""
    )

    private val FA = mapOf(
        "app_name" to "امنی‌کلک اولترا نسخه ۵",
        "subtitle" to "مهندسی، هندسه هوشمند، عمران و نقشه‌برداری",
        "nav_scientific" to "ماشین حساب مهندسی و جبر",
        "nav_geometry" to "هندسه هوشمند (دو و سه‌بعدی)",
        "nav_civil" to "مهندسی عمران و نقشه‌کشی",
        "nav_converter" to "تبدیل واحدها (SI و IEC)",
        "nav_programmer" to "مبنای برنامه‌نویسی",
        "nav_history" to "تاریخچه و منتخب‌ها",
        "nav_settings" to "تنظیمات و پوسته‌ها",
        "nav_about" to "درباره ما",
        "copy_btn" to "کپی پاسخ",
        "copied_msg" to "در حافظه کپی شد!",
        "wipe_mem" to "پاک کردن M",
        "solve_btn" to "محاسبه دقیق و نمایش مراحل",
        "clear_btn" to "پاک کردن فیلدها",
        "reset_cam" to "بازنشانی زاویه سه‌بعدی",
        "geom_hint" to "هر کدام از ابعاد را که ندارید خالی بگذارید! با وارد کردن مقادیر معلوم (مثلاً مساحت + ضلع یا حجم + ارتفاع)، مجهولات همراه با فرمول و هر دو حالت حاده/منفرجه مثلث محاسبه می‌شوند.",
        "geom_hint_r_d" to "شعاع (r) یا قطر (d)",
        "geom_hint_l_a" to "طول (l) یا ضلع اول (a)",
        "geom_hint_w_b" to "عرض (w) یا ضلع دوم (b)",
        "geom_hint_h_c" to "ارتفاع (h) یا ضلع سوم (c)",
        "geom_hint_area" to "مساحت (A)",
        "geom_hint_vol" to "حجم (V)",
        "civil_disclaimer" to "تذکر فنی: نتایج این بخش برای برآورد و کنترل مقدماتی است و جایگزین دفترچه محاسبات مهندس دارای پروانه اشتغال نیست.",
        "search_hint" to "جست‌وجو در تاریخچه...",
        "fav_only" to "فقط موارد منتخب (ستاره‌دار)",
        "clear_hist" to "حذف کل تاریخچه",
        "export_hist" to "اشتراک‌گذاری گزارش",
        "lang_label" to "زبان برنامه / Language:",
        "theme_label" to "انتخاب پوسته رنگی:",
        "prec_label" to "دقت ارقام اعشار:",
        "sci_not_label" to "نمایش نماد علمی برای اعداد بسیار بزرگ/کوچک",
        "haptic_label" to "لرزش لمسی هنگام فشردن دکمه‌ها",
        "anim_label" to "چرخش خودکار مدل‌های سه‌بعدی",
        "theme_midnight" to "سایبرپانک نیمه‌شب (تیره نئونی)",
        "theme_nordic" to "یخبندان نوردیک (روشن مدرن)",
        "theme_emerald" to "ماتریکس زمردی (سبز عمیق)",
        "theme_solar" to "کهربای خورشیدی (گرم و تیره)",
        "theme_royal" to "سلطنتی مشکی و طلایی",
        "about_full_title" to "درباره ماشین حساب امنی‌کلک اولترا (OmniCalc Ultra v5.0)",
        "about_full_body" to """ماشین حساب امنی‌کلک اولترا نسخه ۵.۰ یک مجموعه جامع محاسبات علمی، جبری، هندسی، نقشه‌برداری و مهندسی عمران است که با تمرکز بر دقت ریاضی، شفافیت فرمول‌ها و کاربری روان در فارسی و انگلیسی طراحی شده است.

• موتور محاسبات مهندسی و جبر:
  پشتیبانی از چهار عمل اصلی با رفتار دقیق و قابل پیش‌بینی درصد (50%، 200*10%، 200+10% و 200-10%)، توابع مثلثاتی، معکوس و هایپربولیک در سه حالت درجه (DEG)، رادیان (RAD) و گراد (GRAD)، لگاریتم، فاکتوریل، ترکیب (nCr)، حافظه دائمی (M)، پاسخ قبلی (ANS)، حل معادله درجه دوم (ریشه‌های حقیقی و مختلط)، محاسبات آماری (میانگین، میانه، واریانس و انحراف معیار)، ماتریس ۲×۲ (دترمینان و وارون ماتریس) و مشتق و انتگرال عددی سیمپسون.

• هندسه هوشمند (حل معکوس) و نمایشگر تعاملی سه‌بعدی:
  امکان وارد کردن مقادیر معلوم و محاسبه خودکار مجهولات برای اشکال دو بعدی و احجام سه بعدی، تشخیص دوحالته بودن مثلث در حالت دو ضلع و مساحت (زاویه حاده و منفرجه)، تفکیک ذوزنقه متساوی‌الساقین از ذوزنقه عمومی و رسم مدل سه‌بعدی و دوبعدی هماهنگ با ابعاد با قابلیت چرخش لمسی و بزرگ‌نمایی.

• مهندسی عمران و نقشه‌کشی:
  محاسبه حجم بتن‌ریزی و مقدار سیمان با درصد پرت، محاسبه چندردیفه وزن و طول میلگرد بر اساس چگالی استاندارد فولاد (7850 kg/m³)، برآورد بلوک/آجر، کاشی و رنگ، محاسبه حجم خاک‌برداری و خاک‌ریزی به روش میانگین دو مقطع و منشوری، محاسبات مختصات، آزیموت و مساحت چندضلعی زمین در نقشه‌برداری، و تحلیل مقدماتی تیر دوسر ساده.

• تبدیل واحد، مبنای برنامه‌نویسی و ذخیره‌سازی محلی:
  تبدیل دقیق طول، جرم، دما (با کنترل صفر مطلق)، مساحت، حجم، سرعت، فشار و نیروی مهندسی، تفکیک واحدهای باینری IEC (مبنای ۱۰۲۴) از ده‌دهی SI (مبنای ۱۰۰۰)، تبدیل مبناهای DEC، HEX، OCT و BIN و ذخیره دائمی تاریخچه و موارد ستاره‌دار در حافظه داخلی دستگاه."""
    )

    fun get(lang: String, key: String): String {
        val map = if (lang == "fa") FA else EN
        return map[key] ?: EN[key] ?: key
    }
}
