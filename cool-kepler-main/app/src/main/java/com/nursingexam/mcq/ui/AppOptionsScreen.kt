package com.nursingexam.mcq.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nursingexam.mcq.auth.AuthUiState
import com.nursingexam.mcq.auth.AuthViewModel
import com.nursingexam.mcq.model.ExamHistoryEntry
import com.nursingexam.mcq.model.ExamResult
import com.nursingexam.mcq.ui.theme.BodyText
import com.nursingexam.mcq.ui.theme.Breadcrumb
import com.nursingexam.mcq.ui.theme.Headline
import com.nursingexam.mcq.ui.theme.Ink
import com.nursingexam.mcq.ui.theme.InkDialog
import com.nursingexam.mcq.ui.theme.InkRow
import com.nursingexam.mcq.ui.theme.InkScaffold
import com.nursingexam.mcq.ui.theme.InkText
import com.nursingexam.mcq.ui.theme.MonoLabel
import com.nursingexam.mcq.ui.theme.SectionLabel
import com.nursingexam.mcq.ui.theme.SmallText
import com.nursingexam.mcq.ui.theme.TestRow
import com.nursingexam.mcq.ui.theme.TextLink
import com.nursingexam.mcq.ui.theme.ThemeToggle
import com.nursingexam.mcq.ui.theme.ThinDivider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppContactConfig {
    const val SUPPORT_EMAIL = "adnannazir18@gmail.com"
    const val SUPPORT_PHONE = "" // Add your phone number here later (e.g. "+91XXXXXXXXXX")
    const val INSTAGRAM_URL = "https://www.instagram.com/aadnannazir"
    const val TELEGRAM_URL = "https://t.me/aadnannazir"
}

@Composable
fun AppOptionsScreen(
    auth: AuthViewModel,
    authState: AuthUiState,
    examHistory: List<ExamHistoryEntry>,
    lastResult: ExamResult? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var showMyExamDialog by remember { mutableStateOf(false) }
    var showMyReportsDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    InkScaffold(scrollable = false) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Breadcrumb("nursingmcq / settings")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeToggle()
                        TextLink("← back", onBack, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Headline("Make it yours.")
                Spacer(Modifier.height(8.dp))
                SectionLabel("account")
                Spacer(Modifier.height(16.dp))
                AccountSection(auth = auth, state = authState)
                SectionLabel("your progress")
            }
            item {
                InkRow(
                    title = "My exams",
                    detail = "attempted tests & score history (${examHistory.size})",
                    onClick = { showMyExamDialog = true }
                )
            }
            item {
                InkRow(
                    title = "My reports",
                    detail = "accuracy & topic summary",
                    onClick = { showMyReportsDialog = true }
                )
            }
            item { SectionLabel("help") }
            item {
                InkRow(
                    title = "Contact us",
                    detail = AppContactConfig.SUPPORT_EMAIL,
                    onClick = { showContactDialog = true }
                )
            }
            item {
                InkRow(
                    title = "Instagram",
                    detail = "message us directly",
                    onClick = { openExternalUrl(context, AppContactConfig.INSTAGRAM_URL) }
                )
            }
            item {
                InkRow(
                    title = "Telegram",
                    detail = "join & send your queries",
                    onClick = { openExternalUrl(context, AppContactConfig.TELEGRAM_URL) }
                )
            }
            item {
                InkRow(
                    title = "Share app",
                    detail = "send Nursing Officer MCQ CBT to a friend",
                    onClick = { shareApp(context) }
                )
            }
            item {
                InkRow(
                    title = "Notices & disclaimer",
                    detail = "educational use, accuracy and privacy",
                    onClick = { showTermsDialog = true }
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showMyExamDialog) {
        MyExamHistoryDialog(history = examHistory, onDismiss = { showMyExamDialog = false })
    }

    if (showMyReportsDialog) {
        MyReportsDialog(history = examHistory, lastResult = lastResult, onDismiss = { showMyReportsDialog = false })
    }

    if (showContactDialog) {
        ContactUsDialog(
            onDismiss = { showContactDialog = false },
            onEmailClick = {
                sendSupportEmail(context = context, subject = "Nursing Exam App Support", body = "")
            },
            onPhoneClick = {
                if (AppContactConfig.SUPPORT_PHONE.isNotBlank()) {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${AppContactConfig.SUPPORT_PHONE}"))
                    tryLaunchIntent(context, dialIntent, "No phone app found")
                } else {
                    Toast.makeText(context, "Phone number will be added soon. Please use email.", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showTermsDialog) {
        TermsAndConditionsDialog(onDismiss = { showTermsDialog = false })
    }
}

@Composable
private fun MyExamHistoryDialog(
    history: List<ExamHistoryEntry>,
    onDismiss: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }

    InkDialog(title = "My exams", onDismiss = onDismiss) {
        if (history.isEmpty()) {
            BodyText(
                "No exams submitted yet in this session. Complete a test to see your score history here.",
                color = Ink.Dim
            )
        } else {
            history.forEachIndexed { i, entry ->
                TestRow(
                    title = entry.examTitle,
                    number = TestRowFormat.numberLabel(i + 1),
                    detail = String.format(Locale.US, "score %.2f / %.1f", entry.score, entry.maxScore),
                    extra = formatter.format(Date(entry.timestampMillis)),
                    status = "done ${TestRowFormat.percent(entry.score, entry.maxScore)}%",
                    statusDone = true
                )
            }
        }
    }
}

@Composable
private fun ContactUsDialog(
    onDismiss: () -> Unit,
    onEmailClick: () -> Unit,
    onPhoneClick: () -> Unit
) {
    InkDialog(title = "Contact us", onDismiss = onDismiss) {
        InkRow(title = "Email", detail = AppContactConfig.SUPPORT_EMAIL, onClick = onEmailClick)
        InkRow(
            title = "Phone",
            detail = AppContactConfig.SUPPORT_PHONE.ifBlank { "to be added soon" },
            onClick = onPhoneClick
        )
    }
}

@Composable
private fun MyReportsDialog(
    history: List<ExamHistoryEntry>,
    lastResult: ExamResult?,
    onDismiss: () -> Unit
) {
    val avgAccuracy = if (history.isNotEmpty()) {
        history.map { it.accuracyPercent }.average()
    } else 0.0
    val bestScore = history.maxOfOrNull { it.score } ?: 0.0
    val bestMax = history.maxByOrNull { it.score }?.maxScore ?: 0.0

    InkDialog(title = "My reports", onDismiss = onDismiss) {
        MonoLabel("overall")
        BodyText("tests completed: ${history.size}")
        BodyText(String.format(Locale.US, "average accuracy: %.1f%%", avgAccuracy))
        if (history.isNotEmpty()) {
            BodyText(String.format(Locale.US, "best score: %.2f / %.1f", bestScore, bestMax))
        }

        if (lastResult != null && lastResult.domainBreakdown.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            MonoLabel("latest topic proficiency")
            for (domain in lastResult.domainBreakdown) {
                InkRow(
                    title = domain.domain.displayName,
                    detail = "score ${domain.percentScore}% · correct ${domain.correctCount}/${domain.totalQuestions}",
                    trailing = null
                )
            }
        } else if (history.isEmpty()) {
            BodyText(
                "Complete at least one exam to unlock your detailed performance and topic report.",
                color = Ink.Dim
            )
        }
    }
}

@Composable
private fun TermsAndConditionsDialog(onDismiss: () -> Unit) {
    InkDialog(title = "Notices & disclaimer", onDismiss = onDismiss, dismissText = "i understand") {
        BodyText("Please read these notices about using Nursing Officer MCQ CBT:", color = Ink.Dim)
        MonoLabel("1 · educational use only")
        BodyText("This app is for exam practice and education. It is NOT a medical device and must not be used for clinical, diagnostic or treatment decisions.")
        MonoLabel("2 · not affiliated")
        BodyText("This app is not affiliated with, endorsed by or sponsored by any examination body, university, hospital or licensing authority. Exam names are used only to describe the kind of practice available.")
        MonoLabel("3 · accuracy")
        BodyText("Questions are written from general nursing knowledge for practice and may contain mistakes. Always check answers against your textbooks and official guidelines. Please email us if you find an error.")
        MonoLabel("4 · privacy")
        BodyText("Guests share no personal data. If you create an account, your email address (and your name if you use Google sign-in) is handled by Google Firebase Authentication only to sign you in. If you buy a pack, Google Play handles payment and our server confirms it with Google; we keep your purchase record and a random install ID so a pack stays with your account and works on one phone at a time. Quiz answers and scores stay on your phone. You can delete your account in Options > Account (packs cannot be moved to another account). See the privacy policy on the Play Store page.")
    }
}

private fun sendSupportEmail(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${AppContactConfig.SUPPORT_EMAIL}")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AppContactConfig.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
    }
    tryLaunchIntent(context, intent, "No email app found")
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    tryLaunchIntent(context, intent, "No browser or app available to open link")
}

private fun shareApp(context: Context) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Nursing Officer MCQ CBT")
        putExtra(
            Intent.EXTRA_TEXT,
            "Practice 17,000+ Nursing Officer MCQs (NORCET, NCLEX, Prometric, RRB) with rationales on Nursing Officer MCQ CBT!"
        )
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share App via"))
}

private fun tryLaunchIntent(context: Context, intent: Intent, fallbackMessage: String) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }
}
