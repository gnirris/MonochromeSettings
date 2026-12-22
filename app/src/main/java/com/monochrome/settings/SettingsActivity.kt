package com.monochrome.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar

class SettingsActivity : AppCompatActivity() {

    private data class SettingRow(
        @param:DrawableRes val iconRes: Int,
        @param:StringRes val titleRes: Int,
        @param:StringRes val subtitleRes: Int
    )

    private var developerDialog: AlertDialog? = null

    private val placeholderRows = listOf(
        SettingRow(R.drawable.ic_network, R.string.row_network_title, R.string.row_network_subtitle),
        SettingRow(R.drawable.ic_devices, R.string.row_connected_title, R.string.row_connected_subtitle),
        SettingRow(R.drawable.ic_display, R.string.row_display_title, R.string.row_display_subtitle),
        SettingRow(R.drawable.ic_sound, R.string.row_sound_title, R.string.row_sound_subtitle),
        SettingRow(R.drawable.ic_storage, R.string.row_storage_title, R.string.row_storage_subtitle),
        SettingRow(R.drawable.ic_security, R.string.row_security_title, R.string.row_security_subtitle),
        SettingRow(R.drawable.ic_about, R.string.row_about_title, R.string.row_about_subtitle)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = findViewById<View>(R.id.settings_root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.overflowIcon?.setTint(ContextCompat.getColor(this, R.color.text_primary))

        populateRows(findViewById(R.id.settings_list_container))
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_settings, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_developer_options -> {
                showDeveloperOptionsDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroy() {
        developerDialog?.dismiss()
        developerDialog = null
        super.onDestroy()
    }

    private fun populateRows(container: LinearLayout) {
        val inflater = LayoutInflater.from(this)
        val dividerHeightPx = (resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val dividerColor = ContextCompat.getColor(this, R.color.divider)

        container.addView(createDivider(dividerHeightPx, dividerColor))

        placeholderRows.forEach { row ->
            val rowView = inflater.inflate(R.layout.item_setting_row, container, false)
            rowView.findViewById<ImageView>(R.id.row_icon).setImageResource(row.iconRes)
            rowView.findViewById<TextView>(R.id.row_title).setText(row.titleRes)
            rowView.findViewById<TextView>(R.id.row_subtitle).setText(row.subtitleRes)
            rowView.setOnClickListener {
                // Intentionally no-op placeholder row.
            }
            container.addView(rowView)
            container.addView(createDivider(dividerHeightPx, dividerColor))
        }
    }

    private fun createDivider(heightPx: Int, color: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            )
            setBackgroundColor(color)
        }
    }

    private fun showDeveloperOptionsDialog() {
        if (developerDialog?.isShowing == true) return

        developerDialog = AlertDialog.Builder(this)
            .setTitle(R.string.dev_dialog_title)
            .setMessage(R.string.dev_dialog_message)
            .setNegativeButton(R.string.action_cancel) { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton(R.string.action_continue) { dialog, _ ->
                dialog.dismiss()
                launchWebClient()
            }
            .setOnDismissListener {
                developerDialog = null
            }
            .show()
    }

    @Suppress("DEPRECATION")
    private fun launchWebClient() {
        val intent = Intent(this, WebClientActivity::class.java)
        startActivity(intent)
        overridePendingTransition(0, 0)
    }
}
