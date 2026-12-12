package tn.rnu.isetr.projet_medical.ui.notifications

import android.graphics.Color
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import tn.rnu.isetr.projet_medical.R
import tn.rnu.isetr.projet_medical.data.NotificationDto
import java.text.SimpleDateFormat
import java.util.Locale

class NotificationAdapter(
    private var liste: List<NotificationDto>,
    private val onClick: (NotificationDto) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val root: LinearLayout = view.findViewById(R.id.itemRoot)
        val badge: ImageView = view.findViewById(R.id.ivBadge)
        val message: TextView = view.findViewById(R.id.tvMessage)
        val date: TextView = view.findViewById(R.id.tvDate)
        val pointNonLu: View = view.findViewById(R.id.vUnread)
    }

    private val formatEntree = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.FRENCH)
    private val formatSortie = SimpleDateFormat("d MMM 'à' HH:mm", Locale.FRENCH)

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
        val titre = (n.titre ?: "").trim()
        val message = (n.message ?: "").trim()

        // "Rendez-vous confirmé." en gras, puis le message sur la même ligne
        val titreAvecPoint = if (titre.isEmpty() || titre.endsWith(".")) titre else "$titre."
        val texte = SpannableStringBuilder(titreAvecPoint)
        texte.setSpan(StyleSpan(Typeface.BOLD), 0, texte.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        texte.append(" ").append(message)
        holder.message.text = texte

        holder.date.text = formaterDate(n.dateCreation)

        val t = titre.lowercase(Locale.FRENCH)
        when {
            t.contains("annul") -> {
                holder.badge.visibility = View.VISIBLE
                holder.badge.setBackgroundResource(R.drawable.bg_notif_badge_cancel)
                holder.badge.setImageResource(R.drawable.ic_notif_close)
            }
            t.contains("confirm") -> {
                holder.badge.visibility = View.VISIBLE
                holder.badge.setBackgroundResource(R.drawable.bg_notif_badge_ok)
                holder.badge.setImageResource(R.drawable.ic_notif_check)
            }
            else -> holder.badge.visibility = View.GONE
        }

        // Non lue : fond teinté + point. Lue : fond transparent, sans point.
        holder.root.setBackgroundColor(
            if (n.lue) Color.TRANSPARENT
            else ContextCompat.getColor(holder.itemView.context, R.color.notif_unread_bg)
        )
        holder.pointNonLu.visibility = if (n.lue) View.INVISIBLE else View.VISIBLE

        holder.itemView.setOnClickListener { onClick(n) }
    }

    private fun formaterDate(brut: String?): String {
        val s = (brut ?: "").take(16)
        return try {
            formatSortie.format(formatEntree.parse(s)!!)
        } catch (e: Exception) {
            s.replace("T", " ")
        }
    }
}