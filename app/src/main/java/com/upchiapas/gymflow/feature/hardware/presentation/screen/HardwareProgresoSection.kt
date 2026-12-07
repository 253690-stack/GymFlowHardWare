package com.upchiapas.gymflow.feature.hardware.presentation.screen

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.gymflow.feature.hardware.presentation.viewmodel.HardwareViewModel
import java.io.ByteArrayOutputStream

@Composable
fun TemporizadorDescansoCard(
    viewModel: HardwareViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val opcionesTiempo = listOf(15, 30, 60, 90)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Descanso entre series (segundos):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                opcionesTiempo.forEach { segundos ->
                    FilterChip(
                        selected = state.segundosDescansoElegidos == segundos,
                        onClick = { viewModel.onSeleccionarTiempoDescanso(segundos) },
                        label = { Text("${segundos}s") },
                        enabled = !state.temporizadorActivo
                    )
                }
            }

            if (state.temporizadorActivo) {
                Button(
                    onClick = { viewModel.onCancelarDescanso() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Descansando: ${state.segundosRestantes}s (Cancelar)")
                }
            } else {
                Text(
                    text = "Marca una serie con ✓ para iniciar el descanso de ${state.segundosDescansoElegidos}s.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BotonFotoProgresoSection(
    onFotoGuardadaEnGaleria: (String) -> Unit,
    viewModel: HardwareViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var ultimaRutaRegistrada by remember { mutableStateOf<String?>(null) }

    // Cuando HardwareViewModel guarda la foto en disco, la registramos en la galería por fecha sin mostrar la URL
    LaunchedEffect(state.rutaFotoProgreso) {
        val ruta = state.rutaFotoProgreso
        if (!ruta.isNullOrBlank() && ruta != ultimaRutaRegistrada) {
            ultimaRutaRegistrada = ruta
            onFotoGuardadaEnGaleria(ruta)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
            viewModel.onFotoCapturada(stream.toByteArray())
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            val activity = context as? Activity
            val puedeVolverAPreguntar = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: false

            if (!puedeVolverAPreguntar) {
                viewModel.onAvisoPermiso("Permiso de cámara bloqueado. Actívalo en Ajustes.")
            } else {
                viewModel.onAvisoPermiso("Necesitamos la cámara para tu foto de progreso.")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                val tienePermiso = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (tienePermiso) {
                    cameraLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tomar foto de progreso")
        }

        if (ultimaRutaRegistrada != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Foto guardada en la galería de progreso de hoy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF2E7D32),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        state.mensajeAviso?.let { mensaje ->
            AssistChip(
                onClick = { viewModel.limpiarAviso() },
                label = { Text(mensaje) }
            )
        }
    }
}