package com.campus.lostfound.ui.chat

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.campus.lostfound.adapter.ChatMessageAdapter
import com.campus.lostfound.data.firebase.FirestorePaths
import com.campus.lostfound.databinding.ActivityChatBinding
import com.google.firebase.firestore.FirebaseFirestore

class ChatActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val EXTRA_OTHER_NAME = "extra_other_name"
    }

    private lateinit var binding: ActivityChatBinding
    private val viewModel: ChatViewModel by viewModels()
    private lateinit var adapter: ChatMessageAdapter
    private var otherUid: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val threadId = intent.getStringExtra(EXTRA_THREAD_ID)
        val otherName = intent.getStringExtra(EXTRA_OTHER_NAME) ?: "Chat"
        binding.tvOtherName.text = otherName

        if (threadId.isNullOrBlank()) {
            finish()
            return
        }

        val myUid = viewModel.myUid
        if (myUid == null) {
            finish()
            return
        }

        binding.btnBack.setOnClickListener { finish() }

        adapter = ChatMessageAdapter(myUid)
        binding.rvMessages.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.rvMessages.adapter = adapter

        // Resolve the other participant's uid from the thread doc so we know
        // whose unread counter to bump when sending.
        FirebaseFirestore.getInstance()
            .collection(FirestorePaths.CHAT_THREADS)
            .document(threadId)
            .get()
            .addOnSuccessListener { snap ->
                @Suppress("UNCHECKED_CAST")
                val participants = snap.get("participantUids") as? List<String> ?: emptyList()
                otherUid = participants.firstOrNull { it != myUid } ?: ""
            }

        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString()
            if (text.isNotBlank() && otherUid.isNotBlank()) {
                viewModel.sendMessage(text, otherUid)
                binding.etMessage.text?.clear()
            }
        }

        viewModel.messages.observe(this) { messages ->
            adapter.submitMessages(messages)
            if (messages.isNotEmpty()) {
                binding.rvMessages.scrollToPosition(messages.size - 1)
            }
        }

        viewModel.startListening(threadId)
    }

    override fun onResume() {
        super.onResume()
        viewModel.markAsRead()
    }
}
