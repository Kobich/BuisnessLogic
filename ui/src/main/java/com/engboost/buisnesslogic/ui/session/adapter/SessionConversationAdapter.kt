package com.engboost.buisnesslogic.ui.session.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.engboost.buisnesslogic.ui.R
import com.engboost.buisnesslogic.ui.session.model.SessionConversation

class SessionConversationAdapter(
    private val onConversationSelected: (String) -> Unit,
) : ListAdapter<SessionConversation, SessionConversationAdapter.ViewHolder>(ConversationDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.session_v2_conversation_row, parent, false)
        return ViewHolder(view as ViewGroup, onConversationSelected)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val root: ViewGroup,
        private val onConversationSelected: (String) -> Unit,
    ) : RecyclerView.ViewHolder(root) {
        private val avatar = root.findViewById<TextView>(R.id.profilePictureView)
        private val title = root.findViewById<TextView>(R.id.conversationViewDisplayName)
        private val preview = root.findViewById<TextView>(R.id.snippetTextView)
        private val timestamp = root.findViewById<TextView>(R.id.timestampTextView)
        private val unread = root.findViewById<TextView>(R.id.unreadCountTextView)

        fun bind(conversation: SessionConversation) {
            avatar.text = conversation.title.take(1).uppercase()
            title.text = conversation.title
            preview.text = conversation.preview
            timestamp.text = conversation.timestamp
            unread.text = conversation.unreadCount.toString()
            unread.visibility = if (conversation.unreadCount > 0) View.VISIBLE else View.GONE
            root.setOnClickListener { onConversationSelected(conversation.id) }
        }
    }

    private object ConversationDiffCallback : DiffUtil.ItemCallback<SessionConversation>() {
        override fun areItemsTheSame(oldItem: SessionConversation, newItem: SessionConversation) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: SessionConversation, newItem: SessionConversation) =
            oldItem == newItem
    }
}
