package com.waka.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.waka.launcher.data.AppInfo
import com.waka.launcher.ui.LauncherActions
import com.waka.launcher.ui.LauncherScreen
import com.waka.launcher.ui.LauncherTheme

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    /** Rafraîchit la liste quand une appli est installée / supprimée / mise à jour. */
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        val actions = LauncherActions(
            launch = ::launchApp,
            openSettings = { safeStart(Intent(Settings.ACTION_SETTINGS)) },
            openNetwork = {
                if (!safeStart(Intent(Settings.ACTION_WIFI_SETTINGS), showError = false)) {
                    safeStart(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                }
            },
            appInfo = { app ->
                safeStart(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                )
            },
            uninstall = { app ->
                @Suppress("DEPRECATION")
                safeStart(Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:${app.packageName}")))
            },
        )

        setContent {
            LauncherTheme {
                LauncherScreen(vm = vm, actions = actions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Bouton Home pressé alors qu'on est déjà sur l'accueil → retour en haut.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.onHomePressed()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        super.onDestroy()
    }

    private fun launchApp(app: AppInfo) {
        if (!safeStart(app.launchIntent, showError = false)) {
            val fallback = packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
                ?: packageManager.getLaunchIntentForPackage(app.packageName)
            if (fallback == null || !safeStart(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
                Toast.makeText(this, "Impossible d'ouvrir ${app.label}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun safeStart(intent: Intent, showError: Boolean = true): Boolean = try {
        startActivity(intent)
        true
    } catch (e: Exception) {
        if (showError) Toast.makeText(this, "Action non disponible sur cette box", Toast.LENGTH_SHORT).show()
        false
    }
}
