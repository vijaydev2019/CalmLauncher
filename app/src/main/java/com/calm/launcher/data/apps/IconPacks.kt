package com.calm.launcher.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.calm.launcher.domain.model.IconPackInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import javax.inject.Inject
import javax.inject.Singleton

/** Supports the common ADW/Nova icon pack format (appfilter.xml mapping components to drawables). */
@Singleton
class IconPacks @Inject constructor(@ApplicationContext private val context: Context) {

    class Pack(val packageName: String, private val res: Resources, private val mapping: Map<String, String>) {
        fun drawableFor(component: ComponentName): Drawable? {
            val name = mapping["ComponentInfo{${component.packageName}/${component.className}}"] ?: return null
            val id = res.getIdentifier(name, "drawable", packageName)
            if (id == 0) return null
            return try { ResourcesCompat.getDrawable(res, id, null) } catch (e: Exception) { null }
        }
    }

    fun installed(): List<IconPackInfo> {
        val pm = context.packageManager
        return ACTIONS.flatMap { action -> pm.queryIntentActivities(Intent(action), 0) }
            .map { it.activityInfo.packageName }
            .distinct()
            .map { pkg -> IconPackInfo(pkg, try { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() } catch (e: Exception) { pkg }) }
            .sortedBy { it.label.lowercase() }
    }

    fun load(packageName: String): Pack? = try {
        val res = context.packageManager.getResourcesForApplication(packageName)
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        val parser: XmlPullParser? = if (xmlId != 0) res.getXml(xmlId) else try {
            XmlPullParserFactory.newInstance().newPullParser().apply { setInput(res.assets.open("appfilter.xml"), "utf-8") }
        } catch (e: Exception) { null }
        if (parser == null) null else {
            val map = HashMap<String, String>()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (component != null && drawable != null && component.startsWith("ComponentInfo{")) map[component] = drawable
                }
                event = parser.next()
            }
            Pack(packageName, res, map)
        }
    } catch (e: Exception) {
        null
    }

    private companion object {
        val ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
    }
}
