package tn.rnu.isetr.projet_medical.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.rnu.isetr.projet_medical.data.Resource

import tn.rnu.isetr.projet_medical.data.model.RendezVousResponse
import tn.rnu.isetr.projet_medical.repository.HomeRepository

class HomeViewModel(private val repo: HomeRepository) : ViewModel() {

    private val _prochainRdv = MutableLiveData<Resource<RendezVousResponse?>>()
    val prochainRdv: LiveData<Resource<RendezVousResponse?>> = _prochainRdv

    fun charger() {
        _prochainRdv.value = Resource.Loading
        viewModelScope.launch { _prochainRdv.value = repo.getProchainRendezVous() }
    }
}