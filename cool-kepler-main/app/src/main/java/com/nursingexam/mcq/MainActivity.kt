package com.nursingexam.mcq

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nursingexam.mcq.auth.AuthViewModel
import com.nursingexam.mcq.paywall.AccessViewModel
import com.nursingexam.mcq.ui.NursingExamApp
import com.nursingexam.mcq.ui.theme.Ink
import com.nursingexam.mcq.ui.theme.NursingMcqTheme
import com.nursingexam.mcq.ui.theme.ThemeMode
import com.nursingexam.mcq.viewmodel.ExamViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeMode.load(this) // light by default; remembers the user's choice
        setContent {
            val dark = ThemeMode.dark
            // System bars follow the app's own light/dark choice, not the phone's.
            SideEffect {
                val bar = if (dark) {
                    SystemBarStyle.dark(Color.parseColor("#08080A"))
                } else {
                    SystemBarStyle.light(Color.parseColor("#FAFAF7"), Color.parseColor("#08080A"))
                }
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
            }
            NursingMcqTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Ink.Bg, contentColor = Ink.Fg) {
                    val examViewModel: ExamViewModel = viewModel()
                    val authViewModel: AuthViewModel = viewModel()
                    val accessViewModel: AccessViewModel = viewModel()
                    NursingExamApp(viewModel = examViewModel, auth = authViewModel, access = accessViewModel)
                }
            }
        }
    }
}