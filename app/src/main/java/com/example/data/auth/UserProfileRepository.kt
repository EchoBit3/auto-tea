package com.example.data.auth

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.security.SecurityValidators
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val MAX_DISPLAY_NAME_LEN = 80
private const val MAX_EMAIL_LEN = 160
private const val MAX_PHOTO_URL_LEN = 500
private const val FALLBACK_OPERATOR_NAME = "Operador RoverLink"

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Synchronizes the signed-in Google operator profile under `/users/{uid}` using the
 * provisioned named Firestore database (`R.string.firestore_database_id`).
 */
class UserProfileRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google antes de acceder a Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión activa no coincide con el perfil solicitado." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Upserts the authenticated operator profile while preserving immutable `userId` and `createdAt`.
     */
    suspend fun syncSignedInProfile(user: FirebaseUser): Result<Unit> {
        var docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Sesión cambiada; se omite escritura cruzada." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val cleanName = SecurityValidators.sanitizeDeviceName(
                rawName = user.displayName,
                fallback = FALLBACK_OPERATOR_NAME
            ).take(MAX_DISPLAY_NAME_LEN)
            val cleanEmail = user.email?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_EMAIL_LEN)
            val cleanPhoto = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_PHOTO_URL_LEN)

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) updatePayload["email"] = cleanEmail
                if (cleanPhoto != null) updatePayload["photoUrl"] = cleanPhoto
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail != null) createPayload["email"] = cleanEmail
                if (cleanPhoto != null) createPayload["photoUrl"] = cleanPhoto
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
