package com.upchiapas.gymflow

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.core.data.remote.SessionEventManager
import com.upchiapas.gymflow.feature.auth.domain.model.UserRole
import com.upchiapas.gymflow.feature.auth.presentation.screen.LoginScreen
import com.upchiapas.gymflow.feature.auth.presentation.screen.RegisterScreen
import com.upchiapas.gymflow.feature.auth.presentation.viewmodel.AuthViewModel
import com.upchiapas.gymflow.feature.coach.presentation.screen.CoachHomeScreen
import com.upchiapas.gymflow.feature.contact.presentation.screen.ContactScreen
import com.upchiapas.gymflow.feature.hardware.presentation.screen.AmigosScreen
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaDetailScreen
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaFormScreen
import com.upchiapas.gymflow.feature.rutina.presentation.screen.RutinaListScreen
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel
import com.upchiapas.gymflow.ui.theme.GymFlowTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionEventManager: SessionEventManager
    @Inject lateinit var apiService: GymApiService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GymFlowTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val authViewModel: AuthViewModel = hiltViewModel()
                    val rutinaViewModel: RutinaViewModel = hiltViewModel()

                    // Escucha global de HTTP 401 (sesión expirada o reinicio del servidor)
                    LaunchedEffect(Unit) {
                        sessionEventManager.sesionExpirada.collect {
                            authViewModel.logout()
                            rutinaViewModel.limpiarEstadoAlCerrarSesion()
                            Toast.makeText(
                                this@MainActivity,
                                "Tu sesión expiró. Inicia sesión nuevamente.",
                                Toast.LENGTH_LONG
                            ).show()
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }

                    val startDestination = when {
                        !authViewModel.checkSession() -> "login"
                        authViewModel.getCurrentRole() == UserRole.COACH -> "home_coach"
                        else -> "home"
                    }

                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route

                    Scaffold(
                        bottomBar = {
                            if (currentRoute in listOf("home", "home_coach", "amigos", "contact")) {
                                val esCoach = authViewModel.getCurrentRole() == UserRole.COACH
                                val rutaInicio = if (esCoach) "home_coach" else "home"

                                NavigationBar {
                                    NavigationBarItem(
                                        selected = currentRoute == "home" || currentRoute == "home_coach",
                                        onClick = {
                                            navController.navigate(rutaInicio) {
                                                popUpTo(rutaInicio) { inclusive = true }
                                            }
                                        },
                                        icon = {
                                            Icon(Icons.Default.FitnessCenter, contentDescription = "Rutinas")
                                        },
                                        label = { Text(if (esCoach) "Planes" else "Rutinas") }
                                    )
                                    if (!esCoach) {
                                        NavigationBarItem(
                                            selected = currentRoute == "amigos",
                                            onClick = {
                                                navController.navigate("amigos") {
                                                    popUpTo("home")
                                                }
                                            },
                                            icon = {
                                                Icon(Icons.Default.People, contentDescription = "Amigos")
                                            },
                                            label = { Text("Amigos") }
                                        )
                                    }
                                    NavigationBarItem(
                                        selected = currentRoute == "contact",
                                        onClick = {
                                            navController.navigate("contact") {
                                                popUpTo(rutaInicio)
                                            }
                                        },
                                        icon = {
                                            Icon(Icons.Default.SupportAgent, contentDescription = "Soporte")
                                        },
                                        label = { Text("Soporte") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            modifier = Modifier.padding(innerPadding)
                        ) {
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
                                val context = androidx.compose.ui.platform.LocalContext.current

                                fun registrarTokenFcm() {
                                    com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                                        .addOnSuccessListener { fcmToken ->
                                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                                runCatching {
                                                    this@MainActivity.apiService.registerDeviceToken(
                                                        com.upchiapas.gymflow.core.data.remote.DeviceTokenDto(fcmToken)
                                                    )
                                                }
                                            }
                                        }
                                }

                                val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                                    contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                                ) { concedido ->
                                    if (concedido) {
                                        registrarTokenFcm()
                                    }
                                }

                                LaunchedEffect(Unit) {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                        val permiso = android.Manifest.permission.POST_NOTIFICATIONS
                                        val yaTienePermiso = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            permiso
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                                        if (!yaTienePermiso) {
                                            notificationPermissionLauncher.launch(permiso)
                                        } else {
                                            registrarTokenFcm()
                                        }
                                    } else {
                                        registrarTokenFcm()
                                    }

                                    // Si el usuario abrió la app tocando la notificación push, ir directo al detalle
                                    val rutinaIdNotif = this@MainActivity.intent?.getStringExtra("rutinaId")
                                    if (!rutinaIdNotif.isNullOrBlank()) {
                                        this@MainActivity.intent?.removeExtra("rutinaId")
                                        rutinaViewModel.loadRutinas()
                                        navController.navigate("rutina_detail/$rutinaIdNotif")
                                    }
                                }

                                RutinaListScreen(
                                    viewModel = rutinaViewModel,
                                    onNavigateToDetail = { rutinaId ->
                                        navController.navigate("rutina_detail/$rutinaId")
                                    },
                                    onNavigateToForm = { rutinaId ->
                                        if (rutinaId == null) navController.navigate("rutina_form")
                                        else navController.navigate("rutina_form?rutinaId=$rutinaId")
                                    },
                                    onLogout = {
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            runCatching { this@MainActivity.apiService.unregisterDeviceToken() }
                                        }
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

                            composable("contact") {
                                ContactScreen(
                                    onNavigateBack = { navController.popBackStack() }
                                )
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