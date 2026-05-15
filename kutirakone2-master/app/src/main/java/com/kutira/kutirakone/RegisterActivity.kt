package com.kutira.kutirakone

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val tvCheckLength = findViewById<TextView>(R.id.tvCheckLength)
        val tvCheckUpper = findViewById<TextView>(R.id.tvCheckUpper)
        val tvCheckSpecial = findViewById<TextView>(R.id.tvCheckSpecial)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val password = s.toString()
                
                // Length check (8+)
                updateCheckmark(tvCheckLength, password.length >= 8, "Minimum 8 characters")
                
                // Uppercase check
                updateCheckmark(tvCheckUpper, password.any { it.isUpperCase() }, "At least one uppercase letter")
                
                // Special character check
                val specialChars = "!@#$%^&*()_+-=[]{}|;':\",./<>?"
                updateCheckmark(tvCheckSpecial, password.any { it in specialChars }, "At least one special character")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnRegister.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            val isLengthValid = password.length >= 8
            val hasUpper = password.any { it.isUpperCase() }
            val specialChars = "!@#$%^&*()_+-=[]{}|;':\",./<>?"
            val hasSpecial = password.any { it in specialChars }

            if (email.isNotEmpty() && isLengthValid && hasUpper && hasSpecial) {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(this, "Registration Successful!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, MainActivity::class.java))
                            finish()
                        } else {
                            Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Please satisfy all password requirements", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<TextView>(R.id.tvGoToLogin).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun updateCheckmark(textView: TextView, isValid: Boolean, text: String) {
        if (isValid) {
            textView.text = "✓ $text"
            textView.setTextColor(ContextCompat.getColor(this, R.color.success_green))
        } else {
            textView.text = "○ $text"
            textView.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }
    }
}