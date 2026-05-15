package com.kutira.kutirakone

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import coil.load

class DetailActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val id = intent.getStringExtra("id") ?: ""
        val title = intent.getStringExtra("title") ?: ""
        val material = intent.getStringExtra("material") ?: ""
        val amount = intent.getStringExtra("amount") ?: ""
        val price = intent.getStringExtra("price") ?: "Free"
        val phone = intent.getStringExtra("phone") ?: ""
        val email = intent.getStringExtra("email") ?: ""
        val publisherId = intent.getStringExtra("publisherId") ?: ""
        val imageUrl = intent.getStringExtra("imageUrl") ?: ""
        val latitude = intent.getDoubleExtra("latitude", 0.0)
        val longitude = intent.getDoubleExtra("longitude", 0.0)

        findViewById<TextView>(R.id.detailTitle).text = title
        findViewById<TextView>(R.id.detailMaterial).text = "Material: $material"
        findViewById<TextView>(R.id.detailAmount).text = "Amount: $amount"
        findViewById<TextView>(R.id.detailPrice).text = "Price: $price"
        findViewById<TextView>(R.id.detailPhone).text = "Phone: $phone"
        findViewById<TextView>(R.id.detailPublisher).text = "Email: $email"

        val detailImage = findViewById<ImageView>(R.id.detailImage)
        if (imageUrl.isNotEmpty() && imageUrl.startsWith("http")) {
            detailImage.load(imageUrl) {
                placeholder(R.drawable.fabric_one)
                error(R.drawable.fabric_one)
            }
        } else {
            detailImage.setImageResource(R.drawable.fabric_one)
        }

        val btnContact = findViewById<Button>(R.id.btnContact)
        val btnCall = findViewById<Button>(R.id.btnCall)
        val btnSwap = findViewById<Button>(R.id.btnSwap)
        val btnMapView = findViewById<Button>(R.id.btnMapView)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        // Show/Hide buttons based on who is viewing the ad
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null && currentUser.uid == publisherId) {
            // This is MY ad
            btnDelete.visibility = View.VISIBLE
            btnContact.visibility = View.GONE
            btnCall.visibility = View.GONE
            btnSwap.visibility = View.GONE
        } else {
            // This is someone ELSE'S ad
            btnDelete.visibility = View.GONE
            btnContact.visibility = View.VISIBLE
            btnCall.visibility = View.VISIBLE
            btnSwap.visibility = View.VISIBLE
        }

        btnContact.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                putExtra(Intent.EXTRA_SUBJECT, "Interested in your fabric: $title")
            }
            startActivity(intent)
        }

        btnCall.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$phone")
            }
            startActivity(intent)
        }

        btnSwap.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                putExtra(Intent.EXTRA_SUBJECT, "Trade/Swap Request: $title")
                putExtra(Intent.EXTRA_TEXT, "Hi, I am interested in swapping my fabric for your $title. Let's trade!")
            }
            startActivity(intent)
        }

        btnMapView.setOnClickListener {
            val gmmIntentUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($title)")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, gmmIntentUri))
            }
        }

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Mark as Sold?")
                .setMessage("Are you sure you want to remove this listing? This will hide it from everyone.")
                .setPositiveButton("Mark as Sold") { dialog, which ->
                    FirebaseFirestore.getInstance().collection("scraps").document(id)
                        .delete()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Congratulations on the deal! Ad removed.", Toast.LENGTH_LONG).show()
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed to remove ad", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}