package tn.rnu.isetr.projet_medical.ui.search

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.rnu.isetr.projet_medical.MedApplication
import tn.rnu.isetr.projet_medical.R
import tn.rnu.isetr.projet_medical.data.ChatbotContext
import tn.rnu.isetr.projet_medical.data.MedecinResponseDTO
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.data.Specialite
import tn.rnu.isetr.projet_medical.databinding.FragmentSearchBinding
import tn.rnu.isetr.projet_medical.ui.creneau.CreneauFragment
import tn.rnu.isetr.projet_medical.viewmodel.AppViewModelFactory
import tn.rnu.isetr.projet_medical.viewmodel.MedecinViewModel

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MedecinAdapter

    private val viewModel: MedecinViewModel by viewModels {
        AppViewModelFactory {
            MedecinViewModel(
                (requireActivity().application as MedApplication).medecinRepository
            )
        }
    }

    // Les filtres choisis par l'utilisateur
    private var specialiteId: Long? = null
    private var localisation: String? = null

    // Les listes reçues du ViewModel
    private var specialites: List<Specialite> = emptyList()
    private var localisations: List<String> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // La liste des médecins
        adapter = MedecinAdapter(emptyList()) { medecin -> ouvrirCreneaux(medecin) }
        binding.recyclerMedecins.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerMedecins.adapter = adapter

        // 1. On observe les médecins
        viewModel.state.observe(viewLifecycleOwner) { etat ->
            when (etat) {
                is Resource.Success -> {
                    adapter.updateData(etat.data)
                    if (etat.data.isEmpty()) {
                        Toast.makeText(
                            requireContext(),
                            "Aucun médecin trouvé pour ces critères.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                is Resource.Error -> Toast.makeText(requireContext(), etat.message, Toast.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        // 2. On garde les spécialités et les localisations quand elles arrivent
        viewModel.specialites.observe(viewLifecycleOwner) { etat ->
            if (etat is Resource.Success) specialites = etat.data
        }
        viewModel.localisations.observe(viewLifecycleOwner) { etat ->
            if (etat is Resource.Success) localisations = etat.data
        }

        // 3. La recherche par texte
        binding.etSearch.doOnTextChanged { texte, _, _, _ ->
            viewModel.rechercher(texte.toString())
        }

        // 4. Les trois boutons de filtre
        binding.btnFilterToutes.setOnClickListener {
            specialiteId = null
            localisation = null
            binding.btnFilterSpecialite.text = "Spécialité"
            binding.btnFilterLocalisation.text = "Localisation"
            majStyleFiltres()
            viewModel.charger()
        }
        binding.btnFilterSpecialite.setOnClickListener { choisirSpecialite() }
        binding.btnFilterLocalisation.setOnClickListener { choisirLocalisation() }

        majStyleFiltres()
    }

    // Le patient choisit une spécialité dans une liste
    private fun choisirSpecialite() {
        if (specialites.isEmpty()) {
            Toast.makeText(requireContext(), "Chargement des spécialités…", Toast.LENGTH_SHORT).show()
            viewModel.chargerSpecialites()
            return
        }
        val noms = specialites.map { it.nom.toString() }.toTypedArray()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Spécialité")
            .setItems(noms) { _, index ->
                val choix = specialites[index]
                specialiteId = choix.id
                binding.btnFilterSpecialite.text = choix.nom.toString()
                majStyleFiltres()
                viewModel.filtrerParCriteres(specialiteId, localisation)
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    // Le patient choisit une localisation dans une liste
    private fun choisirLocalisation() {
        if (localisations.isEmpty()) {
            Toast.makeText(requireContext(), "Chargement des localisations…", Toast.LENGTH_SHORT).show()
            viewModel.chargerLocalisations()
            return
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Localisation")
            .setItems(localisations.toTypedArray()) { _, index ->
                localisation = localisations[index]
                binding.btnFilterLocalisation.text = localisation
                majStyleFiltres()
                viewModel.filtrerParCriteres(specialiteId, localisation)
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    // Un filtre actif devient vert plein, un filtre inactif devient blanc
    private fun majStyleFiltres() {
        styler(binding.btnFilterToutes, specialiteId == null && localisation == null)
        styler(binding.btnFilterSpecialite, specialiteId != null)
        styler(binding.btnFilterLocalisation, localisation != null)
    }

    private fun styler(bouton: MaterialButton, actif: Boolean) {
        val teal = requireContext().getColor(R.color.teal_primary)
        if (actif) {
            bouton.backgroundTintList = ColorStateList.valueOf(teal)
            bouton.setTextColor(Color.WHITE)
            bouton.iconTint = ColorStateList.valueOf(Color.WHITE)
            bouton.strokeWidth = 0
        } else {
            bouton.backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            bouton.setTextColor(Color.parseColor("#1F2D2B"))
            bouton.iconTint = ColorStateList.valueOf(teal)
            bouton.strokeColor = ColorStateList.valueOf(Color.parseColor("#D5E0DD"))
            bouton.strokeWidth = (1 * resources.displayMetrics.density).toInt()
        }
    }

    private fun ouvrirCreneaux(m: MedecinResponseDTO) {
        parentFragmentManager.beginTransaction()
            .replace(
                R.id.fragmentContainer,
                CreneauFragment.newInstance(
                    m.id,
                    "Dr. ${m.prenom} ${m.nom}",
                    ChatbotContext.resume,
                    ChatbotContext.specialite
                )
            )
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}