package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.OperatorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionUiState(
    val operator: Operator? = null,
    val isLoading: Boolean = true
)

/**
 * Identity of the operator that is currently signed in.
 *
 * Deliberately separate from [PackageViewModel]: inventory concerns should not have
 * to know about the session, and every post-login screen (route, reports, about)
 * needs to render the operator chip without re-querying the database on its own.
 *
 * The session is a plain identifier held by [AppContainer.currentOperatorId]; this
 * view model resolves it to the persisted operator record.
 */
class SessionViewModel(
    private val operatorRepository: OperatorRepository,
    private val operatorId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    init {
        loadOperator()
    }

    private fun loadOperator() {
        val id = operatorId
        if (id == null) {
            _uiState.update { it.copy(operator = null, isLoading = false) }
            return
        }
        viewModelScope.launch {
            val operator = try {
                operatorRepository.getOperatorById(id)
            } catch (e: Exception) {
                null
            }
            _uiState.update { it.copy(operator = operator, isLoading = false) }
        }
    }
}
