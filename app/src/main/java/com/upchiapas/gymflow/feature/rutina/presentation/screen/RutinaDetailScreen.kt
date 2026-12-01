package com.upchiapas.gymflow.feature.rutina.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.gymflow.feature.hardware.presentation.screen.HardwareProgresoSection
import com.upchiapas.gymflow.feature.hardware.presentation.viewmodel.HardwareViewModel
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutinaDetailScreen(
    rutinaId: String,
    viewModel: RutinaViewModel,
    onNavigateBack: () -> Unit,
    hardwareViewModel: HardwareViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(rutinaId) {
        viewModel.iniciarSesionEntrenamiento(rutinaId)
    }

    LaunchedEffect(uiState.operacionExitosa) {
        if (uiState.operacionExitosa) {
            viewModel.resetOperacion()
            onNavigateBack()
        }
    }

    val rutina = uiState.rutinaActivaDetalle
    val ejercicioActual = uiState.ejercicioActual

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(rutina?.nombre ?: "Entrenamiento") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Herramientas de hardware: Temporizador automático + Cámara de progreso
            item {
                HardwareProgresoSection(viewModel = hardwareViewModel)
            }

            item {
                Text(
                    text = "Ejercicios de la rutina (${uiState.ejercicioActualIndex + 1}/${uiState.ejerciciosEntrenamiento.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Cuadros individuales por cada ejercicio
            itemsIndexed(uiState.ejerciciosEntrenamiento, key = { _, ej -> ej.id }) { index, ejercicio ->
                val esEjercicioEnTurno = index == uiState.ejercicioActualIndex

                EjercicioCuadroCard(
                    ejercicio = ejercicio,
                    esEnTurno = esEjercicioEnTurno,
                    onSerieValuesChanged = { numSerie, kilos, reps ->
                        viewModel.actualizarSerie(ejercicio.id, numSerie, kilos, reps)
                    },
                    onToggleCheck = { numSerie ->
                        val seCompleto = viewModel.toggleSerieCompletada(ejercicio.id, numSerie)
                        if (seCompleto) {
                            hardwareViewModel.onIniciarDescanso()
                        }
                    }
                )
            }

            // Botón dinámico: "Siguiente ejercicio" o "Terminar entrenamiento"
            if (ejercicioActual != null) {
                item {
                    val listoParaAvanzar = ejercicioActual.todasLasSeriesCompletadas

                    if (!uiState.esUltimoEjercicio) {
                        Button(
                            onClick = { viewModel.avanzarSiguienteEjercicio() },
                            enabled = listoParaAvanzar,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Siguiente ejercicio")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.terminarEntrenamiento() },
                            enabled = listoParaAvanzar && !uiState.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Terminar entrenamiento")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EjercicioCuadroCard(
    ejercicio: EjercicioRutina,
    esEnTurno: Boolean,
    onSerieValuesChanged: (Int, Float, Int) -> Unit,
    onToggleCheck: (Int) -> Unit
) {
    val primeraSerieConPrevio = ejercicio.seriesEjecucion.firstOrNull { it.kilosPrevios > 0f || it.repeticionesPrevias > 0 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = if (esEnTurno) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (esEnTurno)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Encabezado del cuadro de ejercicio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ejercicio.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Grupo: ${ejercicio.grupoMuscular}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Insignias de progreso respecto a la sesión previa
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (ejercicio.progresoKilos > 0f) {
                        AssistChip(
                            onClick = {},
                            label = { Text("+${ejercicio.progresoKilos} kg", color = Color(0xFF2E7D32)) }
                        )
                    }
                    if (ejercicio.progresoReps > 0) {
                        AssistChip(
                            onClick = {},
                            label = { Text("+${ejercicio.progresoReps} reps", color = Color(0xFF2E7D32)) }
                        )
                    }
                }
            }

            // Resumen de marca previa
            if (primeraSerieConPrevio != null) {
                Text(
                    text = "Sesión previa: ${primeraSerieConPrevio.kilosPrevios} kg x ${primeraSerieConPrevio.repeticionesPrevias} reps",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Peso base: ${ejercicio.kilosBase} kg • ${ejercicio.seriesObjetivo} series",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            // Lista horizontal por serie
            ejercicio.seriesEjecucion.forEach { serie ->
                SerieFilaHorizontal(
                    serie = serie,
                    habilitado = esEnTurno,
                    onValuesChanged = { k, r -> onSerieValuesChanged(serie.numeroSerie, k, r) },
                    onToggleCheck = { onToggleCheck(serie.numeroSerie) }
                )
            }
        }
    }
}

@Composable
private fun SerieFilaHorizontal(
    serie: SerieEjecucion,
    habilitado: Boolean,
    onValuesChanged: (Float, Int) -> Unit,
    onToggleCheck: () -> Unit
) {
    var kilosInput by remember(serie.numeroSerie, serie.kilosActuales) {
        mutableStateOf(if (serie.kilosActuales > 0f) serie.kilosActuales.toString() else "")
    }
    var repsInput by remember(serie.numeroSerie, serie.repeticionesActuales) {
        mutableStateOf(if (serie.repeticionesActuales > 0) serie.repeticionesActuales.toString() else "")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "S${serie.numeroSerie}",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp)
        )

        OutlinedTextField(
            value = kilosInput,
            onValueChange = { nuevo ->
                kilosInput = nuevo
                onValuesChanged(nuevo.toFloatOrNull() ?: 0f, repsInput.toIntOrNull() ?: 0)
            },
            label = { Text("Kg") },
            enabled = habilitado && !serie.completada,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
        )

        OutlinedTextField(
            value = repsInput,
            onValueChange = { nuevo ->
                repsInput = nuevo
                onValuesChanged(kilosInput.toFloatOrNull() ?: 0f, nuevo.toIntOrNull() ?: 0)
            },
            label = { Text("Reps") },
            enabled = habilitado && !serie.completada,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )

        // Botón de palomita que marca la serie y dispara el temporizador
        FilledIconToggleButton(
            checked = serie.completada,
            onCheckedChange = { onToggleCheck() },
            enabled = habilitado
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Completar serie ${serie.numeroSerie}"
            )
        }
    }
}