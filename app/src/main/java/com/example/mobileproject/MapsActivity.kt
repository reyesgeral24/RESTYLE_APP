
package com.example.mobileproject

import androidx.appcompat.app.AppCompatActivity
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

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding

    //retrieving device's location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val locationPermissionCode = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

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

    // Implementing bottom navigation bar functionality


    //function to check if the user has granted their location permission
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

        //retrieving the device's last known location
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

    //manipulating the map once it is available
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        //adding markers throughout gta and move the camera
        val oshawa = LatLng(43.8971, -78.8658)
        val whitby = LatLng(43.8975, -78.9429)
        val ajax = LatLng(43.8509, -79.0204)
        val pickering = LatLng(43.8384, -79.0867)
        val toronto = LatLng(43.6532, -79.3832)

        mMap.moveCamera(
            CameraUpdateFactory.newLatLngZoom(pickering, 9.5f)
        )

        //temporary markers for each city
        mMap.addMarker(
            MarkerOptions().position(oshawa)
                .title("Oshawa").snippet("5 listings available")
        )

        mMap.addMarker(
            MarkerOptions().position(whitby)
                .title("Whitby").snippet("8 listings available")
        )

        mMap.addMarker(
            MarkerOptions().position(ajax)
                .title("Ajax").snippet("13 listings available")
        )

        mMap.addMarker(
            MarkerOptions().position(pickering)
                .title("Pickering").snippet("21 listings available")
        )

        mMap.addMarker(
            MarkerOptions().position(toronto)
                .title("Toronto").snippet("52 listings available")
        )

        //checking location permissions when the map opens
        checkLocationPermission()
    }
}
