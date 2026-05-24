package com.babycare.tummytime.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreRepository {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val caretakers get() = db.collection("caretakers")
    private val sessions get() = db.collection("sessions")
    private val quotaDoc get() = db.collection("config").document("quota")

    fun observeCaretakers(): Flow<List<Caretaker>> = callbackFlow {
        val reg = caretakers.orderBy("createdAt").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { it.toObject(Caretaker::class.java) } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeQuota(): Flow<Quota> = callbackFlow {
        val reg = quotaDoc.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(Quota())
                return@addSnapshotListener
            }
            val q = snap?.toObject(Quota::class.java) ?: Quota()
            trySend(q)
        }
        awaitClose { reg.remove() }
    }

    fun observeSessions(): Flow<List<Session>> = callbackFlow {
        val reg = sessions.orderBy("startedAt", Query.Direction.DESCENDING)
            .limit(500)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(Session::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun ensureDefaultCaretakers() {
        val existing = caretakers.get().await()
        if (existing.isEmpty) {
            caretakers.add(
                Caretaker(name = "Jenny", color = 0xFFFFB6C1, createdAt = System.currentTimeMillis())
            ).await()
            caretakers.add(
                Caretaker(name = "Ryan", color = 0xFFA7D8F5, createdAt = System.currentTimeMillis() + 1)
            ).await()
        }
    }

    suspend fun ensureDefaultQuota() {
        val snap = quotaDoc.get().await()
        if (!snap.exists()) {
            quotaDoc.set(Quota()).await()
        }
    }

    suspend fun addCaretaker(name: String, color: Long, photoBase64: String?) {
        caretakers.add(
            Caretaker(
                name = name,
                color = color,
                photoBase64 = photoBase64,
                createdAt = System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun updateCaretakerPhoto(id: String, photoBase64: String) {
        caretakers.document(id).update("photoBase64", photoBase64).await()
    }

    suspend fun updateCaretaker(id: String, name: String, color: Long) {
        caretakers.document(id).update(mapOf("name" to name, "color" to color)).await()
    }

    suspend fun deleteCaretaker(id: String) {
        caretakers.document(id).delete().await()
    }

    suspend fun setQuota(sessionMinutes: Int, sessionsPerDay: Int) {
        quotaDoc.set(
            Quota(
                sessionMinutes = sessionMinutes,
                sessionsPerDay = sessionsPerDay,
                updatedAt = System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun logSession(session: Session) {
        sessions.add(session).await()
    }

    suspend fun clearAllSessions() {
        val snap = sessions.get().await()
        val batch = db.batch()
        snap.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }
}
