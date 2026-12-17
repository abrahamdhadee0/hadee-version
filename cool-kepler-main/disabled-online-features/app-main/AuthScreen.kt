package com.nursingexam.mcq.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nursingexam.mcq.data.OtpDispatchResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onRegister: (name: String, phone: String, email: String, password: String, onResult: (String?) -> Unit) -> Unit,
    onLoginWithPassword: (identifier: String, password: String, onResult: (String?) -> Unit) -> Unit,
    onSendOtp: (identifier: String, onResult: (OtpDispatchResult) -> Unit) -> Unit,
    onLoginWithOtp: (identifier: String, otp: String, onResult: (String?) -> Unit) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register
    var useOtpLogin by remember { mutableStateOf(false) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSentMessage by remember { mutableStateOf<String?>(null) }

    // Register state
    var regName by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nursing Officer MCQ CBT", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (selectedTab == 0) "Welcome Back" else "Create Your Account",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (selectedTab == 0) {
                    "Sign in with your Phone Number or Gmail"
                } else {
                    "Register with your Name, Phone Number & Password"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        errorMessage = null
                    },
                    text = { Text("Login", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        errorMessage = null
                        otpSentMessage = null
                    },
                    text = { Text("Register", fontWeight = FontWeight.SemiBold) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = {
                                loginIdentifier = it
                                errorMessage = null
                            },
                            label = { Text("Phone Number or Gmail") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilterChip(
                                selected = !useOtpLogin,
                                onClick = {
                                    useOtpLogin = false
                                    errorMessage = null
                                },
                                label = { Text("Password") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = useOtpLogin,
                                onClick = {
                                    useOtpLogin = true
                                    errorMessage = null
                                },
                                label = { Text("OTP") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!useOtpLogin) {
                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = {
                                    loginPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onLoginWithPassword(loginIdentifier, loginPassword) { err ->
                                        errorMessage = err
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Login")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSendOtp(loginIdentifier) { res ->
                                        if (res.sent) {
                                            otpSentMessage = res.message
                                            errorMessage = null
                                        } else {
                                            otpSentMessage = null
                                            errorMessage = res.message
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Send OTP")
                            }

                            otpSentMessage?.let { msg ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = {
                                    otpCode = it
                                    errorMessage = null
                                },
                                label = { Text("Enter 6-digit OTP") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onLoginWithOtp(loginIdentifier, otpCode) { err ->
                                        errorMessage = err
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Verify OTP & Login")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = regName,
                            onValueChange = {
                                regName = it
                                errorMessage = null
                            },
                            label = { Text("Full Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = regPhone,
                            onValueChange = {
                                regPhone = it
                                errorMessage = null
                            },
                            label = { Text("Phone Number *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = regEmail,
                            onValueChange = {
                                regEmail = it
                                errorMessage = null
                            },
                            label = { Text("Gmail (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = regPassword,
                            onValueChange = {
                                regPassword = it
                                errorMessage = null
                            },
                            label = { Text("Password *") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onRegister(regName, regPhone, regEmail, regPassword) { err ->
                                    errorMessage = err
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Register & Enter App")
                        }
                    }

                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
