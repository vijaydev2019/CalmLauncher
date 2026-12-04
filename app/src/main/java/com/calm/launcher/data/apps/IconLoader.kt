package com.calm.launcher.data.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Process
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.calm.launcher.domain.model.IconShape
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Lazy, byte-bounded icon cache. Icons are rendered once at 64dp and only for rows that are actually
 * composed. Honors an optional icon pack and a forced adaptive-icon shape. The cache is cleared when
 * packages or the icon style change.
 */
@Singleton
class IconLoader @Inject constructor(
    @ApplicationContext context: Context,
    private val iconPacks: IconPacks,
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val sizePx = (64 * context.resources.displayMetrics.density).roundToInt()

    @Volatile private var pack: IconPacks.Pack? = null
    @Volatile private var shape: IconShape = IconShape.DEVICE

    private val cache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.asAndroidBitmap().byteCount
    }

    private val _generation = MutableStateFlow(0)
    /** Increments whenever the cache is invalidated; composables key on it to reload. */
    val generation: StateFlow<Int> = _generation

    fun peek(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun setStyle(packPackage: String, newShape: IconShape) {
        val loaded = if (packPackage.isBlank()) null else withContext(Dispatchers.IO) { iconPacks.load(packPackage) }
        if (loaded?.packageName == pack?.packageName && newShape == shape) return
        pack = loaded
        shape = newShape
        clear()
    }

    suspend fun load(packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val info = launcherApps.getActivityList(packageName, Process.myUserHandle()).firstOrNull()
                    ?: return@withContext null
                val drawable = pack?.drawableFor(info.componentName) ?: info.getIcon(0)
                val raw: Bitmap = if (drawable is AdaptiveIconDrawable && shape != IconShape.DEVICE) {
                    renderShaped(drawable, sizePx, shape)
                } else {
                    drawable.toBitmap(sizePx, sizePx)
                }
                val bitmap = raw.asImageBitmap()
                cache.put(packageName, bitmap)
                bitmap
            } catch (e: Exception) {
                null
            }
        }
    }

    fun clear() {
        cache.evictAll()
        _generation.update { it + 1 }
    }

    /** Adaptive layers are 108dp with a 72dp visible area, so each side extends 25% beyond the icon box. */
    private fun renderShaped(d: AdaptiveIconDrawable, px: Int, shape: IconShape): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = px.toFloat()
        val path = Path()
        when (shape) {
            IconShape.CIRCLE -> path.addCircle(s / 2, s / 2, s / 2, Path.Direction.CW)
            IconShape.ROUNDED -> path.addRoundRect(0f, 0f, s, s, s * 0.24f, s * 0.24f, Path.Direction.CW)
            else -> path.addRect(0f, 0f, s, s, Path.Direction.CW)
        }
        canvas.clipPath(path)
        val inset = (s * 0.25f).toInt()
        val bounds = Rect(-inset, -inset, px + inset, px + inset)
        d.background?.let { it.setBounds(bounds.left, bounds.top, bounds.right, bounds.bottom); it.draw(canvas) }
        d.foreground?.let { it.setBounds(bounds.left, bounds.top, bounds.right, bounds.bottom); it.draw(canvas) }
        return bmp
    }
}
