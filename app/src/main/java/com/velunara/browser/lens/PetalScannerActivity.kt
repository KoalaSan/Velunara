package com.velunara.browser.lens

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.scanner.VelunaraScanActionHandler
import com.velunara.browser.scanner.ScannerHost
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.view.VelunaraToast

class VelunaraScannerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        VelunaraAndroidUtils.initTheme(this)
        setContent {
            VelunaraExpressiveTheme {
                ScannerHost(
                    onDismiss = { finish() },
                    wrapPredictive = false,
                    onResultDispatched = { value ->
                        if (value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true)) {
                            val intent = Intent(this, MainActivity::class.java).apply {
                                action = Intent.ACTION_VIEW
                                data = Uri.parse(value)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            startActivity(intent)
                        } else {
                            VelunaraScanActionHandler.copyToClipboard(this, value)
                            VelunaraToast.show(this, getString(R.string.quick_tile_scanner_copied), Toast.LENGTH_SHORT)
                        }
                        finish()
                    }
                )
            }
        }
    }
}
