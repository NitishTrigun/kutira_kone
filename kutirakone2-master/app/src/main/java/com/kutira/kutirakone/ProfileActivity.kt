package com.kutira.kutirakone

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val etName = findViewById<TextInputEditText>(R.id.etProfileName)
        val etPhone = findViewById<TextInputEditText>(R.id.etProfilePhone)
        val etVillage = findViewById<TextInputEditText>(R.id.etProfileVillage)
        val etTaluk = findViewById<TextInputEditText>(R.id.etProfileTaluk)
        val etDistrict = findViewById<TextInputEditText>(R.id.etProfileDistrict)
        val etPincode = findViewById<TextInputEditText>(R.id.etProfilePincode)
        val btnSave = findViewById<Button>(R.id.btnSaveProfile)

        // Load existing profile data
        val currentUser = auth.currentUser
        if (currentUser != null) {
            db.collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        etName.setText(document.getString("name"))
                        etPhone.setText(document.getString("phone"))
                        etVillage.setText(document.getString("village"))
                        etTaluk.setText(document.getString("taluk"))
                        etDistrict.setText(document.getString("district"))
                        etPincode.setText(document.getString("pincode"))
                    }
                }
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val village = etVillage.text.toString().trim()
            val taluk = etTaluk.text.toString().trim()
            val district = etDistrict.text.toString().trim()
            val pincode = etPincode.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty() || village.isEmpty() || taluk.isEmpty() || district.isEmpty() || pincode.isEmpty()) {
                Toast.makeText(this, "All fields are required to complete your profile", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phone.length != 10) {
                Toast.makeText(this, "Please enter a valid 10-digit phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pincode.length != 6) {
                Toast.makeText(this, "Please enter a valid 6-digit pincode", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (currentUser != null) {
                val profileData = hashMapOf(
                    "name" to name,
                    "phone" to phone,
                    "village" to village,
                    "taluk" to taluk,
                    "district" to district,
                    "pincode" to pincode,
                    "email" to currentUser.email
                )

                db.collection("users").document(currentUser.uid)
                    .set(profileData)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to update profile", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }
}