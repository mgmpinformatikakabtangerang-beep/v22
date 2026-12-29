package com.endang.scannerobdii.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.endang.scannerobdii.MainActivity

class MinimalHudOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var hudView: View? = null
    private var tvBadge: TextView? = null
    private var tvRpm: TextView? = null
    private var tvSpeed: TextView? = null
    private var tvCoolant: TextView? = null
    private var tvVolt: TextView? = null
    private var tvFuelTank: TextView? = null
    private var tvOdo: TextView? = null
    private var tvTrip: TextView? = null
    private var tvFuelUsed: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            createOverlayView()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val status = intent?.getStringExtra(EXTRA_STATUS)
        if (!status.isNullOrBlank()) {
            tvBadge?.text = status
            tvBadge?.setTextColor(
                if (status == "OBD") Color.parseColor("#76FF03") else Color.parseColor("#00E5FF")
            )
        }
        intent?.getStringExtra(EXTRA_RPM)?.let { tvRpm?.text = it }
        intent?.getStringExtra(EXTRA_SPEED)?.let { tvSpeed?.text = it }
        intent?.getStringExtra(EXTRA_COOLANT)?.let { tvCoolant?.text = it }
        intent?.getStringExtra(EXTRA_VOLT)?.let { tvVolt?.text = it }
        intent?.getStringExtra(EXTRA_FUEL_TANK)?.let { tvFuelTank?.text = it }
        intent?.getStringExtra(EXTRA_ODO)?.let { tvOdo?.text = it }
        intent?.getStringExtra(EXTRA_TRIP)?.let { tvTrip?.text = it }
        intent?.getStringExtra(EXTRA_FUEL_USED)?.let { tvFuelUsed?.text = it }
        return START_STICKY
    }

    private fun createMetricColumn(labelText: String, initialValue: String): Pair<LinearLayout, TextView> {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(12, 2, 12, 2)
        }
        val lbl = TextView(this).apply {
            text = labelText
            setTextColor(Color.parseColor("#90A4AE"))
            textSize = 9f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
        }
        val valView = TextView(this).apply {
            text = initialValue
            setTextColor(Color.WHITE)
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
        }
        col.addView(lbl)
        col.addView(valView)
        return Pair(col, valView)
    }

    private fun createDivider(): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, 28).apply {
                setMargins(2, 0, 2, 0)
            }
            setBackgroundColor(Color.parseColor("#3300E5FF"))
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        if (hudView != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#E60B121D"))
            cornerRadius = 22f
            setStroke(2, Color.parseColor("#00E5FF"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(14, 8, 14, 8)
        }

        val badge = TextView(this).apply {
            text = "OBD"
            setTextColor(Color.parseColor("#76FF03"))
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setPadding(6, 0, 10, 0)
        }
        tvBadge = badge
        container.addView(badge)
        container.addView(createDivider())

        val (rpmCol, rpmVal) = createMetricColumn("RPM", "--")
        tvRpm = rpmVal
        container.addView(rpmCol)
        container.addView(createDivider())

        val (spdCol, spdVal) = createMetricColumn("KEC", "-- km/h")
        tvSpeed = spdVal
        container.addView(spdCol)
        container.addView(createDivider())

        val (cltCol, cltVal) = createMetricColumn("SUHU", "-- °C")
        tvCoolant = cltVal
        container.addView(cltCol)
        container.addView(createDivider())

        val (vltCol, vltVal) = createMetricColumn("AKI", "-- V")
        tvVolt = vltVal
        container.addView(vltCol)
        container.addView(createDivider())

        val (tankCol, tankVal) = createMetricColumn("TANGKI", "-- L")
        tvFuelTank = tankVal
        container.addView(tankCol)
        container.addView(createDivider())

        val (odoCol, odoVal) = createMetricColumn("ODO", "-- km")
        tvOdo = odoVal
        container.addView(odoCol)
        container.addView(createDivider())

        val (tripCol, tripVal) = createMetricColumn("TRIP", "-- km")
        tvTrip = tripVal
        container.addView(tripCol)
        container.addView(createDivider())

        val (usedCol, usedVal) = createMetricColumn("BBM PAKAI", "-- L")
        tvFuelUsed = usedVal
        container.addView(usedCol)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 18
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) {
                        moved = true
                    }
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        wm.updateViewLayout(container, params)
                    } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(openIntent)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(container, params)
            hudView = container
        } catch (_: Exception) {}
    }

    private fun startForegroundNotification() {
        val channelId = "obd_hud_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                channelId,
                "OBDIIEndangS HUD Minimalis",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notif = builder
            .setContentTitle("OBDIIEndangS Aktif")
            .setContentText("HUD horizontal lengkap berjalan di atas aplikasi lain")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        startForeground(1042, notif)
    }

    override fun onDestroy() {
        hudView?.let { v ->
            try {
                windowManager?.removeView(v)
            } catch (_: Exception) {}
        }
        hudView = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.endang.scannerobdii.action.STOP_HUD"
        const val EXTRA_STATUS = "extra_status"
        const val EXTRA_RPM = "extra_rpm"
        const val EXTRA_SPEED = "extra_speed"
        const val EXTRA_COOLANT = "extra_coolant"
        const val EXTRA_VOLT = "extra_volt"
        const val EXTRA_FUEL_TANK = "extra_fuel_tank"
        const val EXTRA_ODO = "extra_odo"
        const val EXTRA_TRIP = "extra_trip"
        const val EXTRA_FUEL_USED = "extra_fuel_used"

        fun updateMetrics(
            context: Context,
            status: String,
            rpm: String,
            speed: String,
            coolant: String,
            volt: String,
            fuelTank: String,
            odo: String,
            trip: String,
            fuelUsed: String
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) return
            val intent = Intent(context, MinimalHudOverlayService::class.java).apply {
                putExtra(EXTRA_STATUS, status)
                putExtra(EXTRA_RPM, rpm)
                putExtra(EXTRA_SPEED, speed)
                putExtra(EXTRA_COOLANT, coolant)
                putExtra(EXTRA_VOLT, volt)
                putExtra(EXTRA_FUEL_TANK, fuelTank)
                putExtra(EXTRA_ODO, odo)
                putExtra(EXTRA_TRIP, trip)
                putExtra(EXTRA_FUEL_USED, fuelUsed)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {}
        }

        fun startOverlay(context: Context) {
            updateMetrics(
                context = context,
                status = "AUTO",
                rpm = "--",
                speed = "-- km/h",
                coolant = "-- °C",
                volt = "-- V",
                fuelTank = "-- L",
                odo = "-- km",
                trip = "-- km",
                fuelUsed = "-- L"
            )
        }

        fun stopOverlay(context: Context) {
            val intent = Intent(context, MinimalHudOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }
    }
}
