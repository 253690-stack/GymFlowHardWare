package com.upchiapas.gymflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import com.upchiapas.gymflow.feature.hardware.presentation.screen.AmigosScreen
import com.upchiapas.gymflow.feature.auth.presentation.screen.LoginScreen
import com.upchiapas.gymflow.feature.auth.presentation.screen.RegisterScreen
import com.upchiapas.gymflow.feature.auth.presentation.viewmodel.AuthViewModel
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaFormScreen
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaListScreen
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaDetailScreen
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole
import com.upchiapas.gymflow.feature.coach.presentation.screen.CoachHomeScreen
import com.upchiapas.gymflow.ui.theme.GymFlowTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GymFlowTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Configuramos el controlador de navegación
                    val navController = rememberNavController()

                    // Inyectamos el AuthViewModel usando nuestro Factory manual y el Repositorio del contenedor
                    val authViewModel: AuthViewModel = hiltViewModel()
                    val rutinaViewModel: RutinaViewModel = hiltViewModel()

                    // Verificamos sesión para decidir qué pantalla abrir primero
                    val startDestination = when {
                        !authViewModel.checkSession() -> "login"
                        authViewModel.getCurrentRole() == UserRole.COACH -> "home_coach"
                        else -> "home"
                    }
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route

                    Scaffold(
                        bottomBar = {
                            if (currentRoute == "home" || currentRoute == "amigos") {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = currentRoute == "home",
                                        onClick = {
                                            navController.navigate("home") {
                                                popUpTo("home") { inclusive = true }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Default.FitnessCenter,
                                                contentDescription = "Rutinas"
                                            )
                                        },
                                        label = { Text("Rutinas") }
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute == "amigos",
                                        onClick = {
                                            navController.navigate("amigos") {
                                                popUpTo("home")
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Default.People,
                                                contentDescription = "Amigos"
                                            )
                                        },
                                        label = { Text("Amigos") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->

                        // Definimos las rutas
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            //Rutas de Autentificación
                            composable("login") {
                                LoginScreen(
                                    viewModel = authViewModel,
                                    onNavigateToRegister = { navController.navigate("register") },
                                    onLoginSuccess = {
                                        rutinaViewModel.loadRutinas()
                                        rutinaViewModel.cargarFotosProgreso()
                                        val destino = if (authViewModel.getCurrentRole() == UserRole.COACH) "home_coach" else "home"
                                        navController.navigate(destino) {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable("register") {
                                RegisterScreen(
                                    viewModel = authViewModel,
                                    onNavigateToLogin = { navController.navigate("login") },
                                    onRegisterSuccess = {
                                        rutinaViewModel.loadRutinas()
                                        rutinaViewModel.cargarFotosProgreso()
                                        val destino = if (authViewModel.getCurrentRole() == UserRole.COACH) "home_coach" else "home"
                                        navController.navigate(destino) {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable("home") {
                                RutinaListScreen(
                                    viewModel = rutinaViewModel,
                                    onNavigateToDetail = { rutinaId ->
                                        navController.navigate("rutina_detail/$rutinaId")
                                    },
                                    onNavigateToForm = { rutinaId ->
                                        if (rutinaId == null) {
                                            navController.navigate("rutina_form")
                                        } else {
                                            navController.navigate("rutina_form?rutinaId=$rutinaId")
                                        }
                                    },
                                    onLogout = {
                                        authViewModel.logout()
                                        rutinaViewModel.limpiarEstadoAlCerrarSesion()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable("home_coach") {
                                CoachHomeScreen(
                                    viewModel = rutinaViewModel,
                                    onNavigateToForm = { rutinaId ->
                                        if (rutinaId == null) navController.navigate("rutina_form")
                                        else navController.navigate("rutina_form?rutinaId=$rutinaId")
                                    },
                                    onLogout = {
                                        authViewModel.logout()
                                        rutinaViewModel.limpiarEstadoAlCerrarSesion()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }


                            composable(
                                route = "rutina_form?rutinaId={rutinaId}",
                                arguments = listOf(navArgument("rutinaId") {
                                    type = NavType.StringType; nullable = true
                                })
                            ) { backStackEntry ->
                                val rutinaId = backStackEntry.arguments?.getString("rutinaId")
                                RutinaFormScreen(
                                    viewModel = rutinaViewModel,
                                    rutinaId = rutinaId,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable("amigos") {
                                AmigosScreen()
                            }

                            composable(
                                route = "rutina_detail/{rutinaId}",
                                arguments = listOf(navArgument("rutinaId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val rutinaId = backStackEntry.arguments?.getString("rutinaId") ?: ""
                                RutinaDetailScreen(
                                    rutinaId = rutinaId,
                                    viewModel = rutinaViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}