package com.nursingexam.mcq.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nursingexam.mcq.model.*
import java.io.ByteArrayOutputStream
import kotlin.math.min

private val AiBgDark = Color(0xFF0E1014)
private val AiCardDark = Color(0xFF15181F)
private val AiCardBorder = Color(0xFF282D37)
private val AiPromptBg = Color(0xFF221D15)
private val AiPromptBorder = Color(0xFF3A3122)
private val AiInputBg = Color(0xFF1B1E25)
private val AiAccentBlue = Color(0xFF2563EB)
private val AiTextPrimary = Color(0xFFF3F4F6)
private val AiTextSecondary = Color(0xFF9CA3AF)
private val AiGreenActive = Color(0xFF22C55E)
private val AiAmber = Color(0xFFF59E0B)

@Composable
fun AiAssistantScreen(
    aiState: AiUiState,
    userProfile: UserProfile,
    onBack: () -> Unit,
    onGenerateMcqs: (
        subject: String,
        topic: String,
        subtopic: String,
        count: Int,
        difficulty: String,
        examType: String,
        format: String,
        includeRationales: Boolean,
        includeReferences: Boolean,
        customInstructions: String
    ) -> Unit,
    onSolveMcq: (questionText: String, context: String) -> Unit,
    onScanQuestions: (imageBase64: String?, mimeType: String, documentText: String?, instructions: String) -> Unit,
    onLiveResearch: (query: String, focus: String) -> Unit,
    onSendChat: (message: String) -> Unit,
    onSaveMcq: (AiMcqItem) -> Unit,
    onRemoveSavedMcq: (Int) -> Unit,
    onStartCustomMockTest: (title: String, mcqs: List<AiMcqItem>, durationMinutes: Int, negativeMarks: Double) -> Unit,
    onClearError: () -> Unit,
    onClearChat: () -> Unit,
    onReauthenticate: () -> Unit
) {
    val context = LocalContext.current

    var quickPrompt by remember {
        mutableStateOf("Generate 50 scenario-based MCQs on cardiac nursing...")
    }
    var chatInput by remember { mutableStateOf("") }
    var showToolsGrid by remember { mutableStateOf(true) }

    var showGenerateDialog by remember { mutableStateOf(false) }
    var showScanDialog by remember { mutableStateOf(false) }
    var showSolveDialog by remember { mutableStateOf(false) }
    var showResearchDialog by remember { mutableStateOf(false) }
    var showMockTestDialog by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var showAttachmentMenu by remember { mutableStateOf(false) }

    LaunchedEffect(aiState.messages.size) {
        if (aiState.messages.isNotEmpty()) {
            showToolsGrid = false
        }
    }

    Scaffold(
        containerColor = AiBgDark,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AiBgDark)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Text("←", color = AiTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Nursing Assistant",
                        color = AiTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (aiState.geminiConfigured) AiGreenActive else AiAmber)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (aiState.geminiConfigured) "AI active • Quota ${aiState.remainingQuota}"
                            else "AI active • Configure GEMINI_API_KEY on server",
                            color = AiTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (aiState.messages.isNotEmpty()) {
                    TextButton(onClick = { showToolsGrid = !showToolsGrid }) {
                        Text(
                            if (showToolsGrid) "Chat" else "Tools",
                            color = Color(0xFF60A5FA),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                TextButton(onClick = { showSavedDialog = true }) {
                    Text(
                        "Saved (${aiState.savedQuestions.size})",
                        color = AiTextPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AiBgDark)
        ) {
            if (aiState.errorBanner != null) {
                Surface(
                    color = Color(0xFF3B181A),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = aiState.errorBanner,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (aiState.errorBanner.contains("Session", ignoreCase = true) ||
                            aiState.errorBanner.contains("log in", ignoreCase = true)
                        ) {
                            TextButton(onClick = onReauthenticate) {
                                Text("Sign In Again", color = Color(0xFF93C5FD), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(onClick = onClearError) {
                            Text("Dismiss", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp)
            ) {
                if (showToolsGrid || aiState.messages.isEmpty()) {
                    // Top prompt box + Generate pill matching the uploaded image
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AiPromptBg)
                                    .border(1.dp, AiPromptBorder, RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                BasicTextField(
                                    value = quickPrompt,
                                    onValueChange = { quickPrompt = it },
                                    textStyle = TextStyle(
                                        color = Color(0xFFD6C7AE),
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    ),
                                    cursorBrush = SolidColor(AiAccentBlue),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFF0F2942))
                                        .border(1.dp, Color(0xFF1E4E79), RoundedCornerShape(20.dp))
                                        .clickable {
                                            val clean = quickPrompt.trim().trimEnd('.')
                                            onGenerateMcqs(
                                                "Nursing & Medical Sciences",
                                                clean.ifBlank { "Cardiac Nursing" },
                                                "",
                                                10,
                                                "Difficult",
                                                "NORCET / AIIMS Nursing Officer",
                                                "Scenario-based MCQs",
                                                true,
                                                true,
                                                clean
                                            )
                                        }
                                        .padding(horizontal = 18.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "Generate",
                                        color = Color(0xFF60A5FA),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // 2x2 Tool Grid matching the uploaded image
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AiToolTileCard(
                                title = "Generate MCQs",
                                subtitle = "One-liner, scenario, difficult and clinical.",
                                iconType = AiToolIconType.GENERATE_MCQ,
                                modifier = Modifier.weight(1f),
                                onClick = { showGenerateDialog = true }
                            )
                            AiToolTileCard(
                                title = "Scan Questions",
                                subtitle = "Camera, gallery and PDF scanner.",
                                iconType = AiToolIconType.SCAN,
                                modifier = Modifier.weight(1f),
                                onClick = { showScanDialog = true }
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AiToolTileCard(
                                title = "Solve MCQs",
                                subtitle = "Answers and detailed rationales.",
                                iconType = AiToolIconType.SOLVE,
                                modifier = Modifier.weight(1f),
                                onClick = { showSolveDialog = true }
                            )
                            AiToolTileCard(
                                title = "Live Research",
                                subtitle = "Search updated information and references.",
                                iconType = AiToolIconType.RESEARCH,
                                modifier = Modifier.weight(1f),
                                onClick = { showResearchDialog = true }
                            )
                        }
                    }

                    // Full-width bottom card: Create Mock Test
                    item {
                        Surface(
                            color = AiCardDark,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AiCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMockTestDialog = true }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AiVectorIcon(AiToolIconType.MOCK_TEST, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Create Mock Test",
                                        color = AiTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Create a customized examination using AI-generated or existing questions.",
                                    color = AiTextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "AI Nursing Assistant • ${userProfile.targetExam}",
                                color = AiTextSecondary.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Conversation & Generated Results Stream
                items(aiState.messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        message = msg,
                        onSaveMcq = { onSaveMcq(it) },
                        onStartMockTestFromMcqs = { mcqs ->
                            onStartCustomMockTest(
                                "AI Practice Test (${mcqs.size}Q)",
                                mcqs,
                                (mcqs.size * 1.2).toInt().coerceAtLeast(10),
                                0.33
                            )
                        }
                    )
                }

                if (aiState.isLoading) {
                    item {
                        Surface(
                            color = AiCardDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AiCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = AiAccentBlue,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = aiState.loadingLabel.ifBlank { "Processing..." },
                                    color = AiTextPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Chat Input Bar matching the uploaded image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Surface(
                    color = AiInputBg,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, AiCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (chatInput.isEmpty()) {
                                Text(
                                    text = "Ask AI Nursing Assistant",
                                    color = AiTextSecondary,
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                textStyle = TextStyle(color = AiTextPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(AiAccentBlue),
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { showAttachmentMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", color = AiTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Light)
                            }
                            DropdownMenu(
                                expanded = showAttachmentMenu,
                                onDismissRequest = { showAttachmentMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Scan Question (Camera / Gallery / PDF)") },
                                    onClick = {
                                        showAttachmentMenu = false
                                        showScanDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Generate Custom MCQs") },
                                    onClick = {
                                        showAttachmentMenu = false
                                        showGenerateDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Solve Pasted MCQ") },
                                    onClick = {
                                        showAttachmentMenu = false
                                        showSolveDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Live Medical Research") },
                                    onClick = {
                                        showAttachmentMenu = false
                                        showResearchDialog = true
                                    }
                                )
                                if (aiState.messages.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Clear Chat History") },
                                        onClick = {
                                            showAttachmentMenu = false
                                            onClearChat()
                                            showToolsGrid = true
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AiAccentBlue)
                                    .clickable(enabled = !aiState.isLoading) {
                                        val msg = chatInput.trim()
                                        if (msg.isNotEmpty()) {
                                            onSendChat(msg)
                                            chatInput = ""
                                        } else {
                                            Toast
                                                .makeText(context, "Type a nursing question or topic", Toast.LENGTH_SHORT)
                                                .show()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("↑", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGenerateDialog) {
        GenerateMcqDialog(
            onDismiss = { showGenerateDialog = false },
            onSubmit = { subject, topic, subtopic, count, difficulty, examType, format, rationales, refs, custom ->
                showGenerateDialog = false
                onGenerateMcqs(subject, topic, subtopic, count, difficulty, examType, format, rationales, refs, custom)
            }
        )
    }

    if (showScanDialog) {
        ScannerDialog(
            onDismiss = { showScanDialog = false },
            onAnalyze = { imageBase64, mimeType, docText, instructions ->
                showScanDialog = false
                onScanQuestions(imageBase64, mimeType, docText, instructions)
            }
        )
    }

    if (showSolveDialog) {
        SolveMcqDialog(
            onDismiss = { showSolveDialog = false },
            onSolve = { qText, ctx ->
                showSolveDialog = false
                onSolveMcq(qText, ctx)
            }
        )
    }

    if (showResearchDialog) {
        LiveResearchDialog(
            onDismiss = { showResearchDialog = false },
            onSearch = { query, focus ->
                showResearchDialog = false
                onLiveResearch(query, focus)
            }
        )
    }

    if (showMockTestDialog) {
        CreateMockTestDialog(
            lastGeneratedMcqs = aiState.lastGeneratedMcqs,
            onDismiss = { showMockTestDialog = false },
            onStartFromExisting = { title, duration, neg ->
                showMockTestDialog = false
                onStartCustomMockTest(title, aiState.lastGeneratedMcqs, duration, neg)
            },
            onGenerateNew = { topic, count, difficulty, examType ->
                showMockTestDialog = false
                onGenerateMcqs(
                    "Nursing & Medical Sciences",
                    topic,
                    "",
                    count,
                    difficulty,
                    examType,
                    "Scenario-based MCQs",
                    true,
                    true,
                    "Generate $count questions suitable for a timed mock test."
                )
            }
        )
    }

    if (showSavedDialog) {
        SavedQuestionsDialog(
            saved = aiState.savedQuestions,
            onRemove = onRemoveSavedMcq,
            onDismiss = { showSavedDialog = false }
        )
    }
}

private enum class AiToolIconType {
    GENERATE_MCQ, SCAN, SOLVE, RESEARCH, MOCK_TEST
}

@Composable
private fun AiToolTileCard(
    title: String,
    subtitle: String,
    iconType: AiToolIconType,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = AiCardDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AiCardBorder),
        modifier = modifier
            .heightIn(min = 148.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AiVectorIcon(iconType = iconType, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                color = AiTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = AiTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun AiVectorIcon(iconType: AiToolIconType, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        val tint = Color(0xFFD1D5DB)

        when (iconType) {
            AiToolIconType.GENERATE_MCQ -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.1f),
                    size = Size(w * 0.64f, h * 0.8f),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                    style = stroke
                )
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(w * 0.36f, h * 0.28f),
                    size = Size(w * 0.28f, h * 0.24f),
                    style = stroke
                )
                drawCircle(color = tint, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.68f))
            }
            AiToolIconType.SCAN -> {
                val len = w * 0.24f
                val pad = w * 0.12f
                // Top-left
                drawLine(tint, Offset(pad, pad), Offset(pad + len, pad), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(pad, pad), Offset(pad, pad + len), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                // Top-right
                drawLine(tint, Offset(w - pad, pad), Offset(w - pad - len, pad), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w - pad, pad), Offset(w - pad, pad + len), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                // Bottom-left
                drawLine(tint, Offset(pad, h - pad), Offset(pad + len, h - pad), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(pad, h - pad), Offset(pad, h - pad - len), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                // Bottom-right
                drawLine(tint, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                // Center scan line
                drawLine(tint, Offset(pad * 1.4f, h * 0.5f), Offset(w - pad * 1.4f, h * 0.5f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
            AiToolIconType.SOLVE -> {
                drawCircle(color = tint, radius = w * 0.24f, center = Offset(w * 0.38f, h * 0.48f), style = stroke)
                drawCircle(color = tint, radius = w * 0.24f, center = Offset(w * 0.62f, h * 0.48f), style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.5f, h * 0.74f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
            AiToolIconType.RESEARCH -> {
                drawCircle(color = tint, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.32f, h * 0.12f),
                    size = Size(w * 0.36f, h * 0.76f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.14f, h * 0.5f), Offset(w * 0.86f, h * 0.5f), strokeWidth = w * 0.07f)
            }
            AiToolIconType.MOCK_TEST -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.16f),
                    size = Size(w * 0.64f, h * 0.74f),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.35f, h * 0.12f), Offset(w * 0.65f, h * 0.12f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.44f), Offset(w * 0.68f, h * 0.44f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.62f), Offset(w * 0.68f, h * 0.62f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    message: AiChatMessage,
    onSaveMcq: (AiMcqItem) -> Unit,
    onStartMockTestFromMcqs: (List<AiMcqItem>) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    if (message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                color = Color(0xFF1E3A8A),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        return
    }

    Surface(
        color = AiCardDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AiCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (message.text.isNotBlank()) {
                Text(text = message.text, color = AiTextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
            }

            if (message.mcqs.isNotEmpty()) {
                var page by remember { mutableStateOf(0) }
                val pageSize = 5
                val totalPages = ((message.mcqs.size - 1) / pageSize) + 1
                val pagedItems = message.mcqs.drop(page * pageSize).take(pageSize)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onStartMockTestFromMcqs(message.mcqs) },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Convert to Mock Test (${message.mcqs.size}Q)", fontSize = 12.sp)
                    }
                    if (totalPages > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(enabled = page > 0, onClick = { page-- }) {
                                Text("Prev", fontSize = 12.sp)
                            }
                            Text("${page + 1}/$totalPages", color = AiTextSecondary, fontSize = 12.sp)
                            TextButton(enabled = page < totalPages - 1, onClick = { page++ }) {
                                Text("Next", fontSize = 12.sp)
                            }
                        }
                    }
                }

                pagedItems.forEach { mcq ->
                    AiMcqCard(
                        mcq = mcq,
                        onSave = {
                            onSaveMcq(mcq)
                            Toast.makeText(context, "Saved Q${mcq.number}", Toast.LENGTH_SHORT).show()
                        },
                        onCopy = {
                            val formatted = buildString {
                                append("Q${mcq.number}. ${mcq.question}\n")
                                mcq.options.forEachIndexed { i, opt ->
                                    append("${'A' + i}. $opt\n")
                                }
                                append("\nCorrect Answer: ${mcq.correctOptionLetter}\n")
                                append("Rationale: ${mcq.detailedRationale}")
                            }
                            clipboard.setText(AnnotatedString(formatted))
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            message.solveResult?.let { sol ->
                Surface(
                    color = Color(0xFF101319),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AiCardBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (sol.isAmbiguous) {
                            Text(
                                text = "⚠ Ambiguity Notice: ${sol.ambiguityNote}",
                                color = AiAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text("CORRECT ANSWER: ${sol.correctOptionLetter}", color = AiGreenActive, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("DETAILED RATIONALE:\n${sol.detailedRationale}", color = AiTextPrimary, fontSize = 12.sp)
                        if (sol.whyOthersIncorrect.isNotEmpty()) {
                            Text(
                                "WHY OTHER OPTIONS ARE INCORRECT:\n${sol.whyOthersIncorrect.joinToString("\n")}",
                                color = AiTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (sol.importantExamPoints.isNotBlank()) {
                            Text("IMPORTANT EXAM POINTS:\n${sol.importantExamPoints}", color = Color(0xFF93C5FD), fontSize = 12.sp)
                        }
                        if (sol.clinicalCorrelation.isNotBlank()) {
                            Text("CLINICAL APPLICATION:\n${sol.clinicalCorrelation}", color = AiTextPrimary, fontSize = 12.sp)
                        }
                        if (sol.reference.isNotBlank()) {
                            Text("REFERENCE: ${sol.reference}", color = AiTextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            message.researchResult?.let { res ->
                if (res.sources.isNotEmpty()) {
                    Text("Sources (${if (res.searchGrounded) "Google Grounded" else "References"}):", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    res.sources.forEach { src ->
                        Text(
                            text = "• ${src.title} (${src.url})",
                            color = Color(0xFF93C5FD),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                try {
                                    uriHandler.openUri(src.url)
                                } catch (_: Exception) {
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMcqCard(
    mcq: AiMcqItem,
    onSave: () -> Unit,
    onCopy: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFF101319),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AiCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Q${mcq.number}. ${mcq.question}",
                color = AiTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            mcq.options.forEachIndexed { idx, opt ->
                val isCorrect = idx == mcq.correctIndex
                Text(
                    text = "${'A' + idx}. $opt",
                    color = if (isCorrect) AiGreenActive else AiTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide Rationale" else "View Rationale", color = Color(0xFF60A5FA), fontSize = 12.sp)
                }
                TextButton(onClick = onSave) {
                    Text("Save", color = AiTextPrimary, fontSize = 12.sp)
                }
                TextButton(onClick = onCopy) {
                    Text("Copy", color = AiTextPrimary, fontSize = 12.sp)
                }
            }
            if (expanded) {
                Text("CORRECT ANSWER: ${mcq.correctOptionLetter}", color = AiGreenActive, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (mcq.detailedRationale.isNotBlank()) {
                    Text("DETAILED RATIONALE:\n${mcq.detailedRationale}", color = AiTextPrimary, fontSize = 12.sp)
                }
                if (mcq.whyOthersIncorrect.isNotEmpty()) {
                    Text("WHY OTHER OPTIONS ARE INCORRECT:\n${mcq.whyOthersIncorrect.joinToString("\n")}", color = AiTextSecondary, fontSize = 12.sp)
                }
                if (mcq.importantExamPoints.isNotBlank()) {
                    Text("IMPORTANT EXAMINATION POINTS:\n${mcq.importantExamPoints}", color = Color(0xFF93C5FD), fontSize = 12.sp)
                }
                if (mcq.clinicalApplication.isNotBlank()) {
                    Text("CLINICAL APPLICATION:\n${mcq.clinicalApplication}", color = AiTextPrimary, fontSize = 12.sp)
                }
                if (mcq.reference.isNotBlank()) {
                    Text("REFERENCE: ${mcq.reference}", color = AiTextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun GenerateMcqDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        subject: String,
        topic: String,
        subtopic: String,
        count: Int,
        difficulty: String,
        examType: String,
        format: String,
        rationales: Boolean,
        refs: Boolean,
        custom: String
    ) -> Unit
) {
    var subject by remember { mutableStateOf("Medical-Surgical Nursing") }
    var topic by remember { mutableStateOf("Cardiovascular Nursing") }
    var subtopic by remember { mutableStateOf("") }
    var examType by remember { mutableStateOf("NORCET / AIIMS Nursing Officer") }
    var countText by remember { mutableStateOf("10") }
    var selectedDifficulty by remember { mutableStateOf(AiDifficulty.DIFFICULT) }
    var selectedFormat by remember { mutableStateOf(AiQuestionFormat.SCENARIO_BASED) }
    var includeRationales by remember { mutableStateOf(true) }
    var includeRefs by remember { mutableStateOf(true) }
    var customInstructions by remember { mutableStateOf("") }
    var formatMenuExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Generate MCQs", color = AiTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = subtopic,
                    onValueChange = { subtopic = it },
                    label = { Text("Subtopic (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = examType,
                    onValueChange = { examType = it },
                    label = { Text("Examination (NORCET, AIIMS, RRB, PGI, NCLEX, NEET)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Number of Questions (1 - 100)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )

                Text("Difficulty Level", color = AiTextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text(diff.label, fontSize = 11.sp) }
                        )
                    }
                }

                Box {
                    OutlinedButton(onClick = { formatMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Format: ${selectedFormat.label}", color = AiTextPrimary)
                    }
                    DropdownMenu(expanded = formatMenuExpanded, onDismissRequest = { formatMenuExpanded = false }) {
                        AiQuestionFormat.entries.forEach { fmt ->
                            DropdownMenuItem(
                                text = { Text(fmt.label) },
                                onClick = {
                                    selectedFormat = fmt
                                    formatMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeRationales, onCheckedChange = { includeRationales = it })
                    Text("Detailed Rationales", color = AiTextPrimary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Checkbox(checked = includeRefs, onCheckedChange = { includeRefs = it })
                    Text("References", color = AiTextPrimary, fontSize = 13.sp)
                }

                OutlinedTextField(
                    value = customInstructions,
                    onValueChange = { customInstructions = it },
                    label = { Text("Custom Instructions (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = AiTextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val count = (countText.toIntOrNull() ?: 10).coerceIn(1, 100)
                            onSubmit(
                                subject,
                                topic,
                                subtopic,
                                count,
                                selectedDifficulty.label,
                                examType,
                                selectedFormat.label,
                                includeRationales,
                                includeRefs,
                                customInstructions
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) {
                        Text("Generate MCQs")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerDialog(
    onDismiss: () -> Unit,
    onAnalyze: (imageBase64: String?, mimeType: String, documentText: String?, instructions: String) -> Unit
) {
    val context = LocalContext.current
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rotationDegrees by remember { mutableStateOf(0f) }
    var brightness by remember { mutableStateOf(0f) }
    var contrast by remember { mutableStateOf(1f) }
    var documentText by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("Extract all questions, preserve numbering, analyze ECG/diagrams, and solve with rationales.") }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            selectedBitmap = bmp
            rotationDegrees = 0f
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedBitmap = decodeBitmapFromUri(context, uri)
            rotationDegrees = 0f
        }
    }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: ""
            if (mime.startsWith("image/")) {
                selectedBitmap = decodeBitmapFromUri(context, uri)
            } else {
                val extracted = readTextFromDocumentUri(context, uri)
                if (extracted.isNotBlank()) {
                    documentText = extracted
                } else {
                    Toast.makeText(context, "Loaded document; paste or verify text below.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Scan Questions (Vision AI + OCR)", color = AiTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Capture a page with Camera, pick from Gallery, or upload a Document/PDF.",
                    color = AiTextSecondary,
                    fontSize = 12.sp
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) { Text("Camera", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Gallery", color = AiTextPrimary, fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = { docLauncher.launch(arrayOf("application/pdf", "text/plain", "image/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("PDF/Doc", color = AiTextPrimary, fontSize = 12.sp) }
                }

                selectedBitmap?.let { bmp ->
                    val processed = remember(bmp, rotationDegrees, brightness, contrast) {
                        transformBitmap(bmp, rotationDegrees, brightness, contrast)
                    }
                    Image(
                        bitmap = processed.asImageBitmap(),
                        contentDescription = "Scanned preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f }) {
                            Text("Rotate 90°", color = AiTextPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            rotationDegrees = 0f
                            brightness = 0f
                            contrast = 1f
                        }) {
                            Text("Reset", color = AiTextSecondary, fontSize = 12.sp)
                        }
                    }
                    Text("Brightness", color = AiTextSecondary, fontSize = 11.sp)
                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f)
                    Text("Contrast", color = AiTextSecondary, fontSize = 11.sp)
                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.6f..1.8f)
                }

                OutlinedTextField(
                    value = documentText,
                    onValueChange = { documentText = it },
                    label = { Text("Or Paste Document / Question Paper Text") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Scanner Instructions") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = AiTextSecondary) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = selectedBitmap != null || documentText.isNotBlank(),
                        onClick = {
                            val b64 = selectedBitmap?.let {
                                val finalBmp = transformBitmap(it, rotationDegrees, brightness, contrast)
                                bitmapToBase64Jpeg(finalBmp)
                            }
                            onAnalyze(b64, "image/jpeg", documentText.ifBlank { null }, instructions)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) {
                        Text("Analyze & Solve")
                    }
                }
            }
        }
    }
}

@Composable
private fun SolveMcqDialog(
    onDismiss: () -> Unit,
    onSolve: (questionText: String, context: String) -> Unit
) {
    var questionText by remember { mutableStateOf("") }
    var extraContext by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Solve Existing MCQ", color = AiTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Paste MCQ with Options A, B, C, D") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = extraContext,
                    onValueChange = { extraContext = it },
                    label = { Text("Exam / Clinical Context (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = AiTextSecondary) }
                    Button(
                        enabled = questionText.isNotBlank(),
                        onClick = { onSolve(questionText, extraContext) },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) { Text("Solve with Rationale") }
                }
            }
        }
    }
}

@Composable
private fun LiveResearchDialog(
    onDismiss: () -> Unit,
    onSearch: (query: String, focus: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var focus by remember { mutableStateOf("Clinical Guidelines (WHO / CDC / AHA)") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Medical & Exam Research", color = AiTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search latest guidelines, drugs, NORCET syllabus...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = focus,
                    onValueChange = { focus = it },
                    label = { Text("Source Priority Focus") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = AiTextSecondary) }
                    Button(
                        enabled = query.isNotBlank(),
                        onClick = { onSearch(query, focus) },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) { Text("Search & Verify") }
                }
            }
        }
    }
}

@Composable
private fun CreateMockTestDialog(
    lastGeneratedMcqs: List<AiMcqItem>,
    onDismiss: () -> Unit,
    onStartFromExisting: (title: String, durationMinutes: Int, negativeMarks: Double) -> Unit,
    onGenerateNew: (topic: String, count: Int, difficulty: String, examType: String) -> Unit
) {
    var title by remember { mutableStateOf("AI Custom Nursing Mock Test") }
    var durationText by remember { mutableStateOf("30") }
    var negativeMarks by remember { mutableStateOf(0.33) }
    var topic by remember { mutableStateOf("Critical Care & Emergency Nursing") }
    var countText by remember { mutableStateOf("20") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Mock Test", color = AiTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (lastGeneratedMcqs.isNotEmpty()) {
                    Text(
                        "You have ${lastGeneratedMcqs.size} AI-generated MCQs ready to convert into a timed CBT exam.",
                        color = AiGreenActive,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Mock Test Title") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (Minutes)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.0, 0.25, 0.33).forEach { neg ->
                            FilterChip(
                                selected = negativeMarks == neg,
                                onClick = { negativeMarks = neg },
                                label = { Text(if (neg == 0.0) "No Neg" else "-$neg", fontSize = 11.sp) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onStartFromExisting(title, durationText.toIntOrNull() ?: 30, negativeMarks)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) {
                        Text("Start Mock Test Now (${lastGeneratedMcqs.size}Q)")
                    }
                    HorizontalDivider(color = AiCardBorder)
                }

                Text("Or Generate a New Mock Test Set:", color = AiTextSecondary, fontSize = 12.sp)
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { c -> c.isDigit() } },
                    label = { Text("Question Count") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = AiTextPrimary, unfocusedTextColor = AiTextPrimary)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = AiTextSecondary) }
                    Button(
                        onClick = {
                            onGenerateNew(topic, (countText.toIntOrNull() ?: 20).coerceIn(5, 100), "Difficult", "NORCET")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AiAccentBlue)
                    ) { Text("Generate Set") }
                }
            }
        }
    }
}

@Composable
private fun SavedQuestionsDialog(
    saved: List<AiMcqItem>,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = AiCardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AiCardBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.82f)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Saved AI Questions (${saved.size})", color = AiTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Close", color = AiTextSecondary) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (saved.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No saved AI questions yet.", color = AiTextSecondary, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(saved.size) { index ->
                            val q = saved[index]
                            Surface(
                                color = Color(0xFF101319),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AiCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(q.question, color = AiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Answer: ${q.correctOptionLetter}", color = AiGreenActive, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(q.detailedRationale, color = AiTextSecondary, fontSize = 12.sp)
                                    TextButton(onClick = { onRemove(index) }) {
                                        Text("Remove", color = Color(0xFFF87171), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return null
            val maxDim = 1600
            val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height))
            if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            } else {
                raw
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun transformBitmap(src: Bitmap, rotationDegrees: Float, brightness: Float, contrast: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(rotationDegrees) }
    val rotated = if (rotationDegrees != 0f) {
        Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    } else {
        src
    }
    if (brightness == 0f && contrast == 1f) return rotated

    val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val cm = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, brightness,
            0f, contrast, 0f, 0f, brightness,
            0f, 0f, contrast, 0f, brightness,
            0f, 0f, 0f, 1f, 0f
        )
    )
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
    canvas.drawBitmap(rotated, 0f, 0f, paint)
    return out
}

private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
    val baos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
}

private fun readTextFromDocumentUri(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }?.take(25_000) ?: ""
    } catch (_: Exception) {
        ""
    }
}
