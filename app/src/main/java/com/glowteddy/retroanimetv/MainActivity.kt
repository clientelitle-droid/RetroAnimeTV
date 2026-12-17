package com.glowteddy.retroanimetv

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import kotlin.math.max

class MainActivity : Activity() {
    private data class TvApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable?)
    private val prefs by lazy { getSharedPreferences("retro_tv", MODE_PRIVATE) }
    private val apps = mutableListOf<TvApp>()
    private val favorites = linkedSetOf<String>()
    private val hidden = linkedSetOf<String>()
    private val tileCache = mutableMapOf<String, View>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var searchRenderTask: Runnable? = null
    private var selectedCategory = "Todas"
    private var query = ""
    private var skin = "Dark Classic"
    private var wallpaper = "Auto"
    private var customWallpaperUri: String? = null
    private var showHero = true
    private var showFavorites = true
    private var showSearch = true
    private var showCategories = true
    private var showFooter = true
    private val wallpaperRequestCode = 7412
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private lateinit var title: TextView
    private lateinit var subtitle: TextView
    private lateinit var palette: IntArray

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        favorites.addAll(prefs.getStringSet("favorites", emptySet()) ?: emptySet())
        hidden.addAll(prefs.getStringSet("hidden", emptySet()) ?: emptySet())
        skin = prefs.getString("skin", "Dark Classic") ?: "Dark Classic"
        wallpaper = prefs.getString("wallpaper", "Auto") ?: "Auto"
        customWallpaperUri = prefs.getString("custom_wallpaper_uri", null)
        showHero = prefs.getBoolean("show_hero", true)
        showFavorites = prefs.getBoolean("show_favorites", true)
        showSearch = prefs.getBoolean("show_search", true)
        showCategories = prefs.getBoolean("show_categories", true)
        showFooter = prefs.getBoolean("show_footer", true)
        loadApps()
        buildHome()
    }

    private fun loadApps() {
        apps.clear()
        val found = linkedMapOf<String, TvApp>()
        val intents = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        intents.forEach { intent ->
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL).forEach { info ->
                val pkg = info.activityInfo.packageName
                if (pkg != packageName && !found.containsKey(pkg)) {
                    val label = info.loadLabel(packageManager)?.toString() ?: pkg
                    found[pkg] = TvApp(label, pkg, info.loadIcon(packageManager))
                }
            }
        }
        apps.addAll(found.values.sortedBy { it.label.lowercase() })
    }

    private fun colors() {
        palette = when (skin) {
            "Sakura Dream" -> intArrayOf(Color.rgb(255,235,245), Color.rgb(72,39,70), Color.rgb(218,91,157), Color.rgb(255,255,255))
            "Magical Pop" -> intArrayOf(Color.rgb(35,23,68), Color.WHITE, Color.rgb(255,190,65), Color.rgb(67,44,111))
            "Neo Shōnen" -> intArrayOf(Color.rgb(18,31,51), Color.WHITE, Color.rgb(255,105,65), Color.rgb(30,53,82))
            "Cyber Ronin" -> intArrayOf(Color.rgb(12,25,29), Color.rgb(223,255,245), Color.rgb(40,220,180), Color.rgb(20,48,50))
            else -> intArrayOf(Color.rgb(25,20,43), Color.WHITE, Color.rgb(241,117,184), Color.rgb(45,36,69))
        }
    }

    private fun buildHome() {
        colors()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(34), dp(22), dp(34), dp(18))
            background = createWallpaperDrawable()
            isFocusable = true
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "🧸  RETRO ANIME TV"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.06f
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(actionButton("Fondos") { chooseWallpaper() })
        header.addView(actionButton("Skins") { chooseSkin() }, LinearLayout.LayoutParams(-2, dp(44)).apply { leftMargin = dp(8) })
        header.addView(actionButton("⚙") { showCustomization() }, LinearLayout.LayoutParams(dp(48), dp(44)).apply { leftMargin = dp(8) })
        root.addView(header)

        val page = ScrollView(this).apply { isFillViewport = true; overScrollMode = View.OVER_SCROLL_NEVER }
        val pageContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(22), 0, dp(18))
        }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(26), dp(20), dp(26), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.argb(225, 12, 12, 28), Color.argb(175, 34, 20, 48), Color.argb(55, 34, 20, 48))
            ).apply { cornerRadius = dp(22).toFloat() }
        }
        hero.addView(TextView(this).apply {
            text = "TU UNIVERSO,\nEN PANTALLA GRANDE"
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setShadowLayer(7f, 0f, 2f, Color.BLACK)
        })
        hero.addView(TextView(this).apply {
            text = "${apps.size} aplicaciones • Tu colección, a tu manera"
            textSize = 14f
            setTextColor(Color.rgb(245, 224, 240))
            setPadding(0, dp(8), 0, dp(12))
        })
        hero.addView(actionButton("EXPLORAR  ›") {
            selectedCategory = "Todas"
            query = ""
            search.setText("")
            content.requestFocus()
        })
        if (showHero) pageContent.addView(hero, LinearLayout.LayoutParams(-1, dp(170)).apply { bottomMargin = dp(22) })

        if (showFavorites && favorites.isNotEmpty()) {
            sectionHeading(pageContent, "ACCESO RÁPIDO", "Tus aplicaciones favoritas")
            val favScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
            }
            val favRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            apps.filter { it.packageName in favorites && it.packageName !in hidden }.forEach { app ->
                favRow.addView(appTile(app, compact = true), LinearLayout.LayoutParams(dp(160), dp(138)).apply { rightMargin = dp(12) })
            }
            favScroll.addView(favRow)
            pageContent.addView(favScroll, LinearLayout.LayoutParams(-1, dp(148)).apply { bottomMargin = dp(20) })
        }

        sectionHeading(pageContent, "BIBLIOTECA", "${apps.count { it.packageName !in hidden }} aplicaciones")
        search = EditText(this).apply {
            hint = "⌕   Buscar aplicaciones…"
            textSize = 16f
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = rounded(Color.argb(170, 16, 15, 32), dp(14))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    searchRenderTask?.let(mainHandler::removeCallbacks)
                    searchRenderTask = Runnable { renderApps() }
                    mainHandler.postDelayed(searchRenderTask!!, 110L)
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        if (showSearch) pageContent.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(12) })

        val categories = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(12))
        }
        listOf("Todas", "Favoritas", "Multimedia", "Juegos", "Herramientas").forEach { cat ->
            categories.addView(actionButton(cat) { selectedCategory = cat; renderApps() },
                LinearLayout.LayoutParams(-2, dp(40)).apply { rightMargin = dp(8) })
        }
        if (showCategories) pageContent.addView(categories)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(18))
        }
        pageContent.addView(content)
        page.addView(pageContent)
        root.addView(page, LinearLayout.LayoutParams(-1, 0, 1f))
        if (showFooter) root.addView(TextView(this).apply {
            text = "CONTROL REMOTO  •  OK: ABRIR  •  MANTENER OK: OPCIONES"
            textSize = 10f
            letterSpacing = 0.08f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(10), 0, 0)
        })
        setContentView(root)
        renderApps()
    }

    private fun sectionHeading(parent: LinearLayout, heading: String, detail: String) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        line.addView(TextView(this).apply {
            text = heading
            textSize = 14f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        line.addView(TextView(this).apply {
            text = detail
            textSize = 12f
            setTextColor(Color.LTGRAY)
        })
        parent.addView(line)
    }

    private fun chooseWallpaper() {
        val options = arrayOf(
            "Automático (según skin)",
            "Sakura: jardín de pétalos",
            "Magical: cielo de fantasía",
            "Shōnen: energía y aventura",
            "Ronin: neón japonés",
            "Retro: atardecer arcade",
            "Oscuro: noche minimalista",
            "Elegir imagen de galería"
        )
        AlertDialog.Builder(this)
            .setTitle("Fondos de pantalla")
            .setItems(options) { _, which ->
                if (which == options.lastIndex) {
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "image/*"
                    }
                    try { startActivityForResult(intent, wallpaperRequestCode) }
                    catch (_: Exception) { Toast.makeText(this, "No se pudo abrir la galería", Toast.LENGTH_SHORT).show() }
                } else {
                    wallpaper = when (which) {
                        0 -> "Auto"
                        1 -> "Sakura"
                        2 -> "Magical"
                        3 -> "Shonen"
                        4 -> "Ronin"
                        5 -> "Retro"
                        else -> "Dark"
                    }
                    customWallpaperUri = null
                    prefs.edit().putString("wallpaper", wallpaper).remove("custom_wallpaper_uri").apply()
                    buildHome()
                }
            }.show()
    }

    @Deprecated("Deprecated in Android API; retained for Android 5+ compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == wallpaperRequestCode && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                contentResolver.takePersistableUriPermission(uri, flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
                customWallpaperUri = uri.toString()
                wallpaper = "Custom"
                prefs.edit().putString("wallpaper", wallpaper)
                    .putString("custom_wallpaper_uri", customWallpaperUri).apply()
                buildHome()
            } catch (_: Exception) {
                Toast.makeText(this, "No se pudo guardar esa imagen. Prueba con otra.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createWallpaperDrawable(): android.graphics.drawable.Drawable {
        if (wallpaper == "Custom" && !customWallpaperUri.isNullOrBlank()) {
            try {
                contentResolver.openInputStream(Uri.parse(customWallpaperUri))?.use { stream ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(stream, null, bounds)
                    val targetWidth = resources.displayMetrics.widthPixels.coerceAtLeast(1)
                    val targetHeight = resources.displayMetrics.heightPixels.coerceAtLeast(1)
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= targetWidth &&
                        bounds.outHeight / (sample * 2) >= targetHeight) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bitmap = contentResolver.openInputStream(Uri.parse(customWallpaperUri))?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    }
                    if (bitmap != null) return BitmapDrawable(resources, bitmap).apply { gravity = Gravity.FILL }
                }
            } catch (_: Exception) {
                prefs.edit().remove("custom_wallpaper_uri").putString("wallpaper", "Auto").apply()
                wallpaper = "Auto"
                customWallpaperUri = null
            }
        }
        val drawableId = when (wallpaper) {
            "Sakura" -> R.drawable.wallpaper_sakura
            "Magical" -> R.drawable.wallpaper_magical
            "Shonen" -> R.drawable.wallpaper_shonen
            "Ronin" -> R.drawable.wallpaper_ronin
            "Retro" -> R.drawable.wallpaper_retro
            "Dark" -> R.drawable.wallpaper_dark
            else -> when (skin) {
                "Sakura Dream" -> R.drawable.wallpaper_sakura
                "Magical Pop" -> R.drawable.wallpaper_magical
                "Neo Shōnen" -> R.drawable.wallpaper_shonen
                "Cyber Ronin" -> R.drawable.wallpaper_ronin
                else -> R.drawable.wallpaper_dark
            }
        }
        @Suppress("DEPRECATION")
        return resources.getDrawable(drawableId)
    }

    private fun renderApps() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val filtered = apps.filter { app ->
            app.packageName !in hidden &&
            (query.isBlank() || app.label.contains(query, true)) &&
            when (selectedCategory) {
                "Favoritas" -> app.packageName in favorites
                "Multimedia" -> matches(app, listOf("tv","video","media","iptv","music","youtube","netflix","player"))
                "Juegos" -> matches(app, listOf("game","juego","play"))
                "Herramientas" -> matches(app, listOf("settings","file","manager","browser","tool"))
                else -> true
            }
        }.sortedWith(compareBy<TvApp> { if (it.packageName in favorites) 0 else 1 }.thenBy { it.label.lowercase() })
        if (filtered.isEmpty()) {
            content.addView(TextView(this).apply { text = "No hay aplicaciones en esta sección."; textSize = 18f; setTextColor(palette[1]); setPadding(dp(12), dp(25), 0, 0) })
            return
        }
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        val columns = when {
            screenWidthDp >= 1200 -> 6
            screenWidthDp >= 900 -> 5
            screenWidthDp >= 650 -> 4
            else -> 3
        }
        val sidePadding = 68
        val tileGap = 12
        val tileWidth = ((screenWidthDp - sidePadding - tileGap * (columns - 1)) / columns).coerceAtLeast(104)
        var row = newAppRow()
        filtered.forEachIndexed { index, app ->
            val tile = appTile(app)
            row.addView(tile, LinearLayout.LayoutParams(dp(tileWidth), dp(142)).apply {
                rightMargin = if ((index + 1) % columns == 0 || index == filtered.lastIndex) 0 else dp(tileGap)
                bottomMargin = dp(12)
            })
            if ((index + 1) % columns == 0) {
                content.addView(row)
                row = newAppRow()
            }
        }
        if (row.childCount > 0) content.addView(row)
    }

    private fun newAppRow() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun appTile(app: TvApp, compact: Boolean = false): View {
        val cacheKey = app.packageName + if (compact) ":compact" else ":grid"
        val cached = tileCache[cacheKey]
        if (cached != null) {
            (cached.parent as? ViewGroup)?.removeView(cached)
            ((cached as? ViewGroup)?.getChildAt(1) as? TextView)?.text =
                (if (app.packageName in favorites) "★ " else "") + app.label
            return cached
        }
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = rounded(Color.argb(190, 17, 15, 34), dp(18))
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnFocusChangeListener { v, hasFocus ->
                v.background = GradientDrawable().apply {
                    setColor(if (hasFocus) Color.argb(238, 74, 43, 94) else Color.argb(190, 17, 15, 34))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(if (hasFocus) 3 else 1), if (hasFocus) Color.rgb(255, 190, 225) else Color.argb(70, 255, 255, 255))
                }
                v.animate().cancel()
                v.animate().scaleX(if (hasFocus) 1.025f else 1f).scaleY(if (hasFocus) 1.025f else 1f)
                    .setDuration(110).start()
                v.elevation = if (hasFocus) dp(5).toFloat() else 0f
            }
            setOnClickListener { launch(app) }
            setOnLongClickListener { appOptions(app); true }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(app.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        tile.addView(icon, LinearLayout.LayoutParams(dp(54), dp(54)))
        tile.addView(TextView(this).apply {
            text = (if (app.packageName in favorites) "★ " else "") + app.label
            textSize = 13f
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, dp(7), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
        tileCache[cacheKey] = tile
        return tile
    }

    private fun appOptions(app: TvApp) {
        val options = arrayOf(
            if (app.packageName in favorites) "Quitar de favoritas" else "Añadir a favoritas",
            if (app.packageName in hidden) "Mostrar aplicación" else "Ocultar aplicación",
            "Información de la aplicación"
        )
        AlertDialog.Builder(this).setTitle(app.label).setItems(options) { _, which ->
            when (which) {
                0 -> { if (!favorites.add(app.packageName)) favorites.remove(app.packageName); saveLists(); renderApps() }
                1 -> { if (!hidden.add(app.packageName)) hidden.remove(app.packageName); saveLists(); renderApps() }
                2 -> startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${app.packageName}")))
            }
        }.show()
    }

    private fun launch(app: TvApp) {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent != null) try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "No se pudo abrir ${app.label}", Toast.LENGTH_SHORT).show()
        } else Toast.makeText(this, "Esta aplicación no ofrece un acceso directo compatible.", Toast.LENGTH_SHORT).show()
    }

    private fun chooseSkin() {
        val skins = arrayOf("Sakura Dream", "Magical Pop", "Neo Shōnen", "Cyber Ronin", "Dark Classic")
        AlertDialog.Builder(this).setTitle("Elige tu apariencia").setSingleChoiceItems(skins, skins.indexOf(skin).coerceAtLeast(0)) { dialog, which ->
            skin = skins[which]
            prefs.edit().putString("skin", skin).apply()
            dialog.dismiss()
            buildHome()
        }.setNegativeButton("Cancelar", null).show()
    }

    private fun showCustomization() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(4))
        }
        val switches = listOf(
            Triple("show_hero", "Banner principal", showHero),
            Triple("show_favorites", "Fila de favoritos", showFavorites),
            Triple("show_search", "Buscador", showSearch),
            Triple("show_categories", "Categorías rápidas", showCategories),
            Triple("show_footer", "Ayuda del control remoto", showFooter)
        )
        val boxes = mutableListOf<Pair<String, CheckBox>>()
        switches.forEach { (key, label, enabled) ->
            val check = CheckBox(this).apply {
                text = label
                textSize = 15f
                setTextColor(Color.WHITE)
                isChecked = enabled
                buttonTintList = android.content.res.ColorStateList.valueOf(palette[2])
            }
            panel.addView(check)
            boxes.add(key to check)
        }
        AlertDialog.Builder(this)
            .setTitle("Personalizar pantalla")
            .setView(panel)
            .setPositiveButton("Guardar") { _, _ ->
                boxes.forEach { (key, check) -> prefs.edit().putBoolean(key, check.isChecked).apply() }
                showHero = boxes.first { it.first == "show_hero" }.second.isChecked
                showFavorites = boxes.first { it.first == "show_favorites" }.second.isChecked
                showSearch = boxes.first { it.first == "show_search" }.second.isChecked
                showCategories = boxes.first { it.first == "show_categories" }.second.isChecked
                showFooter = boxes.first { it.first == "show_footer" }.second.isChecked
                buildHome()
            }
            .setNegativeButton("Cancelar", null)
            .setNeutralButton("Diagnóstico") { _, _ -> showDiagnostics() }
            .show()
    }

    private fun showDiagnostics() {
        val metrics = resources.displayMetrics
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val memory = android.app.ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)
        val text = "Equipo: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nAndroid: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\nResolución lógica: ${metrics.widthPixels} × ${metrics.heightPixels}\nDensidad: ${metrics.densityDpi} dpi\nRAM total: ${memory.totalMem / 1024 / 1024} MB\nRAM disponible: ${memory.availMem / 1024 / 1024} MB\nAplicaciones detectadas: ${apps.size}"
        AlertDialog.Builder(this).setTitle("Diagnóstico del dispositivo").setMessage(text).setPositiveButton("Cerrar", null).setNeutralButton("Ajustes del sistema") { _, _ -> openSystemSettings() }.show()
    }

    private fun openSystemSettings() {
        try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        catch (_: Exception) { Toast.makeText(this, "Ajustes no disponibles", Toast.LENGTH_SHORT).show() }
    }

    private fun actionButton(label: String, action: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(palette[1])
        setPadding(dp(14), 0, dp(14), 0)
        isFocusable = true
        isClickable = true
        background = rounded(palette[3], dp(10))
        setOnFocusChangeListener { v, focus -> v.background = rounded(if (focus) palette[2] else palette[3], dp(10)) }
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun Int.withAlpha(alpha: Int): Int = Color.argb(alpha.coerceIn(0,255), Color.red(this), Color.green(this), Color.blue(this))
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matches(app: TvApp, words: List<String>) = words.any { app.label.contains(it, true) || app.packageName.contains(it, true) }
    override fun onDestroy() {
        searchRenderTask?.let(mainHandler::removeCallbacks)
        super.onDestroy()
    }

    private fun saveLists() { prefs.edit().putStringSet("favorites", favorites.toSet()).putStringSet("hidden", hidden.toSet()).apply() }
}
