
package com.example.mobileproject

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ClothingAdapter(
    private var items: List<ClothingItem>,
    private val onItemClick: (ClothingItem) -> Unit
) : RecyclerView.Adapter<ClothingAdapter.ClothingViewHolder>() {

    // Keep references to the views used by a reusable product card.
    class ClothingViewHolder(view: View) :
        RecyclerView.ViewHolder(view) {

        val image: ImageView =
            view.findViewById(R.id.productImage)

        val name: TextView =
            view.findViewById(R.id.productName)

        val price: TextView =
            view.findViewById(R.id.productPrice)

        val size: TextView =
            view.findViewById(R.id.productSize)
    }

    // Inflate a product card when the RecyclerView needs another row.
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ClothingViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_clothing, parent, false)

        return ClothingViewHolder(view)
    }

    // Fill the card with the current listing and connect its click actions.
    override fun onBindViewHolder(
        holder: ClothingViewHolder,
        position: Int
    ) {
        val item = items[position]

        holder.image.showListingPhoto(item.image, item.imageResId)
        holder.name.text = item.name
        holder.price.text = "$%.2f CAD".format(item.price)
        holder.size.text = "${item.size} · ${item.condition}"

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    // Tell the RecyclerView how many listings to display.
    override fun getItemCount(): Int {
        return items.size
    }

    // Replace the displayed listings and refresh the RecyclerView.
    fun updateItems(newItems: List<ClothingItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
