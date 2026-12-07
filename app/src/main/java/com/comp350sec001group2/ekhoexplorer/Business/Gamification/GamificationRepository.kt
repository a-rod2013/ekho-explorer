package com.comp350sec001group2.ekhoexplorer.Business.Gamification

import com.comp350sec001group2.ekhoexplorer.Business.Database.FirestoreService
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.tasks.await

class GamificationRepository(private val service: FirestoreService) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeLeaderboard(userId: String): Flow<List<TokenLeader>> = flow {
        require(userId.isNotBlank())
        val observations = service.execute(JournalObservationSource(userId))
        val firestore = observations.firestore
        val query = firestore.collection("tokenLeaderboard")
            .orderBy("balance", Query.Direction.DESCENDING)
            .limit(10)

        val wallet = firestore.collection("gamification").document(userId)
        firestore.runTransaction { tx ->
            tx.get(wallet).getLong("balance")?.let { balance ->
                tx.set(firestore.collection("tokenLeaderboard").document(userId), mapOf("balance" to balance))
            }
        }.await()

        emitAll(query.observeLeaderboardWallets().distinctUntilChanged().mapLatest { wallets ->
            coroutineScope {
                wallets.map { (id, balance) ->
                    async {
                        // Individual profile reads are already allowed by the user rules.
                        val profile = firestore.collection("users").document(id).get().await()
                        TokenLeader(
                            userId = id,
                            username = profile.getString("username")
                                ?.takeIf { it.isNotBlank() } ?: "Explorer",
                            balance = balance,
                        )
                    }
                }.awaitAll()
            }
        })
    }

    private fun Query.observeLeaderboardWallets(): Flow<List<Pair<String, Long>>> = callbackFlow {
        val listener = addSnapshotListener { snapshot, error ->
            if (error != null) close(error)
            else if (snapshot != null) {
                try {
                    trySend(snapshot.documents.map { document ->
                        val balance = requireNotNull(document.getLong("balance"))
                        check(balance >= 0L) { "The token balance is invalid." }
                        document.id to balance
                    })
                } catch (failure: Exception) { close(failure) }
            }
        }
        awaitClose { listener.remove() }
    }.conflate()

    fun observeTokens(userId: String): Flow<TokenBalance> = flow {
        require(userId.isNotBlank())
        val observations = service.execute(JournalObservationSource(userId))
        val wallet = observations.firestore.collection("gamification").document(userId)
        emitAll(combine(
            observations.observeIds(),
            wallet.collection("journalClaims").observeIds(),
            wallet.observeBalance(),
        ) { observationIds, claimedIds, balance ->
            TokenBalance(balance, (observationIds - claimedIds).size.toLong() * TOKENS_PER_OBSERVATION)
        }.distinctUntilChanged())
    }

    suspend fun playSlots(userId: String, spinId: String, candidate: SlotSpinResult): SlotSpinResult {
        require(userId.isNotBlank())
        val observations = service.execute(JournalObservationSource(userId))
        val wallet = observations.firestore.collection("gamification").document(userId)
        return settleSlotSpin(wallet, spinId, candidate)
    }

    suspend fun claimTokens(userId: String): Long {
        require(userId.isNotBlank())
        val observations = service.execute(JournalObservationSource(userId))
        val wallet = observations.firestore.collection("gamification").document(userId)
        val (entries, claimedIds) = coroutineScope {
            val entries = async { observations.get(Source.SERVER).await() }
            val claims = async { wallet.collection("journalClaims").get(Source.SERVER).await() }
            entries.await() to claims.await().documents.map { it.id }.toSet()
        }
        var total = 0L
        for (entry in entries.documents.sortedBy { it.id }) {
            currentCoroutineContext().ensureActive()
            if (entry.id !in claimedIds) total += claimObservation(wallet, entry.reference)
        }
        return total
    }

    private suspend fun claimObservation(wallet: DocumentReference, observation: DocumentReference): Long {
        val receipt = wallet.collection("journalClaims").document(observation.id)
        return wallet.firestore.runTransaction { tx ->
            if (tx.get(receipt).exists()) return@runTransaction 0L
            if (!tx.get(observation).exists()) return@runTransaction 0L
            val balance = tx.get(wallet).getLong("balance") ?: 0L
            check(balance in 0L..(Long.MAX_VALUE - TOKENS_PER_OBSERVATION)) {
                "The token balance is invalid."
            }
            tx.set(receipt, mapOf("tokens" to TOKENS_PER_OBSERVATION,
                "claimedAt" to FieldValue.serverTimestamp()))
            tx.set(wallet, mapOf("balance" to balance + TOKENS_PER_OBSERVATION,
                "lastObservationId" to observation.id, "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge())
            tx.set(wallet.firestore.collection("tokenLeaderboard").document(wallet.id),
                mapOf("balance" to balance + TOKENS_PER_OBSERVATION))
            TOKENS_PER_OBSERVATION
        }.await()
    }

    private fun Query.observeIds(): Flow<Set<String>> = callbackFlow {
        val listener = addSnapshotListener { snapshot, error ->
            if (error != null) close(error)
            else if (snapshot != null) trySend(snapshot.documents.map { it.id }.toSet())
        }
        awaitClose { listener.remove() }
    }.conflate()

    private fun DocumentReference.observeBalance(): Flow<Long> = callbackFlow {
        val listener = addSnapshotListener { snapshot, error ->
            if (error != null) close(error)
            else if (snapshot != null) {
                try {
                    val balance = snapshot.getLong("balance") ?: 0L
                    check(balance >= 0L) { "The token balance is invalid." }
                    trySend(balance)
                } catch (failure: Exception) { close(failure) }
            }
        }
        awaitClose { listener.remove() }
    }.conflate()

    private companion object { const val TOKENS_PER_OBSERVATION = 4L }
}

data class TokenLeader(
    val userId: String,
    val username: String,
    val balance: Long,
)
