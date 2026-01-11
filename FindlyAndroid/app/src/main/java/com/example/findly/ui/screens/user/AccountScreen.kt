package com.example.findly.ui.screens.user

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.findly.ui.viewmodel.AccountState
import com.example.findly.ui.viewmodel.AccountViewModel

@Composable
fun AccountScreen() {
    val viewModel: AccountViewModel = viewModel()

    when (viewModel.uiState) {
        AccountState.LOGIN -> {
            LoginScreen(viewModel)
        }
        AccountState.REGISTER -> {
            RegisterScreen(viewModel)
        }
        AccountState.PROFILE -> {
            UserProfileView(viewModel)
        }
    }
}