package com.kutira.kutirakone

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class FabricAdapter(private var fabricList: List<FabricScrap>) :
    RecyclerView.Adapter<FabricAdapter.FabricViewHolder>() {

    fun updateData(newList: List<FabricScrap>) {
        fabricList = newList
        notifyDataSetChanged()
    }

    class FabricViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.txtFabricTitle)
        val image: ImageView = view.findViewById(R.id.imgFabric)
        val amount: TextView = view.findViewById(R.id.txtFabricAmount)
        val price: TextView = view.findViewById(R.id.txtFabricPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FabricViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_fabric, parent, false)
        return FabricViewHolder(view)
    }

    override fun onBindViewHolder(holder: FabricViewHolder, position: Int) {
        val item = fabricList[position]
        holder.title.text = item.title
        holder.amount.text = item.amount
        holder.price.text = item.price
        
        if (item.imageUrl.isNotEmpty() && item.imageUrl.startsWith("http")) {
            holder.image.load(item.imageUrl) {
                crossfade(true)
                placeholder(R.drawable.fabric_one)
                error(R.drawable.fabric_one)
            }
        } else {
            // Default icon if no cloud image exists yet
            holder.image.setImageResource(R.drawable.fabric_one)
        }

        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, DetailActivity::class.java).apply {
                putExtra("id", item.id)
                putExtra("title", item.title)
                putExtra("material", item.material)
                putExtra("amount", item.amount)
                putExtra("price", item.price)
                putExtra("phone", item.phone)
                putExtra("email", item.publisherEmail)
                putExtra("publisherId", item.publisherId)
                putExtra("imageUrl", item.imageUrl)
                putExtra("latitude", item.latitude)
                putExtra("longitude", item.longitude)
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = fabricList.size
}