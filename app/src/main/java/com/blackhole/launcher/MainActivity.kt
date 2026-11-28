package com.blackhole.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity(), SensorEventListener {

    private enum class Screen {
        HOME, DRAWER, CLOCK, QUICK_PANEL, SETTINGS
    }

    private lateinit var sensorManager: SensorManager
    private lateinit var page: LinearLayout

    private var currentScreen = Screen.HOME
    private var activityResumed = false
    private var compassLabel: TextView? = null
    private var homeClock: TextView? = null
    private var homeDate: TextView? = null
    private var detailClock: TextView? = null
    private var detailDate: TextView? = null
    private var brightnessBar: SeekBar? = null
    private var blackHoleView: BlackHoleView? = null
    private var animationEnabled = true
    private var currentPanelPage = 0
    private var rotationSensorAvailable = false

    private val preferences by lazy {
        getSharedPreferences("black_hole_preferences", MODE_PRIVATE)
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private val clockTicker = object : Runnable {
        override fun run() {
            updateClockLabels()
            if (activityResumed) {
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    private val panelPages = listOf(
        listOf("Wi-Fi", "Mobile network", "Bluetooth", "Torch"),
        listOf("Hotspot", "Auto rotate", "Airplane mode", "Sound"),
        listOf("Brightness", "Battery", "Display", "System settings")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        rotationSensorAvailable =
            sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null

        animationEnabled = preferences.getBoolean(KEY_ANIMATION_ENABLED, true)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = 0

        showHome()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private fun createPage(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(18))
            setBackgroundColor(Color.BLACK)
        }
    }

    private fun setScrollableContent(content: LinearLayout): ScrollView {
        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.BLACK)
            addView(content)
        }
        setContentView(scrollView)
        return scrollView
    }

    private fun makeLabel(
        value: String,
        sizeSp: Float,
        color: Int = Color.WHITE
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = sizeSp
            setTextColor(color)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
    }

    private fun makeButton(
        title: String,
        onTap: () -> Unit
    ): TextView {
        return makeLabel(title, 14f).apply {
            setPadding(dp(12), dp(13), dp(12), dp(13))
            background = GradientDrawable().apply {
                setColor(Color.rgb(5, 5, 5))
                setStroke(dp(1), Color.rgb(150, 150, 150))
                cornerRadius = dp(22).toFloat()
            }
            isClickable = true
            isFocusable = true
            contentDescription = title
            setOnClickListener { onTap() }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dp(5), 0, dp(5))
            }
        }
    }

    private fun showHome() {
        stopCompass()
        currentScreen = Screen.HOME

        page = createPage()
        page.addView(makeLabel("BLACK HOLE", 14f, Color.WHITE).apply { letterSpacing = 0.28f; setPadding(0, dp(4), 0, dp(4)) })

        val clockView = makeLabel(formatNow("hh:mm a"), 36f).apply {
            setPadding(0, dp(8), 0, 0)
            setOnClickListener { showClock() }
        }
        homeClock = clockView
        page.addView(clockView)

        val dateView = makeLabel(formatNow("EEEE, dd MMMM yyyy"), 13f, Color.GRAY).apply {
            setOnClickListener { showClock() }
        }
        homeDate = dateView
        page.addView(dateView)

        val holeView = BlackHoleView(this).apply {
            animationIsEnabled = animationEnabled
        }
        blackHoleView = holeView
        page.addView(
            holeView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(285)
            )
        )

        val compassView = makeLabel(
            if (rotationSensorAvailable) "COMPASS • waiting for sensor" else "COMPASS SENSOR NOT AVAILABLE",
            13f,
            Color.LTGRAY
        )
        compassLabel = compassView
        page.addView(compassView)

        page.addView(
            makeLabel("BRIGHTNESS", 11f, Color.GRAY).apply {
                setPadding(0, dp(14), 0, 0)
            }
        )

        val brightnessSlider = SeekBar(this).apply {
            max = 255
            progress = readCurrentBrightness()
            isEnabled = Settings.System.canWrite(this@MainActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) applySystemBrightness(progress)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        brightnessBar = brightnessSlider
        page.addView(
            brightnessSlider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        page.addView(
            makeButton(
                if (Settings.System.canWrite(this)) {
                    "BRIGHTNESS PERMISSION: ENABLED"
                } else {
                    "ALLOW SYSTEM BRIGHTNESS CONTROL"
                }
            ) {
                requestBrightnessPermission()
            }
        )

        page.addView(makeButton("⚙  SETTINGS") { showSettings() })
        page.addView(makeButton("↑  ALL APPLICATIONS") { showDrawer() })
        page.addView(makeButton("CONTROL CENTER  ⋮") { showQuickPanel() })

        val homeScroller = setScrollableContent(page)
        var touchStartY = 0f
        homeScroller.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    touchStartY = event.rawY
                }
                android.view.MotionEvent.ACTION_UP -> {
                    val swipeDistance = touchStartY - event.rawY
                    if (swipeDistance > dp(70) && currentScreen == Screen.HOME) {
                        showDrawer()
                    }
                }
            }
            false
        }
        updateClockLabels()
        updateCompassRegistration()
    }

    private fun formatNow(pattern: String): String {
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }

    private fun updateClockLabels() {
        val time = formatNow("hh:mm a")
        val date = formatNow("EEEE, dd MMMM yyyy")

        homeClock?.text = time
        homeDate?.text = date
        detailClock?.text = formatNow("hh:mm:ss a")
        detailDate?.text = date
    }

    private fun readCurrentBrightness(): Int {
        return try {
            Settings.System.getInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                128
            ).coerceIn(0, 255)
        } catch (_: Exception) {
            128
        }
    }

    private fun requestBrightnessPermission() {
        if (Settings.System.canWrite(this)) {
            Toast.makeText(this, "Brightness permission is already enabled.", Toast.LENGTH_SHORT).show()
            brightnessBar?.isEnabled = true
            return
        }

        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Open Android Settings and allow Modify system settings for this app.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun applySystemBrightness(value: Int) {
        if (!Settings.System.canWrite(this)) {
            brightnessBar?.isEnabled = false
            Toast.makeText(
                this,
                "First allow Modify system settings.",
                Toast.LENGTH_SHORT
            ).show()
            requestBrightnessPermission()
            return
        }

        val safeValue = value.coerceIn(1, 255)
        try {
            Settings.System.putInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val success = Settings.System.putInt(
                contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                safeValue
            )
            if (!success) {
                Toast.makeText(this, "Android did not accept the brightness change.", Toast.LENGTH_SHORT).show()
            }
        } catch (_: SecurityException) {
            Toast.makeText(this, "Brightness permission was denied.", Toast.LENGTH_LONG).show()
            brightnessBar?.isEnabled = false
        } catch (_: Exception) {
            Toast.makeText(this, "Could not change system brightness.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateCompassRegistration() {
        if (!activityResumed || currentScreen != Screen.HOME) {
            stopCompass()
            return
        }

        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            compassLabel?.text = "COMPASS SENSOR NOT AVAILABLE"
            return
        }

        sensorManager.unregisterListener(this)
        sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )
    }

    private fun stopCompass() {
        if (::sensorManager.isInitialized) {
            sensorManager.unregisterListener(this)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (currentScreen != Screen.HOME ||
            event.sensor.type != Sensor.TYPE_ROTATION_VECTOR
        ) {
            return
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientation)

        val azimuth = (
            Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f
        ) % 360f

        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val directionIndex = ((azimuth + 22.5f) / 45f).toInt() % 8
        val direction = directions[directionIndex]

        compassLabel?.text = "$direction  •  ${azimuth.roundToInt()}°"
        blackHoleView?.compassBearing = azimuth
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return

        if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            compassLabel?.text = "COMPASS • MOVE PHONE TO CALIBRATE"
        }
    }

    private fun showDrawer() {
        stopCompass()
        currentScreen = Screen.DRAWER

        page = createPage()
        page.addView(makeLabel("APPLICATIONS", 18f))
        page.addView(makeLabel("Installed apps", 11f, Color.GRAY))

        val grid = GridLayout(this).apply {
            columnCount = 3
            useDefaultMargins = false
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val appList = packageManager.queryIntentActivities(
            launcherIntent,
            PackageManager.MATCH_ALL
        ).filter {
            it.activityInfo.packageName != packageName
        }.distinctBy {
            it.activityInfo.packageName
        }.sortedBy {
            it.loadLabel(packageManager).toString().lowercase(Locale.getDefault())
        }

        if (appList.isEmpty()) {
            page.addView(makeLabel("No launchable apps found.", 13f, Color.GRAY))
        } else {
            appList.forEach { appInfo ->
                val appCell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(5), dp(12), dp(5), dp(12))

                    addView(
                        ImageView(this@MainActivity).apply {
                            setImageDrawable(appInfo.loadIcon(packageManager).mutate().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) })
                            contentDescription = appInfo.loadLabel(packageManager).toString()
                        },
                        LinearLayout.LayoutParams(dp(48), dp(48))
                    )

                    addView(
                        makeLabel(appInfo.loadLabel(packageManager).toString(), 11f).apply {
                            maxLines = 2
                            setPadding(0, dp(5), 0, 0)
                        }
                    )

                    setOnClickListener {
                        try {
                            val launchIntent = packageManager.getLaunchIntentForPackage(
                                appInfo.activityInfo.packageName
                            )
                            if (launchIntent != null) {
                                startActivity(launchIntent)
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Cannot open this app.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (_: Exception) {
                            Toast.makeText(
                                this@MainActivity,
                                "Could not launch this app.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                val cellParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                grid.addView(appCell, cellParams)
            }

            // The outer screen ScrollView handles vertical scrolling for the whole app grid.
            page.addView(grid)
        }

        page.addView(makeButton("← HOME") { showHome() })
        setScrollableContent(page)
    }

    private fun showClock() {
        stopCompass()
        currentScreen = Screen.CLOCK

        page = createPage()
        page.addView(makeLabel("CLOCK & DATE", 18f))

        val detailTimeView = makeLabel(formatNow("hh:mm:ss a"), 36f).apply {
            setPadding(0, dp(20), 0, dp(8))
        }
        detailClock = detailTimeView
        page.addView(detailTimeView)

        val detailDateView = makeLabel(formatNow("EEEE, dd MMMM yyyy"), 15f, Color.LTGRAY)
        detailDate = detailDateView
        page.addView(detailDateView)

        page.addView(makeButton("OPEN ANDROID DATE & TIME SETTINGS") {
            openSettingsAction(Settings.ACTION_DATE_SETTINGS)
        })

        page.addView(
            makeLabel(
                "The real system time is controlled by Android. Change it in Android Date & Time settings.",
                11f,
                Color.GRAY
            )
        )

        page.addView(makeButton("← HOME") { showHome() })
        setScrollableContent(page)
        updateClockLabels()
    }

    private fun showQuickPanel() {
        stopCompass()
        currentScreen = Screen.QUICK_PANEL
        currentPanelPage = currentPanelPage.coerceIn(0, 2)

        page = createPage()
        page.addView(makeLabel("CONTROL CENTER", 18f))
        renderPanelPage()
        setScrollableContent(page)
    }

    private fun renderPanelPage() {
        if (page.childCount > 1) {
            page.removeViews(1, page.childCount - 1)
        }

        page.addView(
            makeLabel("PAGE ${currentPanelPage + 1} / 3", 11f, Color.GRAY)
        )

        panelPages[currentPanelPage].forEach { controlName ->
            page.addView(makeButton(controlName) {
                handleSystemAction(controlName)
            })
        }

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        navigation.addView(
            makeButton("‹ PREVIOUS") {
                currentPanelPage = (currentPanelPage + 2) % 3
                renderPanelPage()
            },
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        navigation.addView(
            makeButton("NEXT ›") {
                currentPanelPage = (currentPanelPage + 1) % 3
                renderPanelPage()
            },
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        page.addView(navigation)
        page.addView(makeButton("← HOME") { showHome() })
    }

    private fun handleSystemAction(name: String) {
        when (name) {
            "Wi-Fi" -> openSettingsAction(Settings.ACTION_WIFI_SETTINGS)
            "Mobile network" -> openSettingsAction(Settings.ACTION_DATA_ROAMING_SETTINGS)
            "Bluetooth" -> openSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS)
            "Hotspot" -> openSettingsAction(Settings.ACTION_WIRELESS_SETTINGS)
            "Auto rotate", "Display" -> openSettingsAction(Settings.ACTION_DISPLAY_SETTINGS)
            "Airplane mode" -> openSettingsAction(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "Sound" -> openSettingsAction(Settings.ACTION_SOUND_SETTINGS)
            "Battery" -> openSettingsAction(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "System settings" -> openSettingsAction(Settings.ACTION_SETTINGS)
            "Brightness" -> {
                if (!Settings.System.canWrite(this)) {
                    requestBrightnessPermission()
                } else {
                    showHome()
                }
            }
            "Torch" -> Toast.makeText(
                this,
                "Direct torch switching is not included in this version. Use Android Quick Settings.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openSettingsAction(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "This settings page is not available on this device.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showSettings() {
        stopCompass()
        currentScreen = Screen.SETTINGS

        page = createPage()
        page.addView(makeLabel("BLACK HOLE SETTINGS", 18f))

        page.addView(
            makeButton(
                "BLACK HOLE ANIMATION: ${if (animationEnabled) "ON" else "OFF"}"
            ) {
                animationEnabled = !animationEnabled
                preferences.edit()
                    .putBoolean(KEY_ANIMATION_ENABLED, animationEnabled)
                    .apply()
                showSettings()
            }
        )

        page.addView(makeButton("MODIFY SYSTEM BRIGHTNESS PERMISSION") {
            requestBrightnessPermission()
        })

        page.addView(makeButton("NOTIFICATION ACCESS SETTINGS") {
            openSettingsAction(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        })

        page.addView(makeButton("WALLPAPER SETTINGS") {
            try {
                startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
            } catch (_: Exception) {
                Toast.makeText(this, "Wallpaper picker is unavailable.", Toast.LENGTH_SHORT).show()
            }
        })

        page.addView(makeButton("BATTERY SETTINGS") {
            openSettingsAction(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        })

        page.addView(makeButton("ANDROID SYSTEM SETTINGS") {
            openSettingsAction(Settings.ACTION_SETTINGS)
        })

        page.addView(
            makeLabel(
                "Android remains responsible for the secure lock screen, PIN, password and biometrics.",
                11f,
                Color.GRAY
            )
        )

        page.addView(makeButton("ABOUT BLACK HOLE LAUNCHER  •  1.0.1") {
            Toast.makeText(
                this,
                "Black Hole Launcher 1.0.1",
                Toast.LENGTH_LONG
            ).show()
        })

        page.addView(makeButton("← HOME") { showHome() })
        setScrollableContent(page)
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true

        mainHandler.removeCallbacks(clockTicker)
        mainHandler.post(clockTicker)

        brightnessBar?.let {
            it.isEnabled = Settings.System.canWrite(this)
            it.progress = readCurrentBrightness()
        }

        updateCompassRegistration()
    }

    override fun onPause() {
        activityResumed = false
        mainHandler.removeCallbacks(clockTicker)
        stopCompass()
        super.onPause()
    }

    @Deprecated("Deprecated in Android 13; kept for Android 12 compatibility.")
    override fun onBackPressed() {
        if (currentScreen != Screen.HOME) {
            showHome()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        stopCompass()
        super.onDestroy()
    }

    companion object {
        private const val KEY_ANIMATION_ENABLED = "animation_enabled"
    }
}
