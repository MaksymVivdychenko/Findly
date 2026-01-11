package com.example.findly.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import retrofit2.HttpException
import kotlinx.coroutines.launch
import com.example.findly.api.RetrofitClient
import com.example.findly.model.LoginRequest
import com.example.findly.model.RegisterRequest
import com.example.findly.model.ChangePasswordRequest
import com.example.findly.utils.SessionManager
import com.example.findly.utils.TokenManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

// Стани екрану
enum class AccountState {
    LOGIN,
    REGISTER,
    PROFILE
}

class AccountViewModel : ViewModel() {

    // --- СТАН UI ---
    // При старті: якщо є токен -> показуємо Профіль, інакше -> Логін
    var uiState by mutableStateOf(AccountState.LOGIN)
        private set

    // --- ДАНІ ---
    var userLogin by mutableStateOf<String>(TokenManager.getLogin() ?: "Користувач")
        private set

    var failedRules by mutableStateOf<List<PasswordRule>>(emptyList())
    var otherErrors by mutableStateOf<List<String>>(emptyList())
    var validationErrors by mutableStateOf<List<String>>(emptyList())
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null) // Для помилок входу/реєстрації
    var message by mutableStateOf<String?>(null)      // Для повідомлень профілю (зміна паролю)

    // --- НАВІГАЦІЯ ---

    init {
        viewModelScope.launch {
            refreshUserData()
            SessionManager.isLoggedIn.collect { isLogged ->
                if (isLogged) {
                    // Якщо увійшли -> показуємо Профіль і оновлюємо логін
                    uiState = AccountState.PROFILE
                } else {
                    // Якщо вийшли (або протух токен) -> показуємо Логін і чистимо дані
                    // Але тільки якщо ми вже не на екрані реєстрації (щоб не збивати юзера)
                    if (uiState != AccountState.REGISTER) {
                        uiState = AccountState.LOGIN
                    }
                }
            }
        }
    }

    fun navigateToRegister() {
        errorMessage = null
        uiState = AccountState.REGISTER
    }

    fun navigateToLogin() {
        errorMessage = null
        uiState = AccountState.LOGIN
    }

    // --- ЛОГІКА АВТОРИЗАЦІЇ (Перенесено з AuthViewModel) ---

    fun login(login: String, pass: String) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.api.login(LoginRequest(login, pass, FirebaseMessaging.getInstance().token.await()))

                // 1. Зберігаємо дані
                SessionManager.login(response.token, response.userId, response.login)

            }
            catch (e: HttpException)
            {
                val requestErrorString = e.response()?.errorBody()?.string()
                if(requestErrorString != null)
                {
                    val json = JSONObject(requestErrorString)
                    errorMessage = "Помилка входу: ${json.optString("message", "Помилка авторизації")}"
                }
            }
            catch (e: Exception) {
                errorMessage = "Помилка авторизації"
            } finally {
                isLoading = false
                userLogin = TokenManager.getLogin() ?: ""
            }
        }
    }

    private fun clearErrors() {
        errorMessage = null
        failedRules = emptyList()
        otherErrors = emptyList()
    }
    fun register(login: String, pass: String) {
        viewModelScope.launch {
            isLoading = true
            clearErrors()
            try {
                val response = RetrofitClient.api.register(RegisterRequest(login, pass, FirebaseMessaging.getInstance().token.await()))
                SessionManager.login(response.token, response.userId, response.login)

            } catch (e: HttpException) {
                val requestErrorString = e.response()?.errorBody()?.string()
                if (requestErrorString != null) {
                    try {
                        val json = JSONObject(requestErrorString)
                        errorMessage = json.optString("message", "Помилка реєстрації")

                        val errorsObject = json.optJSONObject("errors")

                        val newFailedRules = mutableListOf<PasswordRule>()
                        val newOtherErrors = mutableListOf<String>()

                        if (errorsObject != null) {
                            val keys = errorsObject.keys()
                            while (keys.hasNext()) {
                                val fieldName = keys.next() // Наприклад "Password" або "Login"
                                val errorsArray = errorsObject.getJSONArray(fieldName)

                                for (i in 0 until errorsArray.length()) {
                                    val errorText = errorsArray.getString(i)

                                    if (fieldName.equals("Password", ignoreCase = true)) {
                                        // ЛОГІКА: Шукаємо, якому правилу відповідає цей текст помилки
                                        val violatedRule = PasswordRule.values().find { rule ->
                                            rule.keywords.any { keyword ->
                                                errorText.contains(keyword, ignoreCase = true)
                                            }
                                        }

                                        if (violatedRule != null) {
                                            newFailedRules.add(violatedRule)
                                        } else {
                                            // Якщо прийшла помилка паролю, яку ми не розпізнали
                                            newOtherErrors.add(errorText)
                                        }
                                    } else {
                                        // Помилки не про пароль (наприклад, "Login already taken")
                                        newOtherErrors.add(errorText)
                                    }
                                }
                            }
                        }
                        failedRules = newFailedRules
                        otherErrors = newOtherErrors

                    } catch (parseEx: Exception) {
                        errorMessage = "Помилка обробки: ${parseEx.message}"
                    }
                }
            } catch (e: Exception) {
                // ... catch ...
            } finally {
                isLoading = false
                userLogin = TokenManager.getLogin() ?: ""
            }
        }
    }

    // --- ЛОГІКА ПРОФІЛЮ ---

    fun logout() {
        userLogin = ""
        SessionManager.logout()
    }

    fun refreshUserData() {
        userLogin = TokenManager.getLogin() ?: ""
    }

    fun changePassword(oldPass: String, newPass: String) {
        viewModelScope.launch {
            isLoading = true
            message = null
            try {
                val request = ChangePasswordRequest(newPassword = newPass, oldPassword = oldPass)
                val response = RetrofitClient.api.changePassword(request)
                message = response.message
            }
            catch (e: HttpException)
            {
                val requestErrorString = e.response()?.errorBody()?.string()
                if(requestErrorString != null)
                {
                    val json = JSONObject(requestErrorString)
                    message = "${json.optString("message", "Помилка зміни паролю")}"
                }
            }catch (e: Exception) {
                message = "Помилка: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }
}
enum class PasswordRule(val label: String, val keywords: List<String>) {
    LENGTH("Мінімум 8 символів", listOf("length", "characters", "довжина", "символів")),
    DIGIT("Хоча б одна цифра", listOf("digit", "number", "цифра", "цифру")),
    UPPERCASE("Хоча б одна велика літера", listOf("upper", "capital", "велика")),
    LOWERCASE("Хоча б одна мала літера", listOf("lower", "мала")),
    SPECIAL("Хоча б один спецсимвол (!@#$)", listOf("special", "symbol", "знак", "спецсимвол"))
}