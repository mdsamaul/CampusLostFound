package com.campus.lostfound.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.campus.lostfound.data.repository.AuthRepository
import com.campus.lostfound.databinding.ActivityAuthBinding
import com.campus.lostfound.ui.home.MainActivity

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Auto-login: if already authenticated, skip straight to Home
        if (AuthRepository().isLoggedIn) {
            goToMain()
            return
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(binding.authContainer.id, LoginFragment())
                .commit()
        }
    }

    fun showRegisterFragment() {
        supportFragmentManager.beginTransaction()
            .replace(binding.authContainer.id, RegisterFragment())
            .addToBackStack(null)
            .commit()
    }

    fun showLoginFragment() {
        supportFragmentManager.popBackStack()
    }

    fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
