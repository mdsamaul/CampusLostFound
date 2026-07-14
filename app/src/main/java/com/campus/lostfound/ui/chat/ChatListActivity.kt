package com.campus.lostfound.ui.chat

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.campus.lostfound.adapter.ChatThreadAdapter
import com.campus.lostfound.databinding.ActivityChatListBinding

class ChatListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatListBinding
    private val viewModel: ChatListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.rvThreads.layoutManager = LinearLayoutManager(this)

        val myUid = viewModel.myUid
        if (myUid == null) {
            finish()
            return
        }

        val adapter = ChatThreadAdapter(myUid) { thread ->
            val otherUid = thread.participantUids.firstOrNull { it != myUid } ?: ""
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra(ChatActivity.EXTRA_THREAD_ID, thread.id)
            intent.putExtra(ChatActivity.EXTRA_OTHER_NAME, thread.participantNames[otherUid])
            startActivity(intent)
        }
        binding.rvThreads.adapter = adapter

        viewModel.threads.observe(this) { threads ->
            adapter.submitList(threads)
            binding.emptyState.visibility = if (threads.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.startListening()
    }
}
