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
    private var selectedCategory = "Todas"
    private var query = ""
    private var skin = "Dark Classic"
    private var wallpaper = "Auto"
    private var customWallpaperUri: String? = null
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
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = TextView(this).apply {
            text = "🧸  RETRO ANIME TV"
            textSize = 24f
            setTextColor(palette[1])
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(actionButton("Fondos") { chooseWallpaper() })
        header.addView(actionButton("Skins") { chooseSkin() }, LinearLayout.LayoutParams(-2, dp(44)).apply { leftMargin = dp(8) })
        header.addView(actionButton("⚙") { showDiagnostics() }, LinearLayout.LayoutParams(dp(48), dp(44)).apply { leftMargin = dp(8) })
        root.addView(header)

        title = TextView(this).apply {
            text = "Tu universo, en pantalla grande"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette[1])
            setPadding(0, dp(22), 0, dp(3))
        }
        root.addView(title)
        subtitle = TextView(this).apply {
            text = "${apps.size} aplicaciones disponibles  •  Control remoto listo"
            textSize = 14f
            setTextColor(palette[2])
            setPadding(0, 0, 0, dp(14))
        }
        root.addView(subtitle)

        search = EditText(this).apply {
            hint = "Buscar aplicaciones…"
            textSize = 17f
            setSingleLine(true)
            setTextColor(palette[1])
            setHintTextColor(palette[1].withAlpha(130))
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(palette[3], dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s?.toString().orEmpty(); renderApps() }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val categories = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, dp(8)) }
        listOf("Todas", "Favoritas", "Multimedia", "Juegos", "Herramientas").forEach { cat ->
            categories.addView(actionButton(cat) { selectedCategory = cat; renderApps() }, LinearLayout.LayoutParams(-2, dp(42)).apply { rightMargin = dp(8) })
        }
        root.addView(categories)
        val scroll = ScrollView(this).apply { isFillViewport = true; overScrollMode = View.OVER_SCROLL_NEVER }
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(4), 0, dp(16)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val footer = TextView(this).apply {
            text = "OK: abrir  •  Mantén pulsado: opciones  •  ⚙ Ajustes del sistema"
            textSize = 12f
            setTextColor(palette[1].withAlpha(170))
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(footer)
        setContentView(root)
        renderApps()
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
                val uri = Uri.parse(customWallpaperUri)
                contentResolver.openInputStream(uri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    if (bitmap != null) return BitmapDrawable(resources, bitmap).apply { gravity = Gravity.FILL }
                }
            } catch (_: Exception) {
                prefs.edit().remove("custom_wallpaper_uri").putString("wallpaper", "Auto").apply()
                wallpaper = "Auto"
                customWallpaperUri = null
            }
        }
        val colors = when (wallpaper) {
            "Sakura" -> intArrayOf(Color.rgb(82, 39, 83), Color.rgb(205, 91, 151), Color.rgb(255, 211, 229))
            "Magical" -> intArrayOf(Color.rgb(28, 20, 76), Color.rgb(93, 54, 143), Color.rgb(241, 137, 205))
            "Shonen" -> intArrayOf(Color.rgb(10, 28, 61), Color.rgb(27, 87, 137), Color.rgb(242, 105, 57))
            "Ronin" -> intArrayOf(Color.rgb(5, 25, 31), Color.rgb(14, 76, 77), Color.rgb(22, 150, 132))
            "Retro" -> intArrayOf(Color.rgb(43, 25, 76), Color.rgb(151, 55, 105), Color.rgb(245, 139, 74))
            "Dark" -> intArrayOf(Color.rgb(10, 12, 22), Color.rgb(24, 22, 39), Color.rgb(39, 34, 57))
            else -> when (skin) {
                "Sakura Dream" -> intArrayOf(Color.rgb(83, 43, 78), Color.rgb(178, 83, 139), Color.rgb(255, 205, 225))
                "Magical Pop" -> intArrayOf(Color.rgb(35, 23, 68), Color.rgb(86, 48, 128), Color.rgb(181, 85, 157))
                "Neo Shōnen" -> intArrayOf(Color.rgb(18, 31, 51), Color.rgb(27, 72, 111), Color.rgb(150, 66, 65))
                "Cyber Ronin" -> intArrayOf(Color.rgb(7, 24, 28), Color.rgb(13, 69, 68), Color.rgb(26, 119, 105))
                else -> intArrayOf(Color.rgb(15, 13, 28), Color.rgb(31, 25, 48), Color.rgb(55, 37, 67))
            }
        }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            gradientType = GradientDrawable.LINEAR_GRADIENT
        }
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
        var row = newAppRow()
        filtered.forEachIndexed { index, app ->
            val tile = appTile(app)
            row.addView(tile, LinearLayout.LayoutParams(dp(142), dp(132)).apply { rightMargin = dp(12); bottomMargin = dp(12) })
            if ((index + 1) % 5 == 0) {
                content.addView(row)
                row = newAppRow()
            }
        }
        if (row.childCount > 0) content.addView(row)
    }

    private fun newAppRow() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun appTile(app: TvApp): View {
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
                v.animate().scaleX(if (hasFocus) 1.055f else 1f).scaleY(if (hasFocus) 1.055f else 1f).setDuration(130).start()
                v.elevation = if (hasFocus) dp(8).toFloat() else 0f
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
    private fun saveLists() { prefs.edit().putStringSet("favorites", favorites.toSet()).putStringSet("hidden", hidden.toSet()).apply() }
}
