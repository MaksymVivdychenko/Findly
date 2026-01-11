package com.example.findly.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.findly.ui.navigation.BottomNavItem
import com.example.findly.ui.screens.favorite.FavoritesScreen
import com.example.findly.ui.screens.user.AccountScreen
import com.example.findly.utils.NotificationAccessManger

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val context = LocalContext.current

    // 1. Отримуємо SharedPreferences
    val sharedPreferences = remember {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }

    // 2. Створюємо лаунчер для запиту дозволу
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                // Користувач дозволив
                println("Дозвіл на повідомлення отримано")
            } else {
                // Користувач відмовив
                println("Дозвіл відхилено")
            }
        }
    )

    // 3. Перевірка при запуску (LaunchedEffect спрацьовує один раз при старті екрану)
    LaunchedEffect(Unit) {
        // Читаємо значення, за замовчуванням true (якщо це перший запуск)
        val isFirstRun = sharedPreferences.getBoolean("is_first_run", true)
        val hasPermission = NotificationAccessManger.GetAccess()
        if (!hasPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                // Отримуємо поточний маршрут, щоб підсвітити активну кнопку
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // Список вкладок
                val items = listOf(
                    BottomNavItem.Favorites,
                    BottomNavItem.Search,
                    BottomNavItem.Account
                )

                items.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                // Це важливо: при натисканні "Назад" повертаємось на першу вкладку, а не виходимо з додатка
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                // Щоб не відкривати ту саму вкладку багаторазово
                                launchSingleTop = true
                                // Зберігаємо стан (наприклад, введений текст в логіні не зникне при перемиканні вкладок)
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // Тут відбувається магія перемикання екранів
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Search.route, // Стартовий екран - Пошук
            modifier = Modifier.padding(innerPadding)
        ) {
            // Вкладка 1: Пошук
            composable(BottomNavItem.Search.route) {
                SearchScreen()
            }

            // Вкладка 2: Обрані
            composable(BottomNavItem.Favorites.route) {
                FavoritesScreen()
            }

            // Вкладка 3: Акаунт (Тут живе вся ваша логіка авторизації)
            composable(BottomNavItem.Account.route) {
                AccountScreen()
            }
        }
    }
}