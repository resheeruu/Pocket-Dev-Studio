package com.pocketdevstudio.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.data.ProjectRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: ProjectRepository) : ViewModel() {
    val projects: StateFlow<List<ProjectEntity>> = repository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun addProject(name: String, path: String) {
        viewModelScope.launch { repository.addProject(name, path) }
    }

    companion object {
        fun factory(repository: ProjectRepository) = viewModelFactory {
            initializer { DashboardViewModel(repository) }
        }
    }
}
