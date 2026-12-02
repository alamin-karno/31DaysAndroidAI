package com.fluttx.a31daysandroidai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiUiState(
    val prompt: String = "",
    val reply: String = "",
    val tokenCount: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AiViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-2.5-flash")

    fun updatePrompt(newPrompt: String) {
        _uiState.update { it.copy(prompt = newPrompt) }
    }

    fun sendPrompt() {
        val currentPrompt = _uiState.value.prompt.trim()
        if (currentPrompt.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, reply = "", tokenCount = null) }
            try {
                // 1. Count tokens before sending
                val countResult = model.countTokens(currentPrompt)
                val tokens = countResult.totalTokens

                // 2. Generate content from Gemini
                val response = model.generateContent(currentPrompt)
                val textResponse = response.text ?: "No response text."

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        reply = textResponse,
                        tokenCount = tokens
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "An unexpected error occurred."
                    )
                }
            }
        }
    }
}
