
package com.example.mobileproject

// Represent the listing details shared by the marketplace and product screens.
data class ClothingItem(
    val id: String,
    val name: String,
    val price: Double,
    val size: String,
    val category: String,
    val color: String,
    val style: String,
    val condition: String,
    val description: String,
    val seller: String,
    val imageResId: Int,
    val sellerUid: String? = null,
    val image: String? = null,
    val videoPath: String? = null
)
