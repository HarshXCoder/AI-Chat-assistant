package com.example.aichat

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class HistoryActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDb.get(this).dao()
        val rv = RecyclerView(this).apply { layoutManager = LinearLayoutManager(context) }
        setContentView(rv)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val adapter = ChatAdapter(
            onClick = { setResult(RESULT_OK, Intent().putExtra("id", it.chatId)); finish() },
            onLong = { c ->
                lifecycleScope.launch { dao.deleteChat(c.chatId) }
                Toast.makeText(this, "Chat deleted", Toast.LENGTH_SHORT).show()
            }
        )
        rv.adapter = adapter
        dao.chats().observe(this) { adapter.submitList(it) }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    private class ChatAdapter(
        val onClick: (ChatSummary) -> Unit,
        val onLong: (ChatSummary) -> Unit
    ) : ListAdapter<ChatSummary, ChatAdapter.VH>(object : DiffUtil.ItemCallback<ChatSummary>() {
        override fun areItemsTheSame(a: ChatSummary, b: ChatSummary) = a.chatId == b.chatId
        override fun areContentsTheSame(a: ChatSummary, b: ChatSummary) = a == b
    }) {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(
            LayoutInflater.from(p.context).inflate(android.R.layout.simple_list_item_2, p, false)
        )

        override fun onBindViewHolder(h: VH, i: Int) {
            val c = getItem(i)
            h.t1.text = c.title
            h.t1.maxLines = 1
            h.t2.text = DateFormat.getDateTimeInstance().format(Date(c.time)) + "  (long-press to delete)"
            h.itemView.setOnClickListener { onClick(c) }
            h.itemView.setOnLongClickListener { onLong(c); true }
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val t1: TextView = v.findViewById(android.R.id.text1)
            val t2: TextView = v.findViewById(android.R.id.text2)
        }
    }
}
