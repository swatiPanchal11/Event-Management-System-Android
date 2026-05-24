package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Model.Coupon
import com.netratechnosys.eventhive.R

class CouponAdapter(
    private var coupons: List<Coupon>,
    private val onRedeemClick: (Coupon) -> Unit // callback for redeem
) : RecyclerView.Adapter<CouponAdapter.CouponViewHolder>() {

    // Update adapter data
    fun updateData(newCoupons: List<Coupon>) {
        coupons = newCoupons
        notifyDataSetChanged()
    }

    inner class CouponViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDiscount: TextView = itemView.findViewById(R.id.tvDiscount)
        val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        val btnRedeem: TextView = itemView.findViewById(R.id.btnRedeem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CouponViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_coupon, parent, false)
        return CouponViewHolder(view)
    }

    override fun onBindViewHolder(holder: CouponViewHolder, position: Int) {
        val coupon = coupons[position]
        holder.tvDiscount.text = coupon.discount
        holder.tvDescription.text = coupon.description

        // Set redeem click listener
        holder.btnRedeem.setOnClickListener {
            onRedeemClick(coupon)
        }
    }

    override fun getItemCount() = coupons.size
}
