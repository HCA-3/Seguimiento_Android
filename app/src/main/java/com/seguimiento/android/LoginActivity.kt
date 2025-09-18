package com.seguimiento.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seguimiento.android.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val correctPassword = "1018498128."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        binding.btnLogin.setOnClickListener {
            val enteredPassword = binding.etPassword.text.toString()

            if (enteredPassword == correctPassword) {
                // Password correct, navigate to main activity
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                // Password incorrect, show error
                Toast.makeText(this, getString(R.string.password_incorrect), Toast.LENGTH_SHORT).show()
                binding.etPassword.text.clear()
                binding.etPassword.requestFocus()
            }
        }

        // Handle enter key press
        binding.etPassword.setOnEditorActionListener { _, _, _ ->
            binding.btnLogin.performClick()
            true
        }
    }
}