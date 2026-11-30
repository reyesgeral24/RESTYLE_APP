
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

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ClothingViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_clothing, parent, false)

        return ClothingViewHolder(view)
    }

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

    override fun getItemCount(): Int {
        return items.size
    }

    fun updateItems(newItems: List<ClothingItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
