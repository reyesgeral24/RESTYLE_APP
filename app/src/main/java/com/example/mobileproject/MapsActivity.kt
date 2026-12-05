package com.example.mobileproject

import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import android.location.Geocoder
import android.widget.Toast
import java.util.Locale
import java.io.IOException
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.example.mobileproject.databinding.ActivityMapsBinding
import com.google.android.gms.maps.model.CameraPosition

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding

    //retrieving device's location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val locationPermissionCode = 100

    //Firestore database connection
    private val database = FirebaseFirestore.getInstance()
    private var listingListener: ListenerRegistration? = null

    //preserving map state during device rotation
    private var savedCameraPosition: CameraPosition? = null
    private var savedCity: String? = null

    //coordinates of supported cities
    private val cityLocations = mapOf(
        "Oshawa" to LatLng(43.8971, -78.8658),
        "Whitby" to LatLng(43.8975, -78.9429),
        "Ajax" to LatLng(43.8509, -79.0204),
        "Pickering" to LatLng(43.8384, -79.0867),
        "Toronto" to LatLng(43.6532, -79.3832)
    )

    //saving the map state before activity recreation
    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString(
            "savedCity",
            binding.etCity.text.toString()
        )

        if (::mMap.isInitialized) {
            outState.putParcelable(
                "savedCameraPosition",
                mMap.cameraPosition
            )
        } else {
            outState.putParcelable(
                "savedCameraPosition",
                savedCameraPosition
            )
        }

        super.onSaveInstanceState(outState)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        //restoring the previous activity state
        savedCity = savedInstanceState?.getString("savedCity")

        @Suppress("DEPRECATION")
        savedCameraPosition =
            savedInstanceState?.getParcelable<CameraPosition>(
                "savedCameraPosition"
            )

        if (savedCity != null) {
            binding.etCity.setText(savedCity)
        }

        binding.tvListingCount.text = "Loading listings..."

        //initializing the fused location provider
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        //city search button logic
        binding.btnSearchCity.setOnClickListener {
            val city = binding.etCity.text.toString().trim()

            if (city.isBlank()) {
                Toast.makeText(this, "Please enter a city", Toast.LENGTH_SHORT).show()
            } else if (!::mMap.isInitialized) {
                Toast.makeText(this, "Map is loading...", Toast.LENGTH_SHORT).show()
            } else {
                searchCity(city)
            }
        }

        binding.navHome.setOnClickListener {
            startActivity(Intent(this, MarketplaceActivity::class.java))
            finish()
        }

        binding.navSell.setOnClickListener {
            startActivity(Intent(this, SellActivity::class.java))
            finish()
        }

        binding.navMap.setOnClickListener {
            // User is already on the map page
        }

        binding.navSaved.setOnClickListener {
            startActivity(Intent(this, SavedActivity::class.java))
            finish()
        }

        binding.navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    //connecting to Firestore when the activity becomes visible
    override fun onStart() {
        super.onStart()
        if (::mMap.isInitialized) {
            observeListings()
        }
    }

    //removing the listener when the activity is no longer visible
    override fun onStop() {
        listingListener?.remove()
        listingListener = null
        super.onStop()
    }

    //function to check if the user has granted their location permission
    // Check location permission before requesting the device's position.
    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            getUserLocation()

        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                locationPermissionCode
            )
        }
    }

    //handling the user's response to the location permission request
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == locationPermissionCode) {
            if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
                getUserLocation()
            } else {
                Toast.makeText(
                    this, "Location permission denied", Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    //retrieving the user's device location
    private fun getUserLocation() {

        //checking location permissions before accessing the device's location
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Fused location can use GPS and network signals to estimate the device position.
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->

            if (location != null && !isFinishing && !isDestroyed) {

                val latitude = location.latitude
                val longitude = location.longitude
                val userPosition = LatLng(latitude, longitude)

                //centering camera over the user's location
                mMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(userPosition, 12f)
                )

                //identifying the user's current city
                reverseGeocode(latitude, longitude)

            } else if (!isFinishing && !isDestroyed) {
                Toast.makeText(
                    this, "Unable to retrieve location", Toast.LENGTH_SHORT
                ).show()
            }

        }.addOnFailureListener {
            if (!isFinishing && !isDestroyed) {
                Toast.makeText(
                    this, "Location retrieval failed", Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    //converting the user's coordinates into a city name
    @Suppress("DEPRECATION")
    private fun reverseGeocode(latitude: Double, longitude: Double) {

        val geocoder = Geocoder(this, Locale.getDefault())

        Thread {
            try {
                val addressList = geocoder.getFromLocation(
                    latitude, longitude, 1
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        if (!addressList.isNullOrEmpty()) {

                            val address = addressList[0]
                            val city = address.locality
                            val province = address.adminArea

                            //displaying the user's current city
                            if (!city.isNullOrBlank()) {
                                binding.etCity.setText(city)

                                Toast.makeText(
                                    this,
                                    "Current location: $city, ${province.orEmpty()}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }

            } catch (e: IOException) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this,
                            "Unable to identify current city",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    //converting user city into latitude and longitude values
    @Suppress("DEPRECATION")
    private fun searchCity(city: String) {
        val geocoder = Geocoder(this, Locale.getDefault())

        Thread {
            try {
                val locationList = geocoder.getFromLocationName(
                    "$city, Ontario, Canada", 1
                )

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        if (!locationList.isNullOrEmpty()) {

                            val location = locationList[0]
                            val latitude = location.latitude
                            val longitude = location.longitude
                            val position = LatLng(latitude, longitude)

                            //centering camera over city
                            mMap.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(position, 12f)
                            )

                        } else {
                            Toast.makeText(
                                this, "Unable to locate city", Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

            } catch (e: IOException) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this, "Cannot search for city", Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }.start()
    }

    //retrieving clothing listings from Firestore
    private fun observeListings() {
        if (!::mMap.isInitialized || listingListener != null) {
            return
        }

        listingListener = database.collection("clothing")
            .addSnapshotListener { snapshot, error ->
                if (isFinishing || isDestroyed || listingListener == null) {
                    return@addSnapshotListener
                }

                if (error != null || snapshot == null) {
                    binding.tvListingCount.text = "Unable to retrieve listings"
                    Toast.makeText(this, "Unable to retrieve listings", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                //grouping listings according to their city
                val cityCounts = snapshot.documents
                    .filterNot { it.getBoolean("removed") == true }
                    .mapNotNull { it.get("city") as? String }
                    .filter { it in cityLocations }
                    .groupingBy { it }
                    .eachCount()

                //removing previous markers
                mMap.clear()

                //adding updated markers for each city
                cityLocations.forEach { (city, position) ->
                    val count = cityCounts[city] ?: 0
                    mMap.addMarker(
                        MarkerOptions()
                            .position(position)
                            .title(city)
                            .snippet("$count listings available")
                    )
                }

                val totalListings = cityCounts.values.sum()
                val totalCities = cityCounts.size
                binding.tvListingCount.text =
                    "$totalListings listings across $totalCities cities"
            }
    }

    //manipulating the map once it is available
    override fun onMapReady(googleMap: GoogleMap) {

        mMap = googleMap

        //restoring the previous camera position
        val previousPosition = savedCameraPosition

        if (previousPosition != null) {

            mMap.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    previousPosition
                )
            )

        } else {

            //setting the default camera position
            val pickering = LatLng(43.8384, -79.0867)

            mMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    pickering, 9.5f
                )
            )

            //retrieving the user's current location
            checkLocationPermission()
        }

        //retrieving listings when the activity is visible
        if (lifecycle.currentState.isAtLeast(
                androidx.lifecycle.Lifecycle.State.STARTED
            )
        ) {
            observeListings()
        }
    }
}