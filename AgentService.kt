package com.example.agent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONObject

class Element(
    val label: String,
    val clickable: Boolean,
    val editable: Boolean,
    val bounds: Rect,
    val node: AccessibilityNodeInfo
)

/** Accessibility service: reads the screen, performs actions, READS (never writes) settings. */
class AgentService : AccessibilityService() {

    companion object {
        @Volatile var instance: AgentService? = null
        val SCREENS = mapOf(
            "accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
            "display" to Settings.ACTION_DISPLAY_SETTINGS,
            "main" to Settings.ACTION_SETTINGS
        )
    }

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Visible, useful elements on screen. Password fields are never read. */
    fun snapshot(): List<Element> {
        val out = mutableListOf<Element>()
        fun walk(n: AccessibilityNodeInfo?, depth: Int) {
            if (n == null || depth > 30 || out.size >= 80) return
            if (n.isVisibleToUser) {
                val label = if (n.isPassword) "(password field)"
                else n.text?.toString()?.takeIf { it.isNotBlank() }
                    ?: n.contentDescription?.toString() ?: ""
                if (label.isNotBlank() || n.isClickable || n.isEditable) {
                    val r = Rect().also { n.getBoundsInScreen(it) }
                    out.add(Element(label, n.isClickable, n.isEditable, r, n))
                }
            }
            for (i in 0 until n.childCount) walk(n.getChild(i), depth + 1)
        }
        walk(rootInActiveWindow, 0)
        return out
    }

    fun click(e: Element): Boolean {
        var n: AccessibilityNodeInfo? = e.node
        while (n != null && !n.isClickable) n = n.parent
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        return swipe(e.bounds.exactCenterX(), e.bounds.exactCenterY(),
            e.bounds.exactCenterX(), e.bounds.exactCenterY(), 60)
    }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): Boolean {
        val p = Path().apply {
            moveTo(x1, y1)
            if (x1 != x2 || y1 != y2) lineTo(x2, y2)
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, ms)).build()
        return dispatchGesture(g, null, null)
    }

    fun scroll(down: Boolean): Boolean {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val from = m.heightPixels * (if (down) 0.7f else 0.3f)
        val to = m.heightPixels * (if (down) 0.3f else 0.7f)
        return swipe(x, from, x, to, 300)
    }

    fun typeText(text: String): Boolean {
        val node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun global(action: Int): Boolean = performGlobalAction(action)

    fun launch(pkg: String): Boolean {
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    fun openSettings(name: String): Boolean {
        val action = SCREENS[name] ?: return false
        startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    /** Read-only. */
    fun readSettings(): JSONObject {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val r = contentResolver
        return JSONObject()
            .put("font_scale", resources.configuration.fontScale.toDouble())
            .put("accessibility_enabled", Settings.Secure.getInt(r, "accessibility_enabled", 0))
            .put("enabled_services", Settings.Secure.getString(r, "enabled_accessibility_services") ?: "")
            .put("high_text_contrast", Settings.Secure.getInt(r, "high_text_contrast_enabled", 0))
            .put("touch_exploration", am.isTouchExplorationEnabled)
            .put("animator_scale", Settings.Global.getFloat(r, Settings.Global.ANIMATOR_DURATION_SCALE, 1f).toDouble())
            .put("screen_off_timeout_ms", Settings.System.getInt(r, Settings.System.SCREEN_OFF_TIMEOUT, 0))
    }
}
