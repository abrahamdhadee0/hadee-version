package com.nursingexam.mcq.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nursingexam.mcq.auth.AuthUiState
import com.nursingexam.mcq.auth.AuthViewModel
import com.nursingexam.mcq.ui.theme.BodyText
import com.nursingexam.mcq.ui.theme.ErrorText
import com.nursingexam.mcq.ui.theme.Ink
import com.nursingexam.mcq.ui.theme.InkDialog
import com.nursingexam.mcq.ui.theme.InkField
import com.nursingexam.mcq.ui.theme.InkScaffold
import com.nursingexam.mcq.ui.theme.MonoLabel
import com.nursingexam.mcq.ui.theme.OutlineButton
import com.nursingexam.mcq.ui.theme.PageHeader
import com.nursingexam.mcq.ui.theme.PrimaryButton
import com.nursingexam.mcq.ui.theme.SmallText
import com.nursingexam.mcq.ui.theme.TextLink
import com.nursingexam.mcq.ui.theme.ThemeToggle
import com.nursingexam.mcq.ui.theme.ThinDivider

private enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT }

/** Sign in / Sign up / Forgot password, with "Continue as guest". */
@Composable
fun AuthScreen(auth: AuthViewModel, state: AuthUiState) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(AuthMode.SIGN_IN) }
    var email by rememberSaveable { mutableStateOf("") }
    // Passwords are deliberately not saved across process death.
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    fun switchTo(m: AuthMode) {
        mode = m
        password = ""
        confirm = ""
        auth.clearMessages()
    }

    BackHandler(enabled = mode != AuthMode.SIGN_IN) { switchTo(AuthMode.SIGN_IN) }

    InkScaffold {
        PageHeader(
            breadcrumb = when (mode) {
                AuthMode.SIGN_IN -> "nursingmcq / sign in"
                AuthMode.SIGN_UP -> "nursingmcq / sign up"
                AuthMode.FORGOT -> "nursingmcq / reset"
            },
            headline = when (mode) {
                AuthMode.SIGN_IN -> "Let's get you in."
                AuthMode.SIGN_UP -> "Start your streak."
                AuthMode.FORGOT -> "Forgot it? Happens."
            }
        )

        BodyText(
            text = when (mode) {
                AuthMode.SIGN_IN -> "Sign in to keep your account, or continue as a guest. Quizzes work offline either way."
                AuthMode.SIGN_UP -> "An email and a password. That's all."
                AuthMode.FORGOT -> "Enter your email and we'll send a link to choose a new password."
            },
            color = Ink.Dim
        )
        Spacer(Modifier.height(16.dp))

        InkField(
            label = "email",
            value = email,
            onValueChange = { email = it; auth.clearMessages() },
            enabled = !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        if (mode != AuthMode.FORGOT) {
            InkField(
                label = "password",
                value = password,
                onValueChange = { password = it; auth.clearMessages() },
                enabled = !state.loading,
                secret = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                hint = if (mode == AuthMode.SIGN_UP) "at least 8 characters" else null
            )
        }
        if (mode == AuthMode.SIGN_UP) {
            InkField(
                label = "confirm password",
                value = confirm,
                onValueChange = { confirm = it; auth.clearMessages() },
                enabled = !state.loading,
                secret = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
        }

        state.error?.let { ErrorText(it, Modifier.padding(top = 8.dp)) }
        state.info?.let { SmallText(it, Modifier.padding(top = 8.dp), color = Ink.Fg) }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = when {
                state.loading -> "please wait…"
                mode == AuthMode.SIGN_IN -> "sign in →"
                mode == AuthMode.SIGN_UP -> "create account →"
                else -> "send reset link →"
            },
            enabled = !state.loading,
            onClick = {
                when (mode) {
                    AuthMode.SIGN_IN -> auth.signIn(email, password)
                    AuthMode.SIGN_UP -> auth.signUp(email, password, confirm)
                    AuthMode.FORGOT -> auth.sendPasswordReset(email)
                }
            }
        )

        if (mode != AuthMode.FORGOT) {
            Spacer(Modifier.height(12.dp))
            OutlineButton(
                text = "continue with google",
                enabled = !state.loading,
                onClick = { auth.signInWithGoogle(context) }
            )
        }

        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            when (mode) {
                AuthMode.SIGN_IN -> {
                    TextLink("forgot password?", { switchTo(AuthMode.FORGOT) }, enabled = !state.loading)
                    TextLink("new here? create an account", { switchTo(AuthMode.SIGN_UP) }, enabled = !state.loading)
                }
                AuthMode.SIGN_UP ->
                    TextLink("already have an account? sign in", { switchTo(AuthMode.SIGN_IN) }, enabled = !state.loading)
                AuthMode.FORGOT ->
                    TextLink("back to sign in", { switchTo(AuthMode.SIGN_IN) }, enabled = !state.loading)
            }
        }

        Spacer(Modifier.height(16.dp))
        ThinDivider()
        Spacer(Modifier.height(8.dp))
        TextLink("continue as guest", auth::continueAsGuest, enabled = !state.loading)
        SmallText(
            "guests can take every test. an account changes nothing about your tests.",
            Modifier.padding(bottom = 32.dp)
        )
    }
}

/** Account area for the Options screen. */
@Composable
fun AccountSection(
    auth: AuthViewModel,
    state: AuthUiState
) {
    val context = LocalContext.current
    var showLogout by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    val user = state.user

    Column(Modifier.padding(bottom = 8.dp)) {
        if (user == null) {
            BodyText("You're using the app as a guest.", color = Ink.Dim)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("sign in / sign up →", auth::showAuthScreen)
        } else {
            MonoLabel("signed in as")
            if (user.displayName.isNotBlank()) {
                BodyText(user.displayName, Modifier.padding(top = 4.dp))
            }
            BodyText(user.email, color = Ink.Dim)
            Spacer(Modifier.height(16.dp))
            OutlineButton("log out", { showLogout = true })
            Spacer(Modifier.height(8.dp))
            OutlineButton(
                "delete account",
                { deletePassword = ""; auth.clearMessages(); showDelete = true },
                danger = true
            )
        }
        state.info?.let { SmallText(it, Modifier.padding(top = 8.dp), color = Ink.Fg) }
    }

    if (showLogout) {
        InkDialog(
            title = "Log out?",
            onDismiss = { showLogout = false },
            confirmText = "log out",
            onConfirm = { showLogout = false; auth.signOut(context) },
            dismissText = "cancel"
        ) {
            BodyText("You can sign back in at any time. Guest access to tests is not affected.", color = Ink.Dim)
        }
    }

    if (showDelete && user != null) {
        InkDialog(
            title = "Delete account?",
            onDismiss = { if (!state.loading) showDelete = false },
            confirmText = if (state.loading) "please wait…" else "delete permanently",
            onConfirm = {
                auth.deleteAccount(context, deletePassword.takeIf { user.usesPassword }) { showDelete = false }
            },
            confirmEnabled = !state.loading,
            dismissText = "cancel",
            danger = true
        ) {
            BodyText(
                "This permanently deletes your account and sign-in details. It can't be undone. " +
                    "Any packs you bought are linked to this account and will be lost: Google Play will not move them to a new account. " +
                    "Quizzes and free tests still work as a guest.",
                color = Ink.Dim
            )
            if (user.usesPassword) {
                InkField(
                    label = "password to confirm",
                    value = deletePassword,
                    onValueChange = { deletePassword = it },
                    enabled = !state.loading,
                    secret = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            } else {
                SmallText("you'll be asked to confirm with google.")
            }
            state.error?.let { ErrorText(it) }
        }
    }
}
