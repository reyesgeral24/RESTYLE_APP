
package com.example.mobileproject

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Adding imports
import com.google.firebase.auth.FirebaseAuth
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import android.content.Intent

class SignUp : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sign_up)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initializing the firebase authentication +
        // connecting email, password and sign-up + back button to their XML components
        val authentication = FirebaseAuth.getInstance()
        val email = findViewById<EditText>(R.id.etEmail)
        val password = findViewById<EditText>(R.id.etPassword)
        val confirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val back = findViewById<Button>(R.id.btnBack)
        val signUp = findViewById<Button>(R.id.btnSignUp)

        //sign-up button logic
        signUp.setOnClickListener {
            val userEmail = email.text.toString().trim()
            val userPassword = password.text.toString()
            val userConfirm = confirmPassword.text.toString()

            //user input validations
            if (userEmail.isBlank()) {
                Toast.makeText(this, "Enter your email", Toast.LENGTH_SHORT).show()
            }

            else if (userPassword.isBlank()) {
                Toast.makeText(this, "Enter your password", Toast.LENGTH_SHORT).show()
            }

            else if (userConfirm.isBlank()) {
                Toast.makeText(this, "Please confirm your password", Toast.LENGTH_SHORT).show()
            }

            else if (userPassword != userConfirm) {
                Toast.makeText(this, "Passwords do not match!", Toast.LENGTH_SHORT).show()
            }

            //Creating new user in Firebase with user input as new credentials
            else {
                authentication.createUserWithEmailAndPassword(userEmail, userPassword)
                    .addOnCompleteListener(this) { task ->

                        if (task.isSuccessful) {
                            Toast.makeText(
                                this, "Account successfully registered!", Toast.LENGTH_SHORT
                            ).show()

                            //redirecting the user to the marketplace homepage
                            val intent = Intent(this, MarketplaceActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }

                        else {
                            Toast.makeText(
                                this, "Registration failed. Please try again.", Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
            }
        }

        //Implementing the back button logic to go back to login page
        back.setOnClickListener {
            finish()
        }
    }
}
