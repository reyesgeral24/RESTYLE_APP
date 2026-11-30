package com.example.mobileproject

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.activity.enableEdgeToEdge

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    /**
     * Manipulates the map once available.
     * This callback is triggered when the map is ready to be used.
     * This is where we can add markers or lines, add listeners or move the camera. In this case,
     * we just add a marker near Sydney, Australia.
     * If Google Play services is not installed on the device, the user will be prompted to install
     * it inside the SupportMapFragment. This method will only be triggered once the user has
     * installed Google Play services and returned to the app.
     */
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        //adding markers throughout gta and move the camera
        val oshawa = LatLng(43.8971, -78.8658)
        val whitby = LatLng(43.8975, -78.9429)
        val ajax = LatLng(43.8509, -79.0204)
        val pickering = LatLng(43.8384, -79.0867)
        val toronto = LatLng(43.6532, -79.3832)

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pickering, 9.5f))

        //temporary markers for each city
        mMap.addMarker(MarkerOptions().position(oshawa).title("Oshawa").snippet("5 listings available"))

        mMap.addMarker(MarkerOptions().position(whitby).title("Whitby").snippet("8 listings available"))

        mMap.addMarker(MarkerOptions().position(ajax).title("Ajax").snippet("13 listings available"))

        mMap.addMarker(MarkerOptions().position(pickering).title("Pickering").snippet("21 listings available"))

        mMap.addMarker(MarkerOptions().position(toronto).title("Toronto").snippet("52 listings available"))


    }
}