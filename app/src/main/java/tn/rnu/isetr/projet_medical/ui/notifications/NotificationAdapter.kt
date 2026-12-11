package tn.rnu.isetr.projet_medical.ui.notifications

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import tn.rnu.isetr.projet_medical.R
import tn.rnu.isetr.projet_medical.data.NotificationDto

class NotificationAdapter(
    private var liste: List<NotificationDto>,
    private val onClick: (NotificationDto) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val root: LinearLayout = view.findViewById(R.id.itemRoot)
        val titre: TextView = view.findViewById(R.id.tvTitre)
        val message: TextView = view.findViewById(R.id.tvMessage)
        val date: TextView = view.findViewById(R.id.tvDate)
    }

    fun updateData(nouvelle: List<NotificationDto>) {
        liste = nouvelle
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return VH(v)
    }

    override fun getItemCount() = liste.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val n = liste[position]
        holder.titre.text = n.titre ?: ""
        holder.message.text = n.message ?: ""
        holder.date.text = (n.dateCreation ?: "").take(16).replace("T", " ")

        // Non lue : fond bleu clair. Lue : fond blanc.
        holder.root.setBackgroundResource(
            if (n.lue) R.drawable.bubble_bot else R.drawable.banner_bg
        )
        holder.titre.setTypeface(null, if (n.lue) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)

        holder.itemView.setOnClickListener { onClick(n) }
    }
}