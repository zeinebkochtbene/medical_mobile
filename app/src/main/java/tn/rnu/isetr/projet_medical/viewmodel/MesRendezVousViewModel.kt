package tn.rnu.isetr.projet_medical.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.data.SessionManager
import tn.rnu.isetr.projet_medical.data.model.RendezVousResponse
import tn.rnu.isetr.projet_medical.repository.RendezVousRepository

class MesRendezVousViewModel(private val repo: RendezVousRepository) : ViewModel() {

    private val _state = MutableLiveData<Resource<List<RendezVousResponse>>>()
    val state: LiveData<Resource<List<RendezVousResponse>>> get() = _state

    private val _cancelState = MutableLiveData<Resource<Boolean>>()
    val cancelState: LiveData<Resource<Boolean>> get() = _cancelState

    init { chargerRendezVous() }

    fun chargerRendezVous() {
        _state.value = Resource.Loading
        viewModelScope.launch { _state.value = repo.getMesRendezVous() }
    }

    fun annulerRendezVous(id: Long) {
        viewModelScope.launch {
            val r = repo.annuler(id)
            _cancelState.value = r
            if (r is Resource.Success) chargerRendezVous()
        }
    }
}