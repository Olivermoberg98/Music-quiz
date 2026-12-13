package com.example.musikquiz

import android.app.Activity
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Keeps an XML-layout screen clear of the status bar, navigation bar and camera cutout.
 *
 * Since targetSdk 35, Android always draws apps edge-to-edge. Call this after setContentView():
 * it adds the system bar sizes on top of the root view's own padding. Compose screens handle
 * this themselves (Scaffold), so this is only needed until the old screens are migrated.
 */
fun Activity.applySystemBarInsets() {
    val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0) ?: return
    val left = root.paddingLeft
    val top = root.paddingTop
    val right = root.paddingRight
    val bottom = root.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars =
            insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
        view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
        insets
    }
}
