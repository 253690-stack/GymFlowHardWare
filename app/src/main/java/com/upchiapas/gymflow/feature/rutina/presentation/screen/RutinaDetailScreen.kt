package com.upchiapas.gymflow.feature.rutina.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import com.upchiapas.gymflow.feature.hardware.presentation.screen.BotonFotoProgresoSection
import com.upchiapas.gymflow.feature.hardware.presentation.screen.TemporizadorDescansoCard
import com.upchiapas.gymflow.feature.hardware.presentation.viewmodel.HardwareViewModel
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel
import java.util.Locale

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

    // Al salir de la pantalla se cancela el temporizador, pero se conserva el progreso en curso
    DisposableEffect(Unit) {
        onDispose {
            hardwareViewModel.onCancelarDescanso()
            viewModel.guardarProgresoAlSalir()
        }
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
        },
        bottomBar = {
            if (ejercicioActual != null) {
                Surface(shadowElevation = 8.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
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
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TemporizadorDescansoCard(viewModel = hardwareViewModel)
            }

            item {
                Text(
                    text = "Ejercicios (${uiState.ejercicioActualIndex + 1}/${uiState.ejerciciosEntrenamiento.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            itemsIndexed(uiState.ejerciciosEntrenamiento, key = { _, ej -> ej.id }) { index, ejercicio ->
                val esExpandido = index == uiState.ejercicioActualIndex

                EjercicioCuadroCard(
                    ejercicio = ejercicio,
                    esExpandido = esExpandido,
                    onExpandirClick = { viewModel.seleccionarEjercicio(index) },
                    onAgregarSerieExtra = { viewModel.agregarSerieExtra(ejercicio.id) },
                    onEliminarSerie = { numSerie -> viewModel.eliminarSerie(ejercicio.id, numSerie) },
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

            item {
                Spacer(Modifier.height(4.dp))
                BotonFotoProgresoSection(
                    onFotoGuardadaEnGaleria = { ruta ->
                        viewModel.registrarFotoEnGaleria(ruta)
                    },
                    viewModel = hardwareViewModel
                )
            }
        }
    }
}

@Composable
private fun EjercicioCuadroCard(
    ejercicio: EjercicioRutina,
    esExpandido: Boolean,
    onExpandirClick: () -> Unit,
    onAgregarSerieExtra: () -> Unit,
    onEliminarSerie: (Int) -> Unit,
    onSerieValuesChanged: (Int, Float, Int) -> Unit,
    onToggleCheck: (Int) -> Unit
) {
    val diffKilos = ejercicio.progresoKilosTotal
    val completadas = ejercicio.seriesEjecucion.count { it.completada }
    val totalSeries = ejercicio.seriesEjecucion.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandirClick() },
        border = if (esExpandido) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (esExpandido)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ejercicio.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (ejercicio.todasLasSeriesCompletadas) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Completado",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "$completadas/$totalSeries series completadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (diffKilos != 0f) {
                    val subio = diffKilos > 0f
                    val textoFormateado = if (subio) {
                        String.format(Locale.US, "+%.1f kg", diffKilos)
                    } else {
                        String.format(Locale.US, "%.1f kg", diffKilos)
                    }
                    val colorBadge = if (subio) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

                    Surface(
                        color = colorBadge.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = textoFormateado,
                            color = colorBadge,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }

                Icon(
                    imageVector = if (esExpandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (esExpandido) "Minimizar" else "Expandir"
                )
            }

            if (esExpandido) {
                HorizontalDivider()

                ejercicio.seriesEjecucion.forEach { serie ->
                    SerieFilaHorizontal(
                        serie = serie,
                        puedeEliminar = ejercicio.seriesEjecucion.size > 1,
                        onValuesChanged = { k, r -> onSerieValuesChanged(serie.numeroSerie, k, r) },
                        onToggleCheck = { onToggleCheck(serie.numeroSerie) },
                        onDeleteSerie = { onEliminarSerie(serie.numeroSerie) }
                    )
                }

                TextButton(
                    onClick = onAgregarSerieExtra,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Añadir serie")
                }
            }
        }
    }
}

@Composable
private fun SerieFilaHorizontal(
    serie: SerieEjecucion,
    puedeEliminar: Boolean,
    onValuesChanged: (Float, Int) -> Unit,
    onToggleCheck: () -> Unit,
    onDeleteSerie: () -> Unit
) {
    var kilosInput by remember(serie.numeroSerie, serie.kilosActuales) {
        mutableStateOf(if (serie.kilosActuales > 0f) serie.kilosActuales.toString() else "")
    }
    var repsInput by remember(serie.numeroSerie, serie.repeticionesActuales) {
        mutableStateOf(if (serie.repeticionesActuales > 0) serie.repeticionesActuales.toString() else "")
    }

    val placeholderKilos = if (serie.kilosPrevios > 0f) "${serie.kilosPrevios}" else "0"
    val placeholderReps = if (serie.repeticionesPrevias > 0) "${serie.repeticionesPrevias}" else "0"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "S${serie.numeroSerie}",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(26.dp)
        )

        OutlinedTextField(
            value = kilosInput,
            onValueChange = { nuevo ->
                kilosInput = nuevo
                onValuesChanged(
                    nuevo.trim().replace(",", ".").toFloatOrNull() ?: 0f,
                    repsInput.trim().toIntOrNull() ?: 0
                )
            },
            label = { Text("Kg") },
            placeholder = {
                Text(
                    text = placeholderKilos,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            enabled = !serie.completada,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
        )

        OutlinedTextField(
            value = repsInput,
            onValueChange = { nuevo ->
                repsInput = nuevo
                onValuesChanged(
                    kilosInput.trim().replace(",", ".").toFloatOrNull() ?: 0f,
                    nuevo.trim().toIntOrNull() ?: 0
                )
            },
            label = { Text("Reps") },
            placeholder = {
                Text(
                    text = placeholderReps,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            enabled = !serie.completada,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )

        // Palomita para completar serie
        FilledIconToggleButton(
            checked = serie.completada,
            onCheckedChange = { onToggleCheck() }
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Completar serie ${serie.numeroSerie}"
            )
        }

        // Botón para eliminar la serie al lado de la palomita
        IconButton(
            onClick = onDeleteSerie,
            enabled = puedeEliminar && !serie.completada,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Eliminar serie ${serie.numeroSerie}",
                tint = if (puedeEliminar && !serie.completada)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        }
    }
}