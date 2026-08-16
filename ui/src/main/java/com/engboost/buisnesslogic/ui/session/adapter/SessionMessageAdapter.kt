package com.engboost.buisnesslogic.ui.session.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.engboost.buisnesslogic.ui.R
import com.engboost.buisnesslogic.ui.session.model.SessionMessage

class SessionMessageAdapter : ListAdapter<SessionMessage, SessionMessageAdapter.ViewHolder>(MessageDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val layout = if (viewType == TYPE_OUTGOING) {
            R.layout.session_v2_visible_message_outgoing
        } else {
            R.layout.session_v2_visible_message_incoming
        }
        val view = LayoutInflater.from(parent.context).inflate(layout, parent, false)
        return ViewHolder(view as ViewGroup)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(
            message = getItem(position),
            isFirstMessage = position == 0,
        )
    }

    override fun getItemViewType(position: Int): Int =
        if (getItem(position).isOutgoing) TYPE_OUTGOING else TYPE_INCOMING

    class ViewHolder(
        private val root: ViewGroup,
    ) : RecyclerView.ViewHolder(root) {
        private val dateBreak = root.findViewById<TextView>(R.id.dateBreakTextView)
        private val text = root.findViewById<TextView>(R.id.sessionMessageText)
        private val status = root.findViewById<TextView>(R.id.sessionMessageStatus)

        fun bind(
            message: SessionMessage,
            isFirstMessage: Boolean,
        ) {
            text.text = message.text
            dateBreak.text = message.timestamp
            dateBreak.visibility = if (isFirstMessage) View.VISIBLE else View.GONE
            status.visibility = if (message.isOutgoing) View.VISIBLE else View.GONE
            status.text = if (message.isOutgoing) "Sending …" else ""
        }
    }

    private object MessageDiffCallback : DiffUtil.ItemCallback<SessionMessage>() {
        override fun areItemsTheSame(oldItem: SessionMessage, newItem: SessionMessage) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: SessionMessage, newItem: SessionMessage) =
            oldItem == newItem
    }

    private companion object {
        const val TYPE_INCOMING = 0
        const val TYPE_OUTGOING = 1
    }
}
