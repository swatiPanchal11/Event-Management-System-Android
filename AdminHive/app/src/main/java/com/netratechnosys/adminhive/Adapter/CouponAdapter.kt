package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Model.Coupon
import com.netratechnosys.adminhive.R

class CouponAdapter(
    private var coupons: MutableList<Coupon>,
    private val onEditClick: (Coupon) -> Unit
) : RecyclerView.Adapter<CouponAdapter.CouponViewHolder>() {

    inner class CouponViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val couponName: TextView = itemView.findViewById(R.id.cuponName)
        val discountPercent: TextView = itemView.findViewById(R.id.discountPrecent)
        val edit: ImageView = itemView.findViewById(R.id.edit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CouponViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_add_coupon, parent, false)
        return CouponViewHolder(view)
    }

    override fun onBindViewHolder(holder: CouponViewHolder, position: Int) {
        val coupon = coupons[position]

        holder.couponName.text = coupon.code
        holder.discountPercent.text =
            if (coupon.discount_type == "percentage") {
                "${coupon.discount_amount}%"
            } else {
                "₹${coupon.discount_amount}"
            }

        holder.edit.setOnClickListener {
            onEditClick(coupon)
        }
    }

    override fun getItemCount(): Int = coupons.size

    fun updateData(newList: List<Coupon>) {
        coupons.clear()
        coupons.addAll(newList)
        notifyDataSetChanged()
    }
}
