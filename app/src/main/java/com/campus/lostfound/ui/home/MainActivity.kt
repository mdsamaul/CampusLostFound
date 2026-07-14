package com.campus.lostfound.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import com.campus.lostfound.databinding.ActivityMainBinding
import com.campus.lostfound.ui.chat.ChatListActivity
import com.campus.lostfound.ui.post.PostItemActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(binding.navHostFragment.id) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                com.campus.lostfound.R.id.postItemActivity -> {
                    startActivity(Intent(this, PostItemActivity::class.java))
                    false // don't select this tab, it's a launch-only action
                }
                com.campus.lostfound.R.id.chatListActivity -> {
                    startActivity(Intent(this, ChatListActivity::class.java))
                    false
                }
                else -> {
                    navController.navigate(item.itemId)
                    true
                }
            }
        }
    }
}
