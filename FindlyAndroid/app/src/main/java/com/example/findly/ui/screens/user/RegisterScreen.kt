package com.example.findly.ui.screens.user

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.findly.ui.viewmodel.AccountViewModel
import com.example.findly.ui.viewmodel.PasswordRule

@Composable
fun RegisterScreen(viewModel: AccountViewModel) {

    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Реєстрація", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Логін") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            isError = viewModel.validationErrors.isNotEmpty()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- БЛОК ВИВЕДЕННЯ ПОМИЛОК ---

        Text("Вимоги до паролю:", style = MaterialTheme.typography.labelMedium, color = Color.Gray)

        Spacer(modifier = Modifier.height(4.dp))

        PasswordRule.values().forEach { rule ->
            // Перевіряємо, чи це правило було порушено
            val isViolated = viewModel.failedRules.contains(rule)

            // Визначаємо колір та іконку
            val color = if (isViolated) MaterialTheme.colorScheme.error else Color.Gray
            val icon = if (isViolated) "❌" else "✅" // Або можна галочку "✓", якщо реалізувати локальну перевірку

            Text(
                text = "$icon ${rule.label}",
                color = color,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isViolated) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        viewModel.errorMessage?.let { msg ->
            Text(text = msg, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = { viewModel.register(login, password) },
            enabled = !viewModel.isLoading && login.isNotEmpty() && password.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text("Зареєструватися")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = { viewModel.navigateToLogin() }) {
            Text("Автентифікація")
        }
    }
}