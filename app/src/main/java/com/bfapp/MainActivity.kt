package com.bfapp

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.storage.StorageManager
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {

    data class AppItem(val name: String, val pkg: String, val size: Long)

    private var heaviest: String? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun openApp(pkg: String) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }

    private fun openStorage() {
        Toast.makeText(this, "Ouvre Stockage, puis Nettoyer ou Données en cache", Toast.LENGTH_LONG).show()
        try {
            startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_MEMORY_CARD_SETTINGS))
            } catch (e2: Exception) {
                heaviest?.let { openApp(it) }
            }
        }
    }

    private fun cleanAll() {
        try {
            startActivityForResult(Intent(StorageManager.ACTION_CLEAR_APP_CACHE), 1)
        } catch (e: Exception) {
            openStorage()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, "Nettoyage terminé", Toast.LENGTH_LONG).show()
            } else {
                openStorage()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "BF App"
        actionBar?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#1565C0")))
        try { cacheDir.deleteRecursively() } catch (e: Exception) { }

        val pm = packageManager
        val apps = pm.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .map { AppItem(pm.getApplicationLabel(it).toString(), it.packageName, File(it.sourceDir).length()) }
            .sortedByDescending { it.size }
        heaviest = apps.firstOrNull { it.pkg != packageName }?.pkg
        val max = (apps.firstOrNull()?.size ?: 1L).coerceAtLeast(1L)
        val ctx = this

        val list = ListView(this)
        list.setBackgroundColor(Color.parseColor("#F1F5FB"))
        list.divider = null
        list.setPadding(dp(12), dp(12), dp(12), dp(4))
        list.clipToPadding = false

        val clean = Button(this)
        clean.text = "Nettoyer tout (1 appui)"
        clean.isAllCaps = false
        clean.textSize = 17f
        clean.setTextColor(Color.WHITE)
        val cbg = GradientDrawable()
        cbg.setColor(Color.parseColor("#1565C0"))
        cbg.cornerRadius = dp(14).toFloat()
        clean.background = cbg
        clean.setOnClickListener { cleanAll() }
        val head = LinearLayout(this)
        head.setPadding(0, 0, 0, dp(12))
        head.addView(clean, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)))
        list.addHeaderView(head, null, false)

        list.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size
            override fun getItem(position: Int) = apps[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val app = apps[position]
                val mb = app.size / 1048576.0
                val color = Color.parseColor(if (mb >= 50) "#D32F2F" else if (mb >= 10) "#F57C00" else "#2E7D32")

                val card = LinearLayout(ctx)
                card.orientation = LinearLayout.VERTICAL
                card.setPadding(dp(16), dp(14), dp(16), dp(14))
                val bg = GradientDrawable()
                bg.setColor(Color.WHITE)
                bg.cornerRadius = dp(14).toFloat()
                card.background = bg

                val name = TextView(ctx)
                name.text = app.name
                name.textSize = 16f
                name.setTypeface(null, Typeface.BOLD)
                name.setTextColor(Color.parseColor("#0D1B2A"))
                card.addView(name)

                val size = TextView(ctx)
                size.text = "%.1f Mo".format(mb)
                size.textSize = 14f
                size.setTextColor(color)
                card.addView(size)

                val pct = ((app.size * 100) / max).toInt().coerceIn(3, 100)
                val bar = LinearLayout(ctx)
                bar.weightSum = 100f
                val fill = View(ctx)
                fill.setBackgroundColor(color)
                bar.addView(fill, LinearLayout.LayoutParams(0, dp(6), pct.toFloat()))
                val rest = View(ctx)
                rest.setBackgroundColor(Color.parseColor("#E3EAF5"))
                bar.addView(rest, LinearLayout.LayoutParams(0, dp(6), (100 - pct).toFloat()))
                val barParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6))
                barParams.topMargin = dp(8)
                card.addView(bar, barParams)

                val wrap = LinearLayout(ctx)
                wrap.setPadding(0, 0, 0, dp(8))
                wrap.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                return wrap
            }
        }
        list.setOnItemClickListener { _, _, i, _ ->
            val index = i - list.headerViewsCount
            if (index in apps.indices) openApp(apps[index].pkg)
        }
        setContentView(list)
    }
}
