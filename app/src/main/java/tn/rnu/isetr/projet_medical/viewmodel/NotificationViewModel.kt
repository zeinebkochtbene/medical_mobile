package tn.rnu.isetr.projet_medical.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.rnu.isetr.projet_medical.data.NotificationDto
import tn.rnu.isetr.projet_medical.data.Resource
import tn.rnu.isetr.projet_medical.repository.NotificationRepository

class NotificationViewModel(private val repo: NotificationRepository) : ViewModel() {

    private val _notifications = MutableLiveData<Resource<List<NotificationDto>>>()
    val notifications: LiveData<Resource<List<NotificationDto>>> get() = _notifications

    private val _nonLues = MutableLiveData<Long>()
    val nonLues: LiveData<Long> get() = _nonLues

    fun charger() {
        _notifications.value = Resource.Loading
        viewModelScope.launch {
            _notifications.value = repo.getNotifications()
            val r = repo.getNonLues()
            if (r is Resource.Success) _nonLues.value = r.data.count
        }
    }

    fun marquerLue(id: Long) {
        viewModelScope.launch {
            if (repo.marquerLue(id)) charger()
        }
    }

    fun marquerToutesLues() {
        viewModelScope.launch {
            if (repo.marquerToutesLues()) charger()
        }
    }

    fun chargerCompteur() {
        viewModelScope.launch {
            val r = repo.getNonLues()
            if (r is Resource.Success) _nonLues.value = r.data.count
        }
    }
}