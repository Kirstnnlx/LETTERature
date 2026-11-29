package com.example.letterature.model

import android.content.Context
import com.example.letterature.data.local.LetterDatabase
import com.example.letterature.data.local.PendingLetterDao
import com.example.letterature.data.local.PendingLetterEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object IncomingLetterManager {

    private lateinit var pendingLetterDao: PendingLetterDao

    private val storageMutex = Mutex()

    private val _pendingLetters =
        MutableStateFlow<List<IncomingLetter>>(emptyList())

    val pendingLetters: StateFlow<List<IncomingLetter>> =
        _pendingLetters.asStateFlow()

    // INITIALIZE PERSISTENT STORAGE

    suspend fun initialize(context: Context) {

        storageMutex.withLock {

            pendingLetterDao =
                LetterDatabase
                    .getDatabase(context.applicationContext)
                    .pendingLetterDao()

            refreshPendingLetters()
        }
    }

    // RESTORE PENDING REQUESTS FROM ROOM

    private suspend fun refreshPendingLetters() {

        val storedLetters = withContext(Dispatchers.IO) {

            pendingLetterDao
                .getAllPendingLetters()
                .first()
        }

        _pendingLetters.value =
            storedLetters.mapNotNull { entity ->

                val letter =
                    LetterProtocol.decode(
                        entity.encodedLetter
                    )

                letter?.let {

                    IncomingLetter(
                        letter = it,
                        senderAddress = entity.senderAddress,
                        receivedAt = entity.receivedAt
                    )
                }
            }
    }

    // STORE AN INCOMING LETTER PERMANENTLY

    suspend fun addIncomingLetter(
        incomingLetter: IncomingLetter
    ) {

        storageMutex.withLock {

            val entity = PendingLetterEntity(

                id = incomingLetter.letter.id,

                encodedLetter = LetterProtocol.encode(
                    incomingLetter.letter
                ),

                senderAddress =
                    incomingLetter.senderAddress,

                receivedAt =
                    incomingLetter.receivedAt
            )

            withContext(Dispatchers.IO) {

                pendingLetterDao.insertPendingLetter(
                    entity
                )
            }

            refreshPendingLetters()
        }
    }

    // RETRIEVE A SPECIFIC INCOMING REQUEST

    fun getIncomingLetter(
        letterId: String
    ): IncomingLetter? {

        return _pendingLetters.value.firstOrNull {

            it.letter.id == letterId
        }
    }

    // REMOVE A REQUEST FROM ROOM AND INBOX

    suspend fun removeIncomingLetter(
        letterId: String
    ) {

        storageMutex.withLock {

            withContext(Dispatchers.IO) {

                pendingLetterDao.deletePendingLetter(
                    letterId
                )
            }

            refreshPendingLetters()
        }
    }

    // CHECK WHETHER A REQUEST EXISTS

    fun hasIncomingLetter(
        letterId: String
    ): Boolean {

        return _pendingLetters.value.any {

            it.letter.id == letterId
        }
    }
}
