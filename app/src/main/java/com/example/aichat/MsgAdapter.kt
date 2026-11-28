package com.example.aichat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MsgAdapter(private val onCopy: (String) -> Unit) :
    ListAdapter<Msg, MsgAdapter.VH>(object : DiffUtil.ItemCallback<Msg>() {
        override fun areItemsTheSame(a: Msg, b: Msg) = a.id == b.id
        override fun areContentsTheSame(a: Msg, b: Msg) = a == b
    }) {

    private val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    override fun getItemViewType(position: Int) = if (getItem(position).isUser) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        LayoutInflater.from(parent.context)
            .inflate(if (viewType == 1) R.layout.item_user else R.layout.item_ai, parent, false)
    )

    override fun onBindViewHolder(h: VH, position: Int) {
        val m = getItem(position)
        h.tv.text = m.text
        h.time.text = fmt.format(Date(m.time))
        h.itemView.setOnLongClickListener { onCopy(m.text); true }
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tv: TextView = v.findViewById(R.id.tv)
        val time: TextView = v.findViewById(R.id.time)
    }
}
