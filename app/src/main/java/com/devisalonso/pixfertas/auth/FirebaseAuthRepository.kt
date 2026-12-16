package com.devisalonso.pixfertas.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository private constructor(
    private val auth: FirebaseAuth,
    private val context: Context,
) {
    val user: FirebaseUser? get() = auth.currentUser

    fun observeSession(onChange: (FirebaseUser?) -> Unit): AutoCloseable {
        val listener = FirebaseAuth.AuthStateListener { onChange(it.currentUser) }
        auth.addAuthStateListener(listener)
        return AutoCloseable { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential).await()
    }

    suspend fun sendReset(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (exception: FirebaseAuthInvalidUserException) {
            // Misma respuesta si el proyecto todavía permite distinguir correos registrados.
            if (exception.errorCode != "ERROR_USER_NOT_FOUND") throw exception
        }
    }

    suspend fun signOut() {
        auth.signOut()
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // La sesión de Firebase ya terminó.
        }
    }

    companion object {
        fun create(context: Context): FirebaseAuthRepository? {
            val app = FirebaseApp.initializeApp(context) ?: return null
            val auth = FirebaseAuth.getInstance(app)
            auth.setLanguageCode("es")
            return FirebaseAuthRepository(auth, context.applicationContext)
        }
    }
}
