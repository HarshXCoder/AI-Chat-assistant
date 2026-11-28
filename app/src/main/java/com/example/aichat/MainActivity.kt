package com.example.aichat

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.aichat.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private val vm: ChatViewModel by viewModels()
    private val adapter = MsgAdapter { copy(it) }

    private val voice = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
            b.input.setText(it)
            submit()
        }
    }
    private val history = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) vm.open(r.data?.getLongExtra("id", 0L) ?: return@registerForActivityResult)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.rv.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        b.rv.adapter = adapter

        vm.messages.observe(this) { list ->
            adapter.submitList(list) { if (list.isNotEmpty()) b.rv.scrollToPosition(list.size - 1) }
            b.empty.isVisible = list.isEmpty()
        }
        vm.loading.observe(this) {
            b.typing.isVisible = it
            b.send.setImageResource(if (it) android.R.drawable.ic_media_pause else android.R.drawable.ic_menu_send)
        }
        vm.error.observe(this) { e ->
            e?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show(); vm.error.value = null }
        }

        b.send.setOnClickListener { if (vm.loading.value == true) vm.stop() else submit() }
        b.mic.setOnClickListener {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
            try { voice.launch(i) } catch (e: ActivityNotFoundException) {
                Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun submit() {
        val t = b.input.text.toString().trim()
        if (t.isEmpty() || vm.loading.value == true) return
        b.input.text.clear()
        vm.send(t)
    }

    private fun copy(text: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("msg", text))
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "New chat")
        menu.add(0, 2, 1, "History")
        menu.add(0, 3, 2, "Export chat")
        menu.add(0, 4, 3, "Delete all history")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> vm.newChat()
            2 -> history.launch(Intent(this, HistoryActivity::class.java))
            3 -> {
                val text = vm.messages.value.orEmpty()
                    .joinToString("\n\n") { (if (it.isUser) "You: " else "AI: ") + it.text }
                if (text.isBlank()) Toast.makeText(this, "Nothing to export", Toast.LENGTH_SHORT).show()
                else startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share chat"))
            }
            4 -> vm.clearAll()
        }
        return true
    }
}
