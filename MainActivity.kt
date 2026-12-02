package com.stancode.lab

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import org.luaj.vm2.Globals
import org.luaj.vm2.LuaValue
import org.luaj.vm2.lib.jse.JsePlatform
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 18, 28)
    private val panel = Color.rgb(24, 35, 50)
    private val panel2 = Color.rgb(32, 47, 65)
    private val accent = Color.rgb(52, 145, 255)
    private val white = Color.rgb(238, 244, 252)
    private val muted = Color.rgb(151, 169, 190)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cpu: ChipInfo
    private lateinit var controller: PerformanceController
    private lateinit var root: LinearLayout
    private lateinit var editor: EditText
    private lateinit var console: TextView
    private lateinit var stats: TextView
    private lateinit var status: TextView
    private var selectedProfile = PerformanceProfile.BALANCED
    private var selectedFps = 120
    private var autoProfile = true
    private var thermalProtection = true

    private val metricsTask = object : Runnable {
        override fun run() { if (::stats.isInitialized) refreshMetrics(); handler.postDelayed(this, 3000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        cpu = CpuDetector.detect()
        controller = PerformanceController(this)
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        autoProfile = prefs.getBoolean("auto_profile", true)
        thermalProtection = prefs.getBoolean("thermal", true)
        selectedFps = prefs.getInt("fps", 120)
        selectedProfile = runCatching { PerformanceProfile.valueOf(prefs.getString("profile", "BALANCED")!!) }.getOrDefault(PerformanceProfile.BALANCED)
        if (autoProfile) selectedProfile = CpuDetector.recommendedProfile(cpu)
        buildShell()
        showHome()
    }

    override fun onResume() { super.onResume(); handler.removeCallbacks(metricsTask); handler.post(metricsTask) }
    override fun onPause() { handler.removeCallbacks(metricsTask); super.onPause() }

    private fun buildShell() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(28)) }
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun header(subtitle: String) {
        root.removeAllViews()
        root.addView(label("STAN  /  CODE LAB", 12f, accent, true))
        root.addView(label("StanCodeLab", 28f, white, true).apply { setPadding(0, dp(4), 0, 0) })
        root.addView(label(subtitle, 13f, muted).apply { setPadding(0, dp(3), 0, dp(14)) })
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(14)) }
        listOf("HOME", "EDITOR", "PERFORMANCE", "SETTINGS").forEach { name ->
            val b = TextView(this).apply {
                text = name; gravity = Gravity.CENTER; textSize = 9f; setTextColor(white)
                setPadding(dp(7), dp(12), dp(7), dp(12)); background = rounded(panel2, 12)
                setOnClickListener { when(name) { "HOME" -> showHome(); "EDITOR" -> showEditor(); "PERFORMANCE" -> showPerformance(); else -> showSettings() } }
            }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
            nav.addView(b, lp)
        }
        root.addView(nav)
    }

    private fun showHome() {
        header("Mobile development workspace")
        val c = card(); c.addView(label("YOUR WORKSPACE", 11f, accent, true)); c.addView(label("Build. Test. Improve.", 23f, white, true).apply { setPadding(0, dp(8), 0, dp(5)) })
        c.addView(label("A local Android coding workspace with a Lua editor, console and device performance tools.", 13f, muted)); root.addView(c)
        root.addView(section("DEVICE PROFILE")); val d = card()
        d.addView(label(cpu.label, 19f, white, true)); d.addView(label("${cpu.rawSoc}  •  ${cpu.hardware.ifBlank { "Hardware unavailable" }}", 12f, muted).apply { setPadding(0, dp(5), 0, 0) }); root.addView(d)
        root.addView(section("QUICK ACTIONS"))
        action("Open code editor", "Write and run Lua in a local sandbox") { showEditor() }
        action("Performance center", "Display modes, RAM, battery and thermal state") { showPerformance() }
        action("App settings", "Editor and safety preferences") { showSettings() }
        root.addView(label("Note: performance controls affect StanCodeLab only. They do not modify Roblox or other apps.", 12f, muted).apply { setPadding(0, dp(16), 0, 0) })
    }

    private fun showEditor() {
        header("Lua editor · local sandbox")
        val tools = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val save = smallButton("SAVE") { getSharedPreferences("stan_editor", MODE_PRIVATE).edit().putString("script", editor.text.toString()).apply(); appendConsole("Saved locally.") }
        val run = smallButton("RUN LUA") { runLua() }
        tools.addView(save, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) }); tools.addView(run, LinearLayout.LayoutParams(0, dp(46), 1f))
        root.addView(tools)
        editor = EditText(this).apply {
            setTextColor(white); setHintTextColor(muted); textSize = 14f; typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START; minLines = 14; setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(panel, 16); setHint("-- Write Lua code here\nprint('Hello from StanCodeLab')")
            setText(getSharedPreferences("stan_editor", MODE_PRIVATE).getString("script", "print('Hello from StanCodeLab')"))
        }
        root.addView(editor, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(310)).apply { topMargin = dp(12) })
        root.addView(section("CONSOLE"))
        console = label("Ready. Scripts run locally in a reduced Lua environment.", 12f, muted).apply { typeface = Typeface.MONOSPACE; minHeight = dp(90) }
        val cc = card(); cc.addView(console); root.addView(cc)
        root.addView(label("Lua file, OS, Java-bridge and package-loading libraries are disabled. This is not a hardened sandbox; run trusted scripts only. Saved scripts remain inside this app.", 11f, muted).apply { setPadding(0, dp(10), 0, 0) })
    }

    private fun runLua() {
        val source = editor.text.toString()
        console.text = "Running…"
        Thread {
            val output = StringBuilder()
            try {
                val globals: Globals = JsePlatform.standardGlobals()
                // Remove APIs that would let scripts access files, the OS, Java classes,
                // package loading, or debug internals. This is a reduced Lua environment,
                // not a hardened isolation boundary; users should still run trusted code only.
                listOf("io", "os", "luajava", "package", "debug", "dofile", "loadfile", "require")
                    .forEach { globals.set(it, LuaValue.NIL) }
                globals.set("print", object : org.luaj.vm2.lib.VarArgFunction() {
                    override fun invoke(args: org.luaj.vm2.Varargs): org.luaj.vm2.Varargs {
                        val line = (1..args.narg()).joinToString("\t") { args.arg(it).tojstring() }
                        output.append(line).append('\n')
                        return org.luaj.vm2.LuaValue.NONE
                    }
                })
                globals.load(source, "stan-script").call()
                if (output.isEmpty()) output.append("Script finished successfully (no output).")
            } catch (e: Exception) { output.append("Lua error: ").append(e.message ?: e.javaClass.simpleName) }
            runOnUiThread { if (::console.isInitialized) console.text = output.toString().take(6000) }
        }.start()
    }

    private fun appendConsole(line: String) { if (::console.isInitialized) console.text = "${console.text}\n$line" }

    private fun showPerformance() {
        header("Device-aware performance center")
        root.addView(section("DETECTED DEVICE")); val dc = card()
        dc.addView(label(cpu.label, 20f, white, true)); dc.addView(label("SoC: ${cpu.rawSoc}\nHardware: ${cpu.hardware.ifBlank { "Unavailable" }}", 12f, muted).apply { setPadding(0, dp(6), 0, 0) }); root.addView(dc)
        root.addView(section("PERFORMANCE PROFILE")); val pc = card()
        val auto = Switch(this).apply { text = "Automatic chipset profile"; setTextColor(white); isChecked = autoProfile; setOnCheckedChangeListener { _, v -> autoProfile = v; if(v) selectedProfile = CpuDetector.recommendedProfile(cpu); savePrefs(); showPerformance() } }; pc.addView(auto)
        val spinner = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, PerformanceProfile.entries.map { it.title }); isEnabled = !autoProfile; setSelection(PerformanceProfile.entries.indexOf(selectedProfile).coerceAtLeast(0)); onItemSelectedListener = object: AdapterView.OnItemSelectedListener { override fun onNothingSelected(p: AdapterView<*>?) {}; override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { selectedProfile = PerformanceProfile.entries[pos]; savePrefs() } } }; pc.addView(spinner); root.addView(pc)
        root.addView(section("DISPLAY REQUEST")); val fc = card()
        val rates = listOf("60 Hz", "90 Hz", "120 Hz", "144 Hz", "Maximum supported"); val vals = listOf(60,90,120,144,0)
        val fs = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, rates); setSelection(vals.indexOf(selectedFps).takeIf { it >= 0 } ?: 2); onItemSelectedListener = object: AdapterView.OnItemSelectedListener { override fun onNothingSelected(p: AdapterView<*>?) {}; override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { selectedFps = vals[pos]; savePrefs() } } }; fc.addView(fs)
        val thermal = Switch(this).apply { text = "Adaptive thermal protection"; setTextColor(white); isChecked = thermalProtection; setOnCheckedChangeListener { _, v -> thermalProtection = v; savePrefs() } }; fc.addView(thermal)
        fc.addView(label("Refresh-rate requests apply only to this app window. Android/OEM policy may override them.", 11f, muted)); root.addView(fc)
        root.addView(section("LIVE DEVICE STATUS")); val lc = card(); stats = label("Reading metrics…", 13f, white); lc.addView(stats); status = label("", 11f, muted).apply { setPadding(0, dp(8), 0, 0) }; lc.addView(status)
        lc.addView(smallButton("APPLY SETTINGS") { applyPerformance() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply { topMargin = dp(12) }); root.addView(lc); refreshMetrics()
    }

    private fun applyPerformance() {
        val max = controller.supportedRefreshRates().maxOrNull()?.toInt() ?: 60
        val requested = if(selectedFps == 0) max else selectedFps
        val cap = when(selectedProfile) { PerformanceProfile.POWER_SAVER -> 60; PerformanceProfile.BALANCED -> 90; else -> requested }
        val applied = controller.applyRefreshRequest(minOf(requested, cap), thermalProtection)
        if (::status.isInitialized) status.text = "Requested for this app: ${applied.toInt()} Hz. Android may choose another mode."
        savePrefs()
    }

    private fun refreshMetrics() {
        if (!::stats.isInitialized) return
        val s = controller.snapshot()
        stats.text = "Display: ${String.format(Locale.US, "%.1f", s.displayRate)} Hz\nSupported: ${s.supportedRates.joinToString { it.toInt().toString() }} Hz\nRAM available: ${s.memoryAvailableMb} / ${s.memoryTotalMb} MB\nBattery: ${s.batteryPercent?.let { "$it%" } ?: "Unavailable"}\nThermal: ${thermalLabel(s.thermalStatus)}\nBattery saver: ${if(s.powerSave) "ON" else "OFF"}"
    }

    private fun showSettings() {
        header("Application settings")
        val c = card(); c.addView(label("LOCAL DATA", 11f, accent, true)); c.addView(label("Editor contents are stored in this app's private preferences. No account or cloud sync is required.", 14f, white).apply { setPadding(0, dp(8), 0, dp(12)) })
        c.addView(smallButton("CLEAR SAVED SCRIPT") { getSharedPreferences("stan_editor", MODE_PRIVATE).edit().remove("script").apply(); Toast.makeText(this, "Saved script cleared", Toast.LENGTH_SHORT).show() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        root.addView(c)
        root.addView(section("ABOUT & LIMITATIONS")); val about = card(); about.addView(label("StanCodeLab 2.0 · development build", 16f, white, true)); about.addView(label("This app does not inject into Roblox, bypass anti-cheat, modify other apps, overclock CPU/GPU, or unlock another app's FPS. The Lua runner uses a reduced local environment, not a hardened security sandbox.", 12f, muted).apply { setPadding(0, dp(8), 0, 0) }); root.addView(about)
    }

    private fun savePrefs() { getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putBoolean("auto_profile", autoProfile).putBoolean("thermal", thermalProtection).putInt("fps", selectedFps).putString("profile", selectedProfile.name).apply() }
    private fun section(s: String) = label(s, 11f, accent, true).apply { setPadding(dp(2), dp(20), 0, dp(8)); letterSpacing = .12f }
    private fun card() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), dp(15), dp(15), dp(15)); background = rounded(panel, 17); layoutParams = LinearLayout.LayoutParams(-1, -2) }
    private fun action(title: String, desc: String, click: () -> Unit) { val c = card(); c.addView(label(title, 16f, white, true)); c.addView(label(desc, 12f, muted).apply { setPadding(0, dp(4), 0, dp(10)) }); c.addView(smallButton("OPEN") { click() }); val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }; root.addView(c, lp) }
    private fun smallButton(title: String, click: () -> Unit) = Button(this).apply { text = title; textSize = 11f; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(accent, 12); setOnClickListener { click() } }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply { text = value; textSize = size; setTextColor(color); if(bold) setTypeface(typeface, Typeface.BOLD); setLineSpacing(dp(2).toFloat(), 1f) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
