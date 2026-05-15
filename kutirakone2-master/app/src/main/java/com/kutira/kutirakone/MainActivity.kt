package com.kutira.kutirakone

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import android.widget.EditText
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.chip.Chip
import com.google.android.gms.location.LocationServices
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.location.Location

class MainActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val allFabrics = mutableListOf<FabricScrap>()
    private val filteredFabrics = mutableListOf<FabricScrap>()
    private lateinit var adapter: FabricAdapter
    private var userLocation: Location? = null
    private var searchQuery: String = ""
    private var showOnlyNearby: Boolean = false
    private var showOnlyMine: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recyclerView: RecyclerView = findViewById(R.id.fabricRecyclerView)

        // 4. Tell the RecyclerView to show items in a 2-column Grid
        recyclerView.layoutManager = GridLayoutManager(this, 2)

        // 5. Connect the data to the Adapter
        adapter = FabricAdapter(filteredFabrics)
        recyclerView.adapter = adapter

        getUserLocation()
        setupSearch()
        setupChips()
        loadFabricsFromFirestore()

        // 6. Setup the "Upload" Button logic
        // Find the button in the layout
        val uploadButton: ExtendedFloatingActionButton = findViewById(R.id.btnUpload)
        val profileButton: ImageView = findViewById(R.id.btnProfile)
        val settingsButton: ImageView = findViewById(R.id.btnSettings)

        profileButton.setOnClickListener {
            startActivity(android.content.Intent(this, ProfileActivity::class.java))
        }

        settingsButton.setOnClickListener {
            startActivity(android.content.Intent(this, SettingsActivity::class.java))
        }

// Set the click logic
        uploadButton.setOnClickListener {
            // An "Intent" is a request to the Android System to open a new screen
            val intent = android.content.Intent(this, UploadActivity::class.java)
            startActivity(intent)
        }
    }

    private fun getUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                userLocation = location
                applyFilters()
            }
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)
        }
    }

    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s.toString().lowercase()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupChips() {
        val chipNearby = findViewById<Chip>(R.id.chipNearby)
        val chipMyAds = findViewById<Chip>(R.id.chipMyAds)

        chipNearby?.setOnCheckedChangeListener { _, isChecked ->
            showOnlyNearby = isChecked
            if (isChecked && userLocation == null) {
                getUserLocation()
            }
            applyFilters()
        }

        chipMyAds?.setOnCheckedChangeListener { _, isChecked ->
            showOnlyMine = isChecked
            applyFilters()
        }
    }

    private fun loadFabricsFromFirestore() {
        db.collection("scraps")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    Toast.makeText(this, "Error loading data: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                allFabrics.clear()
                for (doc in value!!) {
                    val scrap = FabricScrap(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        material = doc.getString("material") ?: "",
                        amount = doc.getString("amount") ?: "",
                        price = doc.getString("price") ?: "Free",
                        phone = doc.getString("phone") ?: "",
                        publisherId = doc.getString("publisherId") ?: "",
                        publisherEmail = doc.getString("publisherEmail") ?: "",
                        latitude = doc.getDouble("latitude") ?: 0.0,
                        longitude = doc.getDouble("longitude") ?: 0.0,
                        imageUrl = doc.getString("imageUrl") ?: ""
                    )
                    allFabrics.add(scrap)
                }
                applyFilters()
            }
    }

    private fun applyFilters() {
        val currentUserUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        
        val filtered = allFabrics.filter { scrap ->
            val matchesSearch = scrap.title.lowercase().contains(searchQuery) || 
                               scrap.material.lowercase().contains(searchQuery)
            
            val matchesMine = if (showOnlyMine) scrap.publisherId == currentUserUid else true
            
            val matchesNearby = if (showOnlyNearby && userLocation != null) {
                calculateDistance(
                    userLocation!!.latitude, userLocation!!.longitude,
                    scrap.latitude, scrap.longitude
                ) <= 5.0
            } else true

            matchesSearch && matchesMine && matchesNearby
        }

        adapter.updateData(filtered)
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371 // Radius of the earth in km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }
}