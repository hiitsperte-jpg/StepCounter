package com.stepcounter.app

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class RationaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad * 2, pad, pad) }
        val title = TextView(this).apply {
            text = "Why Step Counter needs Health Connect"
            textSize = 20f; setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val body = TextView(this).apply {
            text = ("Step Counter counts your real walking steps with the phone's pedometer sensor. " +
                "It needs Health Connect permission to write those steps into Health Connect, so " +
                "fitness apps you use (like WeWard) can read them. It never invents or inflates steps.")
            textSize = 16f; setPadding(0, pad, 0, 0)
        }
        col.addView(title); col.addView(body)
        setContentView(col)
    }
}
