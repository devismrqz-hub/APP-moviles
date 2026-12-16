package com.devisalonso.pixfertas.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.devisalonso.pixfertas.R
import com.devisalonso.pixfertas.auth.FirebaseAuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthScreen(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:StringRes val action: Int,
) {
    LOGIN(R.string.login_title, R.string.login_description, R.string.login_action),
    REGISTER(R.string.register_title, R.string.register_description, R.string.register_action),
    RESET(R.string.reset_title, R.string.reset_description, R.string.reset_action),
    ACCOUNT(R.string.catalog_title, R.string.catalog_description, R.string.logout_action),
}

data class AuthState(
    val screen: AuthScreen,
    val busy: Boolean = false,
    @param:StringRes val message: Int? = null,
    val messageIsError: Boolean = false,
)

class AuthViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val repository = FirebaseAuthRepository.create(application)
    val isConfigured: Boolean get() = repository != null
    private val initialScreen = savedState.get<String>(SCREEN_KEY)
        ?.let(AuthScreen::valueOf) ?: AuthScreen.LOGIN
    private val currentUser = repository?.user
    private val mutableState = MutableStateFlow(
        AuthState(
            screen = if (currentUser == null) initialScreen else AuthScreen.ACCOUNT,
        )
    )
    val state = mutableState.asStateFlow()

    private val sessionListener = repository?.observeSession { user ->
        mutableState.update { current ->
            when {
                user != null -> current.copy(
                    screen = AuthScreen.ACCOUNT,
                    message = null,
                )
                current.screen == AuthScreen.ACCOUNT -> current.copy(
                    screen = AuthScreen.LOGIN,
                    message = null,
                )
                else -> current
            }
        }
        if (user != null) savedState[SCREEN_KEY] = AuthScreen.LOGIN.name
    }

    fun open(screen: AuthScreen) {
        if (mutableState.value.busy || mutableState.value.screen == AuthScreen.ACCOUNT) return
        savedState[SCREEN_KEY] = screen.name
        mutableState.update { it.copy(screen = screen, message = null) }
    }

    fun submit(email: String, password: String) {
        val screen = mutableState.value.screen
        runRequest(screen) { auth ->
            when (screen) {
                AuthScreen.LOGIN -> auth.signIn(email, password)
                AuthScreen.REGISTER -> auth.register(email, password)
                AuthScreen.RESET -> {
                    auth.sendReset(email)
                    report(R.string.reset_sent, isError = false)
                }
                AuthScreen.ACCOUNT -> auth.signOut()
            }
        }
    }

    fun signInWithGoogle(idToken: String) = runRequest(AuthScreen.LOGIN, withGoogle = true) {
        it.signInWithGoogle(idToken)
    }

    fun report(@StringRes message: Int, isError: Boolean = true) {
        mutableState.update { it.copy(message = message, messageIsError = isError) }
    }

    private fun runRequest(
        screen: AuthScreen,
        withGoogle: Boolean = false,
        action: suspend (FirebaseAuthRepository) -> Unit,
    ) {
        if (mutableState.value.busy) return
        val auth = repository
        if (auth == null) {
            report(R.string.firebase_unavailable)
            return
        }

        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                action(auth)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                report(messageFor(exception, screen, withGoogle))
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    @StringRes
    private fun messageFor(exception: Exception, screen: AuthScreen, withGoogle: Boolean): Int {
        when (exception) {
            is FirebaseNetworkException -> return R.string.network_error
            is FirebaseTooManyRequestsException -> return R.string.too_many_requests
        }
        val errorCode = (exception as? FirebaseAuthException)?.errorCode
        return when {
            errorCode == "ERROR_OPERATION_NOT_ALLOWED" -> R.string.provider_disabled
            errorCode == "ERROR_WEAK_PASSWORD" -> R.string.password_policy
            withGoogle -> R.string.google_error
            screen == AuthScreen.REGISTER -> R.string.register_failed
            screen == AuthScreen.LOGIN -> R.string.invalid_login
            else -> R.string.auth_error
        }
    }

    override fun onCleared() {
        sessionListener?.close()
        super.onCleared()
    }

    private companion object {
        const val SCREEN_KEY = "auth_screen"
    }
}
