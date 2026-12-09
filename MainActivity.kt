package com.example.agent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        status = TextView(this)
        val openBtn = Button(this).apply {
            text = "Open Accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val urlIn = EditText(this).apply {
            setText("http://127.0.0.1:11434"); hint = "Ollama URL"; setSingleLine()
        }
        val modelIn = EditText(this).apply {
            setText("llama3.2"); hint = "Ollama model"; setSingleLine()
        }
        val taskIn = EditText(this).apply {
            hint = "Task, e.g. open the accessibility settings and tell me the font scale"
            minLines = 2
        }
        val startBtn = Button(this).apply { text = "Start" }
        val stopBtn = Button(this).apply { text = "STOP"; setOnClickListener { Agent.stop() } }
        logView = TextView(this)
        val scroll = ScrollView(this).apply { addView(logView) }

        startBtn.setOnClickListener {
            val task = taskIn.text.toString().trim()
            if (task.isEmpty()) {
                Toast.makeText(this, "Enter a task", Toast.LENGTH_SHORT).show(); return@setOnClickListener
            }
            startBtn.isEnabled = false
            logView.text = ""
            Agent.start(task, urlIn.text.toString(), modelIn.text.toString(), 25, ::log) {
                runOnUiThread { startBtn.isEnabled = true }
            }
        }

        root.addView(status)
        root.addView(openBtn)
        root.addView(urlIn)
        root.addView(modelIn)
        root.addView(taskIn)
        root.addView(startBtn)
        root.addView(stopBtn)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        status.text = if (AgentService.instance != null) "Service: ON" else "Service: OFF (enable Phone Agent in Accessibility)"
    }

    private fun log(msg: String) = runOnUiThread { logView.append(msg + "\n") }
}
