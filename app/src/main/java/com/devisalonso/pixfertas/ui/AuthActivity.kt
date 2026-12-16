package com.devisalonso.pixfertas.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.devisalonso.pixfertas.R
import com.devisalonso.pixfertas.auth.GoogleSignIn
import com.devisalonso.pixfertas.databinding.ActivityMainBinding
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {
    private val model: AuthViewModel by viewModels()
    private lateinit var binding: ActivityMainBinding
    private var renderedScreen: AuthScreen? = null
    private var selectingGoogle = false
    private val returnToLogin = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = model.open(AuthScreen.LOGIN)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        ViewCompat.setAccessibilityHeading(binding.auth.title, true)
        populateCatalog(binding.catalog, layoutInflater)
        onBackPressedDispatcher.addCallback(this, returnToLogin)
        bindListeners()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect(::render)
            }
        }
    }

    private fun applyInsets() {
        val maxContentWidth = (480 * resources.displayMetrics.density).toInt()
        binding.root.addOnLayoutChangeListener { view, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) ViewCompat.requestApplyInsets(view)
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime())
            val gutter = ((view.width - safe.left - safe.right - maxContentWidth) / 2)
                .coerceAtLeast(0)
            view.updatePadding(
                left = safe.left + gutter,
                top = safe.top,
                right = safe.right + gutter,
                bottom = maxOf(safe.bottom, keyboard.bottom),
            )
            insets
        }
    }

    private fun bindListeners() = with(binding.auth) {
        googleButton.setOnClickListener { selectGoogleAccount() }
        primaryButton.setOnClickListener { submit() }
        binding.catalog.logoutButton.setOnClickListener { model.submit("", "") }
        forgotButton.setOnClickListener { model.open(AuthScreen.RESET) }
        secondaryButton.setOnClickListener {
            val destination = when (model.state.value.screen) {
                AuthScreen.LOGIN -> AuthScreen.REGISTER
                else -> AuthScreen.LOGIN
            }
            model.open(destination)
        }
        emailInput.doAfterTextChanged { emailField.error = null }
        passwordInput.doAfterTextChanged { passwordField.error = null }
        val submitEditor: (Int) -> Boolean = { action ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
        emailInput.setOnEditorActionListener { _, action, _ -> submitEditor(action) }
        passwordInput.setOnEditorActionListener { _, action, _ -> submitEditor(action) }
    }

    private fun submit() = with(binding.auth) {
        val state = model.state.value
        if (state.busy || selectingGoogle || state.screen == AuthScreen.ACCOUNT) return

        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailField.error = getString(R.string.invalid_email)
            emailInput.requestFocus()
            return
        }
        val passwordError = when {
            state.screen == AuthScreen.RESET -> null
            password.isEmpty() -> R.string.missing_password
            state.screen == AuthScreen.REGISTER && password.length < 6 -> R.string.short_password
            else -> null
        }
        if (passwordError != null) {
            passwordField.error = getString(passwordError)
            passwordInput.requestFocus()
            return
        }
        hideKeyboard()
        model.submit(email, password)
    }

    private fun selectGoogleAccount() {
        if (selectingGoogle || model.state.value.busy) return
        hideKeyboard()
        if (!model.isConfigured) {
            model.report(R.string.firebase_unavailable)
            return
        }
        val clientId = googleClientId()
        if (clientId.isNullOrBlank()) {
            model.report(R.string.google_unavailable)
            return
        }

        selectingGoogle = true
        render(model.state.value)
        lifecycleScope.launch {
            try {
                val idToken = GoogleSignIn.requestIdToken(this@AuthActivity, clientId)
                model.signInWithGoogle(idToken)
            } catch (_: GetCredentialCancellationException) {
                // Cerrar el selector deja a la persona en el formulario.
            } catch (_: NoCredentialException) {
                model.report(R.string.google_no_account)
            } catch (_: GetCredentialException) {
                model.report(R.string.google_error)
            } catch (_: GoogleIdTokenParsingException) {
                model.report(R.string.google_error)
            } finally {
                selectingGoogle = false
                render(model.state.value)
            }
        }
    }

    // El complemento genera este recurso solo si el JSON contiene el cliente OAuth web.
    @SuppressLint("DiscouragedApi")
    private fun googleClientId(): String? {
        val resource = resources.getIdentifier("default_web_client_id", "string", packageName)
        return if (resource == 0) null else getString(resource)
    }

    private fun render(state: AuthState) = with(binding.auth) {
        val screen = state.screen
        val login = screen == AuthScreen.LOGIN
        val account = screen == AuthScreen.ACCOUNT
        val reset = screen == AuthScreen.RESET
        val busy = state.busy || selectingGoogle

        val changedScreen = renderedScreen != screen
        if (changedScreen) {
            if (renderedScreen != null) {
                passwordInput.text?.clear()
                hideKeyboard()
                binding.root.scrollTo(0, 0)
            }
            if (account) emailInput.text?.clear()
            emailField.error = null
            passwordField.error = null
            emailInput.imeOptions = (if (reset) EditorInfo.IME_ACTION_DONE else EditorInfo.IME_ACTION_NEXT) or
                EditorInfo.IME_FLAG_NO_EXTRACT_UI
            val registering = screen == AuthScreen.REGISTER
            emailInput.setAutofillHints(if (registering) "newUsername" else "username")
            passwordInput.setAutofillHints(if (registering) "newPassword" else "password")
            returnToLogin.isEnabled = !login && !account
            renderedScreen = screen
        }

        root.isVisible = !account
        binding.catalog.root.isVisible = account
        if (changedScreen && !account) root.requestFocus()
        if (account) {
            binding.catalog.catalogProgress.isVisible = busy
            binding.catalog.logoutButton.isEnabled = !busy
            binding.catalog.catalogMessage.isVisible = state.message != null
            binding.catalog.catalogMessage.text = state.message?.let(::getString)
            return
        }

        title.setText(screen.title)
        description.setText(screen.description)
        primaryButton.setText(screen.action)
        googleButton.isVisible = login
        divider.isVisible = login
        passwordField.isVisible = !reset
        forgotButton.isVisible = login
        secondaryButton.setText(if (login) R.string.register_action else R.string.back_to_login)
        progress.isVisible = busy

        val messageId = state.message ?: R.string.firebase_unavailable.takeIf { !model.isConfigured }
        message.isVisible = messageId != null
        message.text = messageId?.let(::getString)
        message.setTextColor(
            getColor(if (state.messageIsError && state.message != null) R.color.error else R.color.text_secondary)
        )

        emailField.isEnabled = !busy
        passwordField.isEnabled = !busy
        googleButton.isEnabled = !busy
        forgotButton.isEnabled = !busy
        primaryButton.isEnabled = !busy
        secondaryButton.isEnabled = !busy
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
        currentFocus?.clearFocus()
    }
}
