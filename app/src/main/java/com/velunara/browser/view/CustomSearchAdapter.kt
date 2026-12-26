package com.velunara.browser.view

import android.content.Context
import android.net.Uri
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.velunara.browser.R
import com.velunara.browser.engine.gecko.VelunaraEngineBridge
import com.velunara.browser.objects.CustomRedirect
import com.velunara.browser.objects.CustomSearchesHelper
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraBrowserUtils
import java.util.ArrayList

class CustomSearchAdapter(
    val context: Context,
    val url: String,
    val redirects: ArrayList<CustomRedirect>
) : RecyclerView.Adapter<RedirectsViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RedirectsViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_list, parent, false)
        com.velunara.browser.ui.theme.VelunaraFontHelper.applyTo(view)
        return RedirectsViewHolder(view)
    }

    override fun onBindViewHolder(holder: RedirectsViewHolder, position: Int) {
        val current = redirects[position]
        val source = holder.itemView.findViewById<TextView>(R.id.titleView)
        val target = holder.itemView.findViewById<TextView>(R.id.dateView)
        val remove = holder.itemView.findViewById<ImageView>(R.id.iconView)

        val typedValue = TypedValue()
        context.theme.resolveAttribute(R.attr.colorSurfaceContainerHighest, typedValue, true)
        val color = typedValue.data
        val albumCardView = holder.itemView.findViewById<CardView>(R.id.item_CardViewItem)
        albumCardView?.setCardBackgroundColor(color)
        val cardView = holder.itemView.findViewById<CardView>(R.id.item_cardView)
        cardView?.visibility = View.GONE

        remove?.visibility = View.VISIBLE
        source?.text = current.source
        target?.text = current.target
        VelunaraAndroidUtils.setHighLightedText(context, target, current.target, VelunaraAndroidUtils.domain(current.target))

        remove?.setOnClickListener {
            VelunaraToast.show(context, context.getString(R.string.hint_database), VelunaraToast.LENGTH_SHORT, context.getString(R.string.app_ok)) {
                val currentPos = holder.bindingAdapterPosition
                if (currentPos != RecyclerView.NO_POSITION && currentPos < redirects.size) {
                    redirects.removeAt(currentPos)
                    notifyItemRemoved(currentPos)
                    notifyItemRangeChanged(currentPos, itemCount)
                    try {
                        CustomSearchesHelper.saveRedirects(redirects)
                    } catch (e: Exception) {
                        throw RuntimeException(e)
                    }
                }
            }
        }

        holder.itemView.setOnClickListener {
            val controller = VelunaraEngineBridge.getBrowserController()
            controller?.hideSearch()
            val sp = PreferenceManager.getDefaultSharedPreferences(context)
            sp.edit().putString("sp_search_customSearches", current.target).apply()
            val t = VelunaraBrowserUtils.queryWrapper(context, url)
            if (VelunaraBrowserUtils.isURL(t)) {
                VelunaraBrowserUtils.intentURL(context, Uri.parse(t))
                sp.edit().putString("sp_search_customSearches", "").apply()
            } else {
                VelunaraToast.show(context, R.string.app_error)
            }
        }
    }

    override fun getItemCount(): Int = redirects.size

    fun addRedirect(redirect: CustomRedirect) {
        redirects.add(redirect)
        notifyItemInserted(itemCount - 1)
    }
}
