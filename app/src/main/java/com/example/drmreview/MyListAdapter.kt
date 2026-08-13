package com.example.drmreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MyListAdapter(private val data: List<ListItem>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_ITEM = 0
        const val TYPE_HEADER = 1
    }

    override fun getItemViewType(position: Int): Int {
        return if (data[position].isHeader) TYPE_HEADER else TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType == TYPE_HEADER) {
            val context = parent.context
            val textView = TextView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )

                // Resolve Material TextAppearance to support runtime font scaling and system settings
                val typedValue = android.util.TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.textAppearanceTitleMedium, typedValue, true)
                setTextAppearance(typedValue.resourceId)

                // Apply bold style on top of the text appearance
                setTypeface(null, android.graphics.Typeface.BOLD)

                // Convert dynamic DP values to pixels to prevent spacing anomalies across different screens
                val density = context.resources.displayMetrics.density
                val paddingTop = (24 * density).toInt()   // 24dp top padding
                val paddingBottom = (8 * density).toInt() // 8dp bottom padding
                setPadding(0, paddingTop, 0, paddingBottom)

                textAlignment = View.TEXT_ALIGNMENT_CENTER

                // Resolve colorOnSurface to enforce high contrast against the window background
                val colorValue = android.util.TypedValue()
                context.theme.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, colorValue, true)
                setTextColor(colorValue.data)
            }
            return HeaderViewHolder(textView)
        }
        return MyViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.list_item, parent, false)
        )
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is HeaderViewHolder) {
            (holder.itemView as TextView).text = data[position].drmParameter
        } else if (holder is MyViewHolder) {
            holder.drmParameter.text = data[position].drmParameter

            if (data[position].returnValue.isEmpty()) {
                holder.returnValue.visibility = View.GONE
            } else {
                holder.returnValue.visibility = View.VISIBLE
                holder.returnValue.text = data[position].returnValue
            }

            if (data[position].description.isEmpty()) {
                holder.description.visibility = View.GONE
                holder.divider.visibility = View.GONE
            } else {
                holder.description.visibility = View.VISIBLE
                holder.description.text = data[position].description
                holder.divider.visibility = View.VISIBLE
            }
        }
    }

    override fun getItemCount(): Int = data.size

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)
}