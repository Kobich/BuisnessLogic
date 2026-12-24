package com.engboost.buisnesslogic.ui.session.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.engboost.buisnesslogic.ui.R
import com.engboost.buisnesslogic.ui.session.model.SessionMessage

internal data class MessageRow(
    val message: SessionMessage,
    val showTime: Boolean,
    val showSent: Boolean,
)

internal fun List<SessionMessage>.toMessageRows(): List<MessageRow> {
    val lastSent = indexOfLast { it.isOutgoing }
    return mapIndexed { index, message ->
        MessageRow(
            message,
            showTime = message.timestamp != getOrNull(index - 1)?.timestamp,
            showSent = index == lastSent && message.isSent,
        )
    }
}

internal class SessionMessageAdapter(
    private val onClick: (SessionMessage) -> Unit,
    private val onLongClick: (SessionMessage) -> Unit,
) : ListAdapter<MessageRow, SessionMessageAdapter.ViewHolder>(Diff) {

    override fun getItemViewType(position: Int) = if (getItem(position).message.isOutgoing) {
        R.layout.session_v2_visible_message_outgoing
    } else {
        R.layout.session_v2_visible_message_incoming
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(viewType, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = getItem(position)
        val message = row.message
        holder.time.text = message.timestamp
        holder.time.isVisible = row.showTime
        holder.status?.isVisible = row.showSent
        holder.text.text = message.text
        val icon = message.attachment?.let {
            val drawable = if (it.isVoice) R.drawable.session_play else R.drawable.session_ic_file
            val size = holder.text.resources.getDimensionPixelSize(R.dimen.medium_spacing)
            holder.text.context.getDrawable(drawable)?.mutate()?.apply {
                setTint(holder.text.currentTextColor)
                setBounds(0, 0, size, size)
            }
        }
        holder.text.compoundDrawablePadding = holder.text.resources.getDimensionPixelSize(R.dimen.small_spacing)
        holder.text.setCompoundDrawablesRelative(icon, null, null, null)
        holder.bubble.setOnClickListener { onClick(message) }
        holder.bubble.setOnLongClickListener {
            onLongClick(message)
            true
        }
    }

    class ViewHolder(root: View) : RecyclerView.ViewHolder(root) {
        val time: TextView = root.findViewById(R.id.dateBreakTextView)
        val text: TextView = root.findViewById(R.id.sessionMessageText)
        val bubble = text.parent as View
        val status: View? = root.findViewById(R.id.sessionMessageStatus)
    }

    private object Diff : DiffUtil.ItemCallback<MessageRow>() {
        override fun areItemsTheSame(oldItem: MessageRow, newItem: MessageRow) =
            oldItem.message.id == newItem.message.id

        override fun areContentsTheSame(oldItem: MessageRow, newItem: MessageRow) =
            oldItem == newItem
    }
}
