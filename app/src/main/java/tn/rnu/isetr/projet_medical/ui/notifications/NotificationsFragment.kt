package tn.rnu.isetr.projet_medical.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.databinding.FragmentNotificationsBinding
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.NotificationViewModel

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: NotificationAdapter

    private val viewModel: NotificationViewModel by viewModels {
        AppViewModelFactory {
            NotificationViewModel(
                (requireActivity().application as MedApplication).notificationRepository
            )
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = NotificationAdapter(emptyList()) { notification ->
            if (!notification.lue) viewModel.marquerLue(notification.id)
        }
        binding.recyclerNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerNotifications.adapter = adapter

        binding.btnToutLu.setOnClickListener { viewModel.marquerToutesLues() }

        viewModel.notifications.observe(viewLifecycleOwner) { etat ->
            binding.progressBar.visibility = if (etat is Resource.Loading) View.VISIBLE else View.GONE
            when (etat) {
                is Resource.Success -> {
                    adapter.updateData(etat.data)
                    binding.tvVide.visibility = if (etat.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is Resource.Error -> Toast.makeText(requireContext(), etat.message, Toast.LENGTH_LONG).show()
                is Resource.Loading -> binding.tvVide.visibility = View.GONE
            }
        }

        viewModel.nonLues.observe(viewLifecycleOwner) { nombre ->
            binding.tvTitreEcran.text =
                if (nombre > 0) "Notifications ($nombre)" else "Notifications"
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.charger()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}