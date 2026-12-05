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



class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
            insets
        }

        // Initializing the firebase authentication +
        // connecting email, password and login button to their XML components
        val authentication = FirebaseAuth.getInstance()
        val email = findViewById<EditText>(R.id.etEmail)
        val password = findViewById<EditText>(R.id.etPassword)
        val login = findViewById<Button>(R.id.btnLogin)

        val signUp = findViewById<Button>(R.id.btnSignUp)

        //Login button logic
        login.setOnClickListener{
            val userEmail = email.text.toString().trim()
            val userPassword = password.text.toString()

            //Field validations
            if(userEmail.isBlank()){
                Toast.makeText(this, "Enter your email", Toast.LENGTH_SHORT).show()
            }

            else if(userPassword.isBlank()){
                Toast.makeText(this, "Enter your password", Toast.LENGTH_SHORT).show()
            }

             //Confirming user email and password match with registered user in Firebase
             //Adding toast validations
             else{
                 // Wait for Firebase Authentication to confirm sign-in before opening the marketplace.
                 authentication.signInWithEmailAndPassword(userEmail, userPassword).addOnCompleteListener(this) { task ->
                     if (task.isSuccessful){
                         Toast.makeText(this, "Successful Login", Toast.LENGTH_SHORT).show()

                         //intent to bring user to the Marketplace activity
                         val intent = Intent(this, MarketplaceActivity::class.java)
                         startActivity(intent)
                     }
                     else{
                         Toast.makeText(this, "Login failed. Please re-try", Toast.LENGTH_SHORT).show()
                     }
                 }
             }
        }

        //sign-up button logic
        signUp.setOnClickListener {
            val intent = Intent(this, SignUp::class.java)
            startActivity(intent)
        }
    }
}