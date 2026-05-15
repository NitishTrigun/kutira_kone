package com.kutira.kutirakone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class UploadActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var imageUri: Uri? = null

    // Launcher for Gallery
    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            imageUri = uri
            showImagePreview(uri)
        }
    }

    // Launcher for Camera
    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            imageUri?.let { showImagePreview(it) }
        }
    }

    private fun showImagePreview(uri: Uri) {
        val preview = findViewById<ImageView>(R.id.imgPreview)
        preview.setImageURI(uri)
        preview.setPadding(0, 0, 0, 0)
        preview.scaleType = ImageView.ScaleType.CENTER_CROP
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val cardSelectImage = findViewById<CardView>(R.id.cardSelectImage)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        // Show choice dialog when the image card is clicked
        cardSelectImage.setOnClickListener {
            val options = arrayOf("Take Photo", "Choose from Gallery")
            AlertDialog.Builder(this)
                .setTitle("Select Image")
                .setItems(options) { _, which ->
                    if (which == 0) {
                        // Camera
                        val photoFile = createImageFile()
                        imageUri = FileProvider.getUriForFile(
                            this,
                            "com.kutira.kutirakone.fileprovider",
                            photoFile
                        )
                        imageUri?.let { takePicture.launch(it) }
                    } else {
                        // Gallery
                        pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                .show()
        }

        btnSubmit.setOnClickListener {
            val title = findViewById<TextInputEditText>(R.id.etTitle).text.toString().trim()
            val material = findViewById<TextInputEditText>(R.id.etMaterial).text.toString().trim()
            val amount = findViewById<TextInputEditText>(R.id.etAmount).text.toString().trim()
            val price = findViewById<TextInputEditText>(R.id.etPrice).text.toString().trim()
            val phone = findViewById<TextInputEditText>(R.id.etPhone).text.toString().trim()
            val currentUser = auth.currentUser

            if (imageUri == null) {
                Toast.makeText(this, "A photo of the fabric is required!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (title.isEmpty() || material.isEmpty() || amount.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Please fill in all details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phone.length != 10) {
                Toast.makeText(this, "Please enter a valid 10-digit phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (currentUser != null) {
                // Get Location before posting
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
                    return@setOnClickListener
                }

                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    if (location != null) {
                        val finalPrice = if (price.isEmpty() || price == "0") "Free" else "₹$price"
                        
                        uploadImageAndPost(title, material, amount, finalPrice, phone, currentUser, location)
                    } else {
                        Toast.makeText(this, "Could not get location. Is GPS on?", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun uploadImageAndPost(title: String, material: String, amount: String, price: String, phone: String, user: com.google.firebase.auth.FirebaseUser, location: android.location.Location) {
        val fileName = UUID.randomUUID().toString() + ".jpg"
        val ref = storage.reference.child("scraps/$fileName")
        
        imageUri?.let { uri ->
            ref.putFile(uri)
                .addOnSuccessListener {
                    ref.downloadUrl.addOnSuccessListener { downloadUri ->
                        postToFirestore(title, material, amount, price, phone, user, location, downloadUri.toString())
                    }
                }
                .addOnFailureListener { e ->
                    // If upload fails, we still allow the post but with a placeholder
                    // This prevents the user from being "stuck"
                    Toast.makeText(this, "Photo failed to upload to cloud (Billing needed). Saving details only.", Toast.LENGTH_LONG).show()
                    postToFirestore(title, material, amount, price, phone, user, location, "default")
                }
        }
    }

    private fun postToFirestore(title: String, material: String, amount: String, price: String, phone: String, user: com.google.firebase.auth.FirebaseUser, location: android.location.Location, imageUrl: String) {
        val scrapMap = hashMapOf(
            "title" to title,
            "material" to material,
            "amount" to amount,
            "price" to price,
            "phone" to phone,
            "publisherId" to user.uid,
            "publisherEmail" to user.email,
            "latitude" to location.latitude,
            "longitude" to location.longitude,
            "imageUrl" to imageUrl,
            "timestamp" to FieldValue.serverTimestamp()
        )

        db.collection("scraps")
            .add(scrapMap)
            .addOnSuccessListener {
                Toast.makeText(this, "Fabric posted successfully (Free Tier)!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}