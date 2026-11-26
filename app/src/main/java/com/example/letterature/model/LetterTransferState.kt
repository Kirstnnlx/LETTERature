package com.example.letterature.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TransferStatus {

    IDLE,
    SENDING,
    AWAITING_CONFIRMATION,
    DELIVERED,
    FAILED
}

data class TransferState(

    val letterId: String? = null,
    val recipientName: String = "",
    val status: TransferStatus = TransferStatus.IDLE,
    val errorMessage: String? = null
)

object LetterTransferState {

    private val _state =
        MutableStateFlow(TransferState())

    val state: StateFlow<TransferState> =
        _state.asStateFlow()

    fun start(
        letterId: String,
        recipientName: String
    ) {

        _state.value = TransferState(
            letterId = letterId,
            recipientName = recipientName,
            status = TransferStatus.SENDING
        )
    }

    fun awaitingConfirmation(letterId: String) {

        val current = _state.value

        if (
            current.letterId != letterId ||
            current.status != TransferStatus.SENDING
        ) return

        _state.value = current.copy(
            status = TransferStatus.AWAITING_CONFIRMATION
        )
    }

    fun delivered(letterId: String) {

        val current = _state.value

        if (current.letterId != letterId) return

        if (
            current.status != TransferStatus.SENDING &&
            current.status != TransferStatus.AWAITING_CONFIRMATION
        ) return

        _state.value = current.copy(
            status = TransferStatus.DELIVERED,
            errorMessage = null
        )
    }

    fun failed(
        letterId: String,
        errorMessage: String
    ) {

        val current = _state.value

        if (current.letterId != letterId) return

        if (
            current.status != TransferStatus.SENDING &&
            current.status != TransferStatus.AWAITING_CONFIRMATION
        ) return

        _state.value = current.copy(
            status = TransferStatus.FAILED,
            errorMessage = errorMessage
        )
    }

    fun reset() {

        _state.value = TransferState()
    }
}
