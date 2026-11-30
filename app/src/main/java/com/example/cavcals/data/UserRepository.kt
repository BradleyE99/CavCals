package com.example.cavcals.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Writes the user's profile document at users/{uid}.
 *
 * Firebase Auth only stores login details (email, password hash, Google link). Anything else the
 * app wants to know about a person, like their name today and daily macro targets or group
 * membership later, lives in this Firestore document, keyed by the same uid. Analogy: Auth is the
 * ID card at the door, and users/{uid} is that person's file in the cabinet.
 *
 * The Firestore rules only let a signed-in user write their own users/{uid}.
 */
object UserRepository {

    private val firestore = FirebaseFirestore.getInstance()

    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    /** Creates the profile for a brand-new account. */
    suspend fun createProfile(uid: String, displayName: String?, email: String?, provider: String) {
        userDoc(uid).set(
            mapOf(
                "displayName" to displayName,
                "email" to email,
                "provider" to provider,
                // The server's clock, not the phone's, so every account is timestamped the same way.
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    /**
     * Google accounts can sign in many times, so only create the profile the first time.
     * Reading first keeps createdAt from being overwritten on every sign-in.
     */
    suspend fun createProfileIfMissing(uid: String, displayName: String?, email: String?, provider: String) {
        if (!userDoc(uid).get().await().exists()) {
            createProfile(uid, displayName, email, provider)
        }
    }
}
