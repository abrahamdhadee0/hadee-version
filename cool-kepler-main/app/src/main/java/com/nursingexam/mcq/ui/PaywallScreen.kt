package com.nursingexam.mcq.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nursingexam.mcq.paywall.AccessUiState
import com.nursingexam.mcq.paywall.Pack
import com.nursingexam.mcq.paywall.PackConfig
import com.nursingexam.mcq.ui.theme.BodyText
import com.nursingexam.mcq.ui.theme.Breadcrumb
import com.nursingexam.mcq.ui.theme.ErrorText
import com.nursingexam.mcq.ui.theme.Headline
import com.nursingexam.mcq.ui.theme.Ink
import com.nursingexam.mcq.ui.theme.InkScaffold
import com.nursingexam.mcq.ui.theme.InkText
import com.nursingexam.mcq.ui.theme.MonoLabel
import com.nursingexam.mcq.ui.theme.OutlineButton
import com.nursingexam.mcq.ui.theme.PrimaryButton
import com.nursingexam.mcq.ui.theme.SectionLabel
import com.nursingexam.mcq.ui.theme.SmallText
import com.nursingexam.mcq.ui.theme.TextLink
import com.nursingexam.mcq.ui.theme.ThinDivider

/** What the list rows need to know to show a lock and to open the unlock screen. */
class PackAccess(val owned: Set<String>, val onLocked: (Pack) -> Unit)

val LocalPackAccess = compositionLocalOf { PackAccess(emptySet()) {} }

@Composable
fun ProvidePackAccess(access: PackAccess, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPackAccess provides access, content = content)
}

/** Unlock screen for one pack. Buying needs a signed-in account so the purchase can follow the person. */
@Composable
fun PaywallScreen(
    pack: Pack,
    access: AccessUiState,
    signedIn: Boolean,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val owned = pack.productId in access.owned
    val price = access.prices[pack.productId] ?: PackConfig.placeholderPriceText

    InkScaffold {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Breadcrumb("nursingmcq / unlock")
            TextLink("close", onClose)
        }
        Spacer(Modifier.height(8.dp))
        Headline(if (owned) "It's yours." else "Want the rest?")
        Spacer(Modifier.height(16.dp))
        MonoLabel("pack")
        Text(text = pack.title, style = InkText.RowTitle)
        Spacer(Modifier.height(8.dp))
        SmallText("${pack.testCount} tests · ${pack.freeCount} free to try · ${pack.lockedCount} unlock with this pack")

        SectionLabel("what you get")
        Spacer(Modifier.height(8.dp))
        BodyText("Every test in this pack, forever. One payment, no subscription.")
        Spacer(Modifier.height(8.dp))
        BodyText("Works offline once unlocked.", color = Ink.Dim)
        Spacer(Modifier.height(8.dp))
        BodyText(
            "Your pack stays with your account. It's active on one phone at a time: signing in on another phone signs this one out.",
            color = Ink.Dim
        )

        Spacer(Modifier.height(20.dp))
        ThinDivider()
        Spacer(Modifier.height(20.dp))

        if (owned) {
            PrimaryButton("back to tests →", onClose)
        } else {
            Text(text = price, style = InkText.Giant.copy(fontSize = 56.sp, lineHeight = 56.sp))
            SmallText("one-time payment through Google Play")
            Spacer(Modifier.height(16.dp))
            if (signedIn) {
                PrimaryButton(if (access.busy) "please wait…" else "unlock for $price →", onBuy, enabled = !access.busy)
                Spacer(Modifier.height(10.dp))
                OutlineButton("restore purchase", onRestore, enabled = !access.busy)
            } else {
                BodyText("Sign in first, so your purchase is saved to your account and follows you to a new phone.")
                Spacer(Modifier.height(12.dp))
                PrimaryButton("sign in to unlock →", onSignIn)
            }
        }

        access.message?.let { msg ->
            Spacer(Modifier.height(12.dp))
            if (access.messageIsError) ErrorText(msg) else SmallText(msg, color = Ink.Fg)
        }
        Spacer(Modifier.height(32.dp))
    }
}

/** The Activity behind a Compose context (needed to open Google Play's payment screen). */
fun android.content.Context.findActivity(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is android.app.Activity) return c
        c = c.baseContext
    }
    return null
}

/** Extra info the test rows need: the chosen mode (for the tag) and the latest score per test. */
class TestInfo(val mode: com.nursingexam.mcq.model.ExamMode, val donePercent: Map<String, Int>)

val LocalTestInfo = compositionLocalOf { TestInfo(com.nursingexam.mcq.model.ExamMode.EXAM, emptyMap()) }
