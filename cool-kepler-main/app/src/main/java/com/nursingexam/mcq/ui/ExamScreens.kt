package com.nursingexam.mcq.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.nursingexam.mcq.ui.theme.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nursingexam.mcq.auth.AuthViewModel
import com.nursingexam.mcq.paywall.AccessViewModel
import com.nursingexam.mcq.paywall.PackCatalog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import com.nursingexam.mcq.data.QuestionRepository
import com.nursingexam.mcq.model.*
import com.nursingexam.mcq.viewmodel.ExamViewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun NursingExamApp(viewModel: ExamViewModel, auth: AuthViewModel, access: AccessViewModel) {
    val state by viewModel.uiState.collectAsState()
    val authState by auth.state.collectAsState()
    val accessState by access.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Which pack's unlock screen is open (survives rotation).
    var paywallId by rememberSaveable { mutableStateOf<String?>(null) }

    // Tell the paywall server who is signed in. A fresh sign-in makes this phone the active one.
    val uid = authState.user?.uid
    LaunchedEffect(uid, authState.freshSignIn) {
        access.bind(
            newUid = uid,
            fresh = authState.freshSignIn,
            onReplaced = { auth.signOutBecauseReplaced(context) },
            onClaimed = auth::consumeFreshSignIn
        )
    }
    // While the app is on screen, check every minute that this phone is still the active one.
    LaunchedEffect(uid) {
        if (uid != null) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                access.refresh()
                while (true) {
                    delay(60_000)
                    access.refresh()
                }
            }
        }
    }
    LaunchedEffect(Unit) { viewModel.restoreSavedQuiz(context) }

    // Wait for Firebase to report the stored session, then show the sign-in screen only when needed.
    if (!authState.ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (authState.needsAuthScreen) {
        AuthScreen(auth = auth, state = authState)
        return
    }

    // System Back: leave options / result screens for Home instead of closing the app.
    // (The quiz handles Back itself; Home uses the default behaviour.)
    BackHandler(
        enabled = state.screen == AppScreen.APP_OPTIONS || state.screen == AppScreen.RESULT
    ) {
        viewModel.returnHome()
    }

    state.loadError?.let { message ->
        InkDialog(
            title = "Test unavailable",
            onDismiss = viewModel::dismissLoadError,
            dismissText = "ok"
        ) { BodyText(message, color = Ink.Dim) }
    }

    val paywallPack = paywallId?.let { PackCatalog.packById(it) }
    if (paywallPack != null) {
        LaunchedEffect(paywallPack.productId) { access.loadPrices() }
        PaywallScreen(
            pack = paywallPack,
            access = accessState,
            signedIn = authState.user != null,
            onBuy = { context.findActivity()?.let { access.buy(it, paywallPack.productId) } },
            onRestore = access::restore,
            onSignIn = { paywallId = null; access.clearMessage(); auth.showAuthScreen() },
            onClose = { paywallId = null; access.clearMessage() }
        )
        return
    }

    val testInfo = remember(state.selectedMode, state.examHistory) {
        TestInfo(state.selectedMode, TestRowFormat.donePercentById(state.examHistory))
    }
    CompositionLocalProvider(LocalTestInfo provides testInfo) {
    ProvidePackAccess(PackAccess(accessState.owned) { pack -> paywallId = pack.productId }) {
    when (state.screen) {
        AppScreen.HOME -> HomeScreen(
            selectedMode = state.selectedMode,
            onModeChange = viewModel::setExamMode,
            onSelectExam = { category ->
                // Locked tests open the unlock screen instead of starting.
                if (PackCatalog.isLocked(category.id, accessState.owned)) {
                    paywallId = PackCatalog.packFor(category.id)?.productId
                } else {
                    viewModel.startExam(context, category)
                }
            },
            onOpenAppOptions = viewModel::openAppOptions
        )
        AppScreen.APP_OPTIONS -> AppOptionsScreen(
            auth = auth,
            authState = authState,
            examHistory = state.examHistory,
            lastResult = state.result,
            onBack = viewModel::returnHome
        )

        AppScreen.QUIZ -> QuizScreen(
            state = state,
            onSelectOption = viewModel::selectOption,
            onClear = viewModel::clearResponse,
            onToggleReview = viewModel::toggleMarkForReview,
            onPrev = viewModel::previousQuestion,
            onNext = viewModel::nextQuestion,
            onJump = viewModel::jumpToQuestion,
            onSubmit = viewModel::submitExam,
            onExit = viewModel::returnHome
        )

        AppScreen.RESULT -> ResultScreen(
            state = state,
            onRetake = { state.activeExam?.let { viewModel.startExam(context, it) } },
            onHome = viewModel::returnHome
        )
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedMode: ExamMode,
    onModeChange: (ExamMode) -> Unit,
    onSelectExam: (ExamCategory) -> Unit,
    onOpenAppOptions: () -> Unit
) {
    InkScaffold(scrollable = false) {
        Column(modifier = Modifier.fillMaxSize()) {
            var showGulfFolder by remember { mutableStateOf(false) }
            var showRrbFolder by remember { mutableStateOf(false) }
            var showPgiMockFolder by remember { mutableStateOf(false) }
            var showPgiPyqFolder by remember { mutableStateOf(false) }
            var showPgiChdFolder by remember { mutableStateOf(false) }
            var showNorcetMockFolder by remember { mutableStateOf(false) }
            var showNorcetMsnFolder by remember { mutableStateOf(false) }
            var showNorcetNfFolder by remember { mutableStateOf(false) }
            var showNorcetPsyFolder by remember { mutableStateOf(false) }
            var showNclexFolder by remember { mutableStateOf(false) }
            var showSubjectWiseFolder by remember { mutableStateOf(false) }
            var showMsnMockFolder by remember { mutableStateOf(false) }
            var showChildHealthNursingFolder by remember { mutableStateOf(false) }
            var showPsychiatricMhnFolder by remember { mutableStateOf(false) }
            var showPsyNorcetScenarioFolder by remember { mutableStateOf(false) }
            var showNursingFoundationFolder by remember { mutableStateOf(false) }
            var showChnFolder by remember { mutableStateOf(false) }
            var showPharmacologyFolder by remember { mutableStateOf(false) }
            var showAnatomyPhysiologyFolder by remember { mutableStateOf(false) }
    var showBiochemistryNutritionFolder by remember { mutableStateOf(false) }
    var showMicrobiologyFolder by remember { mutableStateOf(false) }
    var showNursingEducationFolder by remember { mutableStateOf(false) }
    var showNursingManagementFolder by remember { mutableStateOf(false) }
    var showForensicNursingFolder by remember { mutableStateOf(false) }
    var showObgTestFolder by remember { mutableStateOf(false) }
    var showNursingResearchFolder by remember { mutableStateOf(false) }
    var showTargetNorcetPrelimsFolder by remember { mutableStateOf(false) }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Breadcrumb("nursingmcq / home")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThemeToggle()
                            TextLink("options →", onOpenAppOptions, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Headline("Ready to grind?")
                    Spacer(modifier = Modifier.height(28.dp))
                }
                item {
                    MonoLabel("mode", Modifier.padding(bottom = 8.dp))
                    ChoiceGroup {
                        ChoiceBlock(
                            title = "timed",
                            detail = "countdown timer · answers hidden until you submit",
                            selected = selectedMode == ExamMode.EXAM,
                            onClick = { onModeChange(ExamMode.EXAM) }
                        )
                        ChoiceBlock(
                            title = "practice",
                            detail = "no timer · see the answer right after you pick",
                            selected = selectedMode == ExamMode.PRACTICE,
                            onClick = { onModeChange(ExamMode.PRACTICE) }
                        )
                    }
                }
                item {
                    SectionLabel("pick your poison.")
                    Spacer(modifier = Modifier.height(4.dp))
                }
                item {
                    TestFolderCard(
                        title = "Prometric / DHA / HAAD / SNLE / DOH / MOH",
                        subtitle = "Folder: 61 Tests (12×150Q, 20×100Q, 29×50Q) • No Negative Marking",
                        expanded = showGulfFolder,
                        onToggle = { showGulfFolder = !showGulfFolder }
                    )
                }
                if (showGulfFolder) {
                    items(QuestionRepository.gulfTestCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                    items(QuestionRepository.gulf100TestCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                    items(QuestionRepository.gulf50TestCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                }
                item {
                    SectionLabel("indian nursing officer & full bank mocks")
                }
                item {
                    TestFolderCard(
                        title = "RRB Nursing Superintendent",
                        subtitle = "Folder: 6 Tests (Previous Year 2026 & 2025 • 3 Shifts each) • 1/3 Negative Marking",
                        expanded = showRrbFolder,
                        onToggle = { showRrbFolder = !showRrbFolder }
                    )
                }
                if (showRrbFolder) {
                    items(QuestionRepository.rrb2026ShiftCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                    items(QuestionRepository.rrbShiftCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                }
                item {
                    TestFolderCard(
                        title = "PGI MOCK TEST",
                        subtitle = "Folders: PGI PYQ (${QuestionRepository.pgiPyqCategories.size} Tests) • PGI Chandigarh (${QuestionRepository.pgiChandigarhCategories.size} Sets of 100Q)",
                        expanded = showPgiMockFolder,
                        onToggle = { showPgiMockFolder = !showPgiMockFolder }
                    )
                }

                if (showPgiMockFolder) {
                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "PGI PYQ",
                                subtitle = "${QuestionRepository.pgiPyqCategories.size} Tests • Previous Year Questions (1/4 Negative Marking)",
                                expanded = showPgiPyqFolder,
                                onToggle = { showPgiPyqFolder = !showPgiPyqFolder }
                            )
                        }
                    }

                    if (showPgiPyqFolder) {
                        items(QuestionRepository.pgiPyqCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "PGI Chandigarh",
                                subtitle = "${QuestionRepository.pgiChandigarhCategories.size} Sets (100 MCQs each) • 1/4 Negative Marking",
                                expanded = showPgiChdFolder,
                                onToggle = { showPgiChdFolder = !showPgiChdFolder }
                            )
                        }
                    }

                    if (showPgiChdFolder) {
                        items(QuestionRepository.pgiChandigarhCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }
                }

                item {
                    TestFolderCard(
                        title = "NORCET MOCK TEST",
                        subtitle = "Folders: MSN Mock Test (${QuestionRepository.norcetMsnMockCategories.size} Sets • 652 MCQs) • Nursing Foundation (${QuestionRepository.norcetNursingFoundationCategories.size} Sets • 200 MCQs) • Psychiatric (${QuestionRepository.norcetPsychiatricCategories.size} Sets • 255 MCQs)",
                        expanded = showNorcetMockFolder,
                        onToggle = { showNorcetMockFolder = !showNorcetMockFolder }
                    )
                }

                if (showNorcetMockFolder) {
                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "MSN Mock Test",
                                subtitle = "${QuestionRepository.norcetMsnMockCategories.size} Sets • 652 MCQs (Medical-Surgical Nursing • 1/3 Negative Marking)",
                                expanded = showNorcetMsnFolder,
                                onToggle = { showNorcetMsnFolder = !showNorcetMsnFolder }
                            )
                        }
                    }

                    if (showNorcetMsnFolder) {
                        items(QuestionRepository.norcetMsnMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Nursing Foundation",
                                subtitle = "${QuestionRepository.norcetNursingFoundationCategories.size} Sets • 200 MCQs (Nursing Foundation • 1/3 Negative Marking)",
                                expanded = showNorcetNfFolder,
                                onToggle = { showNorcetNfFolder = !showNorcetNfFolder }
                            )
                        }
                    }

                    if (showNorcetNfFolder) {
                        items(QuestionRepository.norcetNursingFoundationCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Psychiatric",
                                subtitle = "${QuestionRepository.norcetPsychiatricCategories.size} Sets • 255 MCQs (Mental Health Nursing • 1/3 Negative Marking)",
                                expanded = showNorcetPsyFolder,
                                onToggle = { showNorcetPsyFolder = !showNorcetPsyFolder }
                            )
                        }
                    }

                    if (showNorcetPsyFolder) {
                        items(QuestionRepository.norcetPsychiatricCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }
                }

                item {
                    TestFolderCard(
                        title = "NCLEX",
                        subtitle = "${QuestionRepository.nclexCategories.size} Test • 100 MCQs with Rationales",
                        expanded = showNclexFolder,
                        onToggle = { showNclexFolder = !showNclexFolder }
                    )
                }

                if (showNclexFolder) {
                    items(QuestionRepository.nclexCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                }

                item {
                    TestFolderCard(
                        title = "Subject Wise Mock Test",
                        subtitle = "Folders: MSN (${QuestionRepository.msnMockCategories.size}) • Child Health Nursing (${QuestionRepository.childHealthNursingPediatricsMockCategories.size}) • Psychiatric (${QuestionRepository.psychiatricMhnMockCategories.size}) • Nursing Foundation (${QuestionRepository.nursingFoundationMockCategories.size}) • Community Health Nursing (${QuestionRepository.communityHealthNursingMockCategories.size}) • Pharmacology (${QuestionRepository.pharmacologyMockCategories.size}) • Anatomy & Physiology (${QuestionRepository.anatomyAndPhysiologyMockCategories.size})",
                        expanded = showSubjectWiseFolder,
                        onToggle = { showSubjectWiseFolder = !showSubjectWiseFolder }
                    )
                }

                if (showSubjectWiseFolder) {
                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "MSN Mock Test",
                                subtitle = "${QuestionRepository.msnMockCategories.size} Tests • 2,798 MCQs (Medical-Surgical Nursing)",
                                expanded = showMsnMockFolder,
                                onToggle = { showMsnMockFolder = !showMsnMockFolder }
                            )
                        }
                    }

                    if (showMsnMockFolder) {
                        items(QuestionRepository.msnMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Child Health Nursing (Pediatrics)",
                                subtitle = "${QuestionRepository.childHealthNursingPediatricsMockCategories.size} Tests • 2,501 MCQs (Pediatrics)",
                                expanded = showChildHealthNursingFolder,
                                onToggle = { showChildHealthNursingFolder = !showChildHealthNursingFolder }
                            )
                        }
                    }

                    if (showChildHealthNursingFolder) {
                        items(QuestionRepository.childHealthNursingPediatricsMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Psychiatric (Mental Health Nursing) Mock Test",
                                subtitle = "${QuestionRepository.psychiatricMhnMockCategories.size} Tests • 345 MCQs (Mental Health Nursing)",
                                expanded = showPsychiatricMhnFolder,
                                onToggle = { showPsychiatricMhnFolder = !showPsychiatricMhnFolder }
                            )
                        }
                    }

                    if (showPsychiatricMhnFolder) {
                        item {
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                TestFolderCard(
                                    title = "NORCET Scenario Based Test",
                                    subtitle = "${QuestionRepository.psychiatricNorcetScenarioCategories.size} Sets • 325 MCQs (Mental Health Nursing)",
                                    expanded = showPsyNorcetScenarioFolder,
                                    onToggle = { showPsyNorcetScenarioFolder = !showPsyNorcetScenarioFolder }
                                )
                            }
                        }
                        if (showPsyNorcetScenarioFolder) {
                            items(QuestionRepository.psychiatricNorcetScenarioCategories, key = { it.id }) { exam ->
                                Box(modifier = Modifier.padding(start = 36.dp)) {
                                    ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                                }
                            }
                        }
                        items(QuestionRepository.psychiatricMhnMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Nursing Foundation",
                                subtitle = "${QuestionRepository.nursingFoundationMockCategories.size} Tests • 1,550 MCQs (Nursing Foundation)",
                                expanded = showNursingFoundationFolder,
                                onToggle = { showNursingFoundationFolder = !showNursingFoundationFolder }
                            )
                        }
                    }

                    if (showNursingFoundationFolder) {
                        items(QuestionRepository.nursingFoundationMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Community Health Nursing",
                                subtitle = "${QuestionRepository.communityHealthNursingMockCategories.size} Tests • 550 MCQs (Community Health Nursing)",
                                expanded = showChnFolder,
                                onToggle = { showChnFolder = !showChnFolder }
                            )
                        }
                    }

                    if (showChnFolder) {
                        items(QuestionRepository.communityHealthNursingMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Pharmacology",
                                subtitle = "${QuestionRepository.pharmacologyMockCategories.size} Tests • 958 MCQs (Pharmacology)",
                                expanded = showPharmacologyFolder,
                                onToggle = { showPharmacologyFolder = !showPharmacologyFolder }
                            )
                        }
                    }

                    if (showPharmacologyFolder) {
                        items(QuestionRepository.pharmacologyMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Anatomy & Physiology",
                                subtitle = "${QuestionRepository.anatomyAndPhysiologyMockCategories.size} Tests • 2,130 MCQs (Anatomy & Physiology)",
                                expanded = showAnatomyPhysiologyFolder,
                                onToggle = { showAnatomyPhysiologyFolder = !showAnatomyPhysiologyFolder }
                            )
                        }
                    }

                    if (showAnatomyPhysiologyFolder) {
                        items(QuestionRepository.anatomyAndPhysiologyMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Biochemistry & Nutrition",
                                subtitle = "${QuestionRepository.biochemistryAndNutritionMockCategories.size} Tests • 600 MCQs (Biochemistry & Nutrition)",
                                expanded = showBiochemistryNutritionFolder,
                                onToggle = { showBiochemistryNutritionFolder = !showBiochemistryNutritionFolder }
                            )
                        }
                    }

                    if (showBiochemistryNutritionFolder) {
                        items(QuestionRepository.biochemistryAndNutritionMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Microbiology",
                                subtitle = "${QuestionRepository.microbiologyMockCategories.size} Tests • 250 MCQs (Microbiology)",
                                expanded = showMicrobiologyFolder,
                                onToggle = { showMicrobiologyFolder = !showMicrobiologyFolder }
                            )
                        }
                    }

                    if (showMicrobiologyFolder) {
                        items(QuestionRepository.microbiologyMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Nursing Education",
                                subtitle = "${QuestionRepository.nursingEducationMockCategories.size} Tests • 649 MCQs (Nursing Education)",
                                expanded = showNursingEducationFolder,
                                onToggle = { showNursingEducationFolder = !showNursingEducationFolder }
                            )
                        }
                    }

                    if (showNursingEducationFolder) {
                        items(QuestionRepository.nursingEducationMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Nursing Management & Leadership",
                                subtitle = "${QuestionRepository.nursingManagementLeadershipMockCategories.size} Tests • 440 MCQs (Nursing Management & Leadership)",
                                expanded = showNursingManagementFolder,
                                onToggle = { showNursingManagementFolder = !showNursingManagementFolder }
                            )
                        }
                    }

                    if (showNursingManagementFolder) {
                        items(QuestionRepository.nursingManagementLeadershipMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Forensic Nursing & Indian Laws",
                                subtitle = "${QuestionRepository.forensicNursingIndianLawsMockCategories.size} Tests • 1,020 MCQs (Forensic Nursing & Indian Laws)",
                                expanded = showForensicNursingFolder,
                                onToggle = { showForensicNursingFolder = !showForensicNursingFolder }
                            )
                        }
                    }

                    if (showForensicNursingFolder) {
                        items(QuestionRepository.forensicNursingIndianLawsMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item(key = "folder_obg_test") {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "OBG Test",
                                subtitle = "${QuestionRepository.obgTestMockCategories.size} Tests • 695 MCQs (Obstetrics & Gynecology)",
                                expanded = showObgTestFolder,
                                onToggle = { showObgTestFolder = !showObgTestFolder }
                            )
                        }
                    }

                    if (showObgTestFolder) {
                        items(QuestionRepository.obgTestMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }

                    item(key = "folder_nursing_research") {
                        Box(modifier = Modifier.padding(start = 12.dp)) {
                            TestFolderCard(
                                title = "Nursing Research & Statistics",
                                subtitle = "${QuestionRepository.nursingResearchStatisticsMockCategories.size} Tests • 590 MCQs (Nursing Research & Statistics)",
                                expanded = showNursingResearchFolder,
                                onToggle = { showNursingResearchFolder = !showNursingResearchFolder }
                            )
                        }
                    }

                    if (showNursingResearchFolder) {
                        items(QuestionRepository.nursingResearchStatisticsMockCategories, key = { it.id }) { exam ->
                            Box(modifier = Modifier.padding(start = 24.dp)) {
                                ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                            }
                        }
                    }
                }

                item(key = "folder_target_norcet_prelims") {
                    TestFolderCard(
                        title = "TARGET NORCET 1.0 (Prelims) Series",
                        subtitle = "${QuestionRepository.targetNorcetPrelimsCategories.size} Tests • 2,400 MCQs (100 MCQs Each)",
                        expanded = showTargetNorcetPrelimsFolder,
                        onToggle = { showTargetNorcetPrelimsFolder = !showTargetNorcetPrelimsFolder }
                    )
                }

                if (showTargetNorcetPrelimsFolder) {
                    items(QuestionRepository.targetNorcetPrelimsCategories, key = { it.id }) { exam ->
                        Box(modifier = Modifier.padding(start = 24.dp)) {
                            ExamCategoryCard(exam = exam, onClick = { onSelectExam(exam) })
                        }
                    }
                }


            }
        }
    }
}

@Composable
private fun TestFolderCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    TestRow(
        title = title,
        number = "dir",
        extra = subtitle,
        trailing = if (expanded) "−" else "+",
        onClick = onToggle
    )
}

@Composable
private fun ExamCategoryCard(
    exam: ExamCategory,
    onClick: () -> Unit
) {
    val access = LocalPackAccess.current
    val pack = PackCatalog.packFor(exam.id)
    val locked = pack != null && PackCatalog.isLocked(exam.id, access.owned)
    val info = LocalTestInfo.current
    val parsed = TestRowFormat.parseSubtitle(exam.subtitle)
    val done = info.donePercent[exam.id]
    val tags = buildList {
        if (locked) add("locked") else if (pack != null && PackCatalog.isFree(exam.id)) add("free")
        if (TestRowFormat.isPreviousYear(exam.title, exam.subtitle)) add("previous year")
        if (size < 2) add(TestRowFormat.modeTag(info.mode))
    }
    TestRow(
        title = exam.title,
        number = PackCatalog.numberOf(exam.id)?.let(TestRowFormat::numberLabel),
        detail = TestRowFormat.detailLine(parsed.questions, exam.durationMinutes),
        extra = parsed.rest.takeIf { it.isNotBlank() },
        status = if (done != null) "done $done%" else "new",
        statusDone = done != null,
        tags = tags,
        trailing = if (locked) null else "→",
        onClick = if (locked && pack != null) ({ access.onLocked(pack) }) else onClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    state: ExamUiState,
    onSelectOption: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleReview: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJump: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val question = state.questions.getOrNull(state.currentIndex) ?: return
    val chosenIndex = state.selectedAnswers[state.currentIndex]
    val isMarked = state.currentIndex in state.markedForReview
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    // Back during a quiz asks first instead of closing the app and losing the attempt.
    BackHandler { showSubmitDialog = true }

    val total = state.questions.size
    val isExam = state.selectedMode == ExamMode.EXAM
    val lowTime = isExam && state.remainingSeconds <= 30
    val isLast = state.currentIndex == state.questions.lastIndex

    InkScaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "q %02d / %02d", state.currentIndex + 1, total),
                        style = InkText.Breadcrumb.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (isExam) formatSeconds(state.remainingSeconds) else "practice",
                        style = InkText.Mono.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (lowTime) Ink.Accent else Ink.Fg
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))
                ProgressLine((state.currentIndex + 1).toFloat() / total.coerceAtLeast(1))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextLink("palette", { showPalette = true })
                    TextLink("submit", { showSubmitDialog = true })
                }
            }
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Ink.Bg)
                    .padding(horizontal = ScreenPadding)
                    .padding(top = 8.dp, bottom = 8.dp)
            ) {
                PrimaryButton(
                    text = if (isLast) "finish & submit →" else "next →",
                    onClick = { if (isLast) showSubmitDialog = true else onNext() }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextLink("← previous", onPrev, enabled = state.currentIndex > 0)
                    TextLink("clear", onClear, enabled = chosenIndex != null)
                    TextLink(if (isMarked) "unmark" else "mark for review", onToggleReview)
                }
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        MonoLabel(question.subject)
        Spacer(Modifier.height(8.dp))
        Text(text = question.text, style = InkText.Question)
        Spacer(Modifier.height(20.dp))
        ThinDivider()

        val optionLabels = listOf("a", "b", "c", "d")
        question.options.forEachIndexed { idx, optionText ->
            val isSelected = chosenIndex == idx
            val showFeedback = state.selectedMode == ExamMode.PRACTICE && chosenIndex != null
            val isRight = showFeedback && idx == question.correctOptionIndex
            val isWrongPick = showFeedback && isSelected && idx != question.correctOptionIndex
            val accent = isWrongPick || (isSelected && !showFeedback)
            val letterColor = when {
                accent -> Ink.Accent
                isRight -> Ink.Fg
                else -> Ink.Dim
            }
            val lineColor = when {
                accent -> Ink.Accent
                isRight -> Ink.Fg
                else -> Ink.Line
            }
            // Never rely on colour alone: the state is also written out.
            val marker = when {
                isRight -> "✓ correct"
                isWrongPick -> "x wrong"
                isSelected -> "selected"
                else -> null
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.RadioButton) { onSelectOption(idx) }
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = optionLabels.getOrElse(idx) { "${idx + 1}" },
                        style = InkText.Mono.copy(color = letterColor, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                        modifier = Modifier.width(28.dp)
                    )
                    Text(
                        text = optionText,
                        style = InkText.Body.copy(
                            fontSize = 17.sp,
                            fontWeight = if (isSelected || isRight) FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (marker != null) {
                        Text(
                            text = marker,
                            style = InkText.Label.copy(color = if (accent) Ink.Accent else Ink.Fg),
                            modifier = Modifier.padding(start = 10.dp, top = 3.dp)
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (accent || isRight) 2.dp else 1.dp)
                        .background(lineColor)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPalette) {
        ModalBottomSheet(
            onDismissRequest = { showPalette = false },
            containerColor = Ink.Raised,
            shape = RoundedCornerShape(0.dp),
            dragHandle = null,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = ScreenPadding)
                    .padding(top = 20.dp, bottom = 24.dp)
                    .navigationBarsPadding()
            ) {
                Breadcrumb("nursingmcq / palette")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${state.selectedAnswers.size} / ${state.questions.size} answered",
                    style = InkText.RowTitle
                )
                Spacer(Modifier.height(4.dp))
                SmallText("marked ${state.markedForReview.size} · remaining ${state.questions.size - state.selectedAnswers.size}")
                SmallText("white = answered · red * = marked · outline = skipped · dim = not visited")
                Spacer(Modifier.height(16.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(state.questions.size) { idx ->
                        val isAnswered = state.selectedAnswers.containsKey(idx)
                        val isReview = idx in state.markedForReview
                        val isVisited = idx in state.visitedIndices

                        val fill = when {
                            isReview -> Ink.Accent
                            isAnswered -> Ink.Fg
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isReview || isAnswered -> Ink.OnAccent
                            isVisited -> Ink.Fg
                            else -> Ink.Dim
                        }
                        val edge = when {
                            isReview || isAnswered -> fill
                            isVisited -> Ink.Fg
                            else -> Ink.Line
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .fillMaxWidth()
                                .background(fill)
                                .border(1.dp, edge)
                                .clickable(role = Role.Button) {
                                    onJump(idx)
                                    showPalette = false
                                }
                        ) {
                            Text(
                                text = if (isReview) "${idx + 1}*" else "${idx + 1}",
                                style = InkText.Mono.copy(color = textColor, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        InkDialog(
            title = "Submit exam?",
            onDismiss = { showSubmitDialog = false },
            confirmText = "submit",
            onConfirm = {
                showSubmitDialog = false
                onSubmit()
            },
            dismissText = "continue"
        ) {
            BodyText("answered: ${state.selectedAnswers.size} / ${state.questions.size}", color = Ink.Dim)
            BodyText("marked for review: ${state.markedForReview.size}", color = Ink.Dim)
            TextLink(
                text = "quit without submitting",
                onClick = {
                    showSubmitDialog = false
                    onExit()
                },
                color = Ink.Accent
            )
        }
    }
}

@Composable
fun ResultScreen(
    state: ExamUiState,
    onRetake: () -> Unit,
    onHome: () -> Unit
) {
    val result = state.result ?: return

    val scorePercent = if (result.maxScore > 0) {
        (result.finalScore / result.maxScore * 100).coerceIn(0.0, 100.0).roundToInt()
    } else 0

    // Questions to go over first (wrong, then skipped), then the ones answered correctly.
    val indices = state.questions.indices.toList()
    val toReview = indices.filter { state.selectedAnswers[it] != state.questions[it].correctOptionIndex }
    val gotRight = indices.filter { state.selectedAnswers[it] == state.questions[it].correctOptionIndex }

    InkScaffold(scrollable = false) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                PageHeader("nursingmcq / results", "That's your score.")
                MonoLabel(state.activeExam?.title ?: "exam result")
                Text(
                    text = "$scorePercent%",
                    style = InkText.Giant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(8.dp))
                SmallText(
                    String.format(Locale.US, "score %.2f / %.1f · accuracy %.1f%%", result.finalScore, result.maxScore, result.accuracyPercent)
                )
                Spacer(Modifier.height(20.dp))
                ThinDivider()
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    ResultStat("correct", result.correctCount, Modifier.weight(1f))
                    ResultStat("wrong", result.wrongCount, Modifier.weight(1f))
                    ResultStat("skipped", result.unattemptedCount, Modifier.weight(1f))
                }
                ThinDivider()
                Spacer(Modifier.height(20.dp))
                PrimaryButton("retake test →", onRetake)
                Spacer(Modifier.height(10.dp))
                OutlineButton("all exams", onHome)
            }

            if (result.domainBreakdown.isNotEmpty()) {
                item { DomainProficiencyReportCard(domainBreakdown = result.domainBreakdown) }
            }

            if (toReview.isNotEmpty()) {
                item { SectionLabel("to review · ${toReview.size}") }
                items(toReview, key = { "review_$it" }) { idx -> ReviewItem(state, idx) }
            }
            if (gotRight.isNotEmpty()) {
                item { SectionLabel("answered correctly · ${gotRight.size}") }
                items(gotRight, key = { "right_$it" }) { idx -> ReviewItem(state, idx) }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = "$value",
            style = InkText.RowTitle.copy(fontSize = 32.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold)
        )
        MonoLabel(label)
    }
}

@Composable
private fun ReviewItem(state: ExamUiState, idx: Int) {
    val question = state.questions[idx]
    val userAnswer = state.selectedAnswers[idx]
    val isCorrect = userAnswer == question.correctOptionIndex
    val status = when {
        userAnswer == null -> "- skipped"
        isCorrect -> "✓ correct"
        else -> "x wrong"
    }
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        MonoLabel(
            text = String.format(Locale.US, "q %02d · %s · %s", idx + 1, status, question.subject),
            color = if (userAnswer != null && !isCorrect) Ink.Accent else Ink.Dim
        )
        Spacer(Modifier.height(6.dp))
        Text(text = question.text, style = InkText.RowTitle)
        Spacer(Modifier.height(8.dp))
        BodyText("✓ ${question.options[question.correctOptionIndex]}")
        if (userAnswer != null && !isCorrect) {
            Text(text = "x ${question.options[userAnswer]}", style = InkText.Body.copy(color = Ink.Accent))
        }
        if (question.rationale.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            MonoLabel("rationale")
            BodyText(question.rationale, color = Ink.Dim)
        }
        Spacer(Modifier.height(16.dp))
        ThinDivider()
    }
}

@Composable
private fun DomainProficiencyReportCard(domainBreakdown: List<DomainPerformance>) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel("by topic")
        domainBreakdown.forEach { perf ->
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(text = perf.domain.displayName, style = InkText.RowTitle.copy(fontSize = 17.sp, lineHeight = 21.sp))
                        SmallText(
                            if (perf.totalQuestions > 0) "${perf.correctCount}/${perf.totalQuestions} correct" else "not in this test"
                        )
                    }
                    if (perf.totalQuestions > 0) {
                        Text(
                            text = "${perf.percentScore}%",
                            style = InkText.Mono.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (perf.percentScore < 50) Ink.Accent else Ink.Fg
                            ),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(Ink.Line)) {
                    if (perf.totalQuestions > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth((perf.percentScore / 100f).coerceIn(0f, 1f))
                                .height(2.dp)
                                .background(if (perf.percentScore < 50) Ink.Accent else Ink.Fg)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
