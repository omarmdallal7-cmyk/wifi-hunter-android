package com.wifihunter.app

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private lateinit var wifi: WifiManager
    private lateinit var status: TextView
    private lateinit var list: LinearLayout

    private val cyan = Color.rgb(0, 220, 220)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(
            context: Context?,
            intent: Intent?
        ) {
            if (intent?.action ==
                WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                displayNetworks()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        wifi = applicationContext.getSystemService(
            Context.WIFI_SERVICE
        ) as WifiManager

        val filter = IntentFilter(
            WifiManager.SCAN_RESULTS_AVAILABLE_ACTION
        )

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                receiver, filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, filter)
        }

        createUI()
        requestLocationPermission()
    }

    private fun createUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 35, 22, 20)
            setBackgroundColor(Color.rgb(11, 17, 32))
        }

        val title = TextView(this).apply {
            text = "WIFI HUNTER"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            typeface = Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(this).apply {
            text = "REAL WI-FI NETWORK SCANNER"
            gravity = Gravity.CENTER
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }

        status = TextView(this).apply {
            text = "Ready to scan"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 25, 0, 20)
        }

        val button = Button(this).apply {
            text = "SCAN NETWORKS"
            setOnClickListener { scanNetworks() }
        }

        val heading = TextView(this).apply {
            text = "NEARBY NETWORKS"
            textSize = 18f
            setTextColor(cyan)
            setPadding(0, 25, 0, 15)
        }

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this)
        scroll.addView(list)

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(button)
        root.addView(heading)
        root.addView(scroll, LinearLayout.LayoutParams(
            -1, 0, 1f
        ))

        setContentView(root)
    }

    private fun requestLocationPermission() {
        if (checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                ), 100
            )
        } else {
            scanNetworks()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        results: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, results
        )

        if (requestCode == 100 &&
            results.isNotEmpty() &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            scanNetworks()
        } else {
            status.text = "Location permission required."
        }
    }

    private fun scanNetworks() {
        if (checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {
            requestLocationPermission()
            return
        }

        if (!wifi.isWifiEnabled) {
            status.text = "Please enable Wi-Fi."
            return
        }

        status.text = "Scanning..."

        val started = try {
            wifi.startScan()
        } catch (e: SecurityException) {
            false
        }

        if (!started) {
            status.text = "New scan unavailable. Showing available results."
            displayNetworks()
        }
    }

    private fun displayNetworks() {
        list.removeAllViews()

        val results = try {
            wifi.scanResults
        } catch (e: SecurityException) {
            status.text = "Permission denied."
            return
        }

        if (results.isEmpty()) {
            status.text = "No networks available."
            return
        }

        status.text = "${results.size} network entries available"

        results.sortedByDescending { it.level }.forEach { network ->

            val card = TextView(this).apply {
                val name = network.SSID.ifBlank {
                    "Hidden Network"
                }

                val signal = WifiManager.calculateSignalLevel(
                    network.level, 100
                )

                val security = when {
                    network.capabilities.contains("SAE") -> "WPA3"
                    network.capabilities.contains("WPA2") -> "WPA2"
                    network.capabilities.contains("WPA") -> "WPA"
                    network.capabilities.contains("WEP") -> "WEP"
                    else -> "Open / Unknown"
                }

                text = """
                    $name

                    Signal: $signal%
                    Strength: ${network.level} dBm
                    Frequency: ${network.frequency} MHz
                    Security: $security
                """.trimIndent()

                textSize = 14f
                setTextColor(Color.WHITE)
                setPadding(18, 20, 18, 20)
                setBackgroundColor(Color.rgb(25, 35, 55))
            }

            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = 12
            list.addView(card, params)
        }
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        super.onDestroy()
    }
}
