package com.waka.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Une application lançable affichée dans le launcher. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val launchIntent: Intent,
    /** Bannière 16:9 fournie par les applis Android TV (peut être null). */
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
    /** Couleur dominante de l'icône, utilisée pour le halo et le fond. */
    val accent: Color,
)

val DefaultAccent = Color(0xFF7C4DFF)

object AppRepository {

    suspend fun load(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val result = LinkedHashMap<String, AppInfo>()

        // Les applis TV (leanback) d'abord : elles ont souvent une belle bannière.
        val categories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (category in categories) {
            for (ri in query(pm, category)) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName
                if (pkg == context.packageName || result.containsKey(pkg)) continue

                val intent = Intent(Intent.ACTION_MAIN)
                    .addCategory(category)
                    .setClassName(pkg, ai.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

                val label = runCatching { ri.loadLabel(pm)?.toString() }.getOrNull()
                    ?.trim().orEmpty().ifEmpty { pkg }

                val bannerDrawable: Drawable? = if (category == Intent.CATEGORY_LEANBACK_LAUNCHER) {
                    runCatching { ai.loadBanner(pm) ?: ai.applicationInfo?.loadBanner(pm) }.getOrNull()
                } else null

                val iconBitmap = runCatching { ri.loadIcon(pm)?.toBitmap(160, 160, Bitmap.Config.ARGB_8888) }
                    .getOrNull()
                val bannerBitmap = runCatching { bannerDrawable?.toBitmap(320, 180, Bitmap.Config.ARGB_8888) }
                    .getOrNull()

                result[pkg] = AppInfo(
                    packageName = pkg,
                    label = label,
                    launchIntent = intent,
                    banner = bannerBitmap?.asImageBitmap(),
                    icon = iconBitmap?.asImageBitmap(),
                    accent = iconBitmap?.let(::dominantColor) ?: DefaultAccent,
                )
            }
        }
        result.values.sortedBy { it.label.lowercase() }
    }

    private fun query(pm: PackageManager, category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
    }

    /** Couleur moyenne de l'icône, ravivée pour faire un joli halo. */
    private fun dominantColor(bitmap: Bitmap): Color {
        return runCatching {
            val px = Bitmap.createScaledBitmap(bitmap, 1, 1, true).getPixel(0, 0)
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(px, hsv)
            if (hsv[1] < 0.12f) return DefaultAccent // icône grise/blanche → couleur par défaut
            hsv[1] = hsv[1].coerceIn(0.45f, 0.9f)
            hsv[2] = hsv[2].coerceIn(0.6f, 0.9f)
            Color(android.graphics.Color.HSVToColor(hsv))
        }.getOrDefault(DefaultAccent)
    }
}
