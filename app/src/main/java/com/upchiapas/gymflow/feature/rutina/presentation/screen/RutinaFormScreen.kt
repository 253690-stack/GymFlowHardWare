package com.upchiapas.gymflow.feature.rutina.presentation.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutinaFormScreen(
    viewModel: RutinaViewModel,
    rutinaId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rutinaExistente = remember(rutinaId, uiState.rutinas) {
        uiState.rutinas.find { it.id == rutinaId }
    }

    var nombreRutina by remember(rutinaExistente) { mutableStateOf(rutinaExistente?.nombre ?: "") }
    var activa by remember(rutinaExistente) { mutableStateOf(rutinaExistente?.activa ?: true) }

    val ejercicios = remember(rutinaExistente) {
        mutableStateListOf<EjercicioRutina>().apply {
            if (rutinaExistente != null) {
                addAll(viewModel.obtenerEjerciciosGuardados(rutinaExistente))
            }
        }
    }

    // Campos del atleta (sin grupo muscular)
    var nombreEjercicio by remember { mutableStateOf("") }
    var seriesText by remember { mutableStateOf("") }
    var kilosText by remember { mutableStateOf("") }
    var errorValidacion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.operacionExitosa) {
        if (uiState.operacionExitosa) {
            viewModel.resetOperacion()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (rutinaExistente == null) "Nueva Rutina" else "Editar Rutina") },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = nombreRutina,
                    onValueChange = { nombreRutina = it },
                    label = { Text("Nombre de la rutina (ej. Día 1 - Empuje)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rutina activa", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = activa, onCheckedChange = { activa = it })
                }
            }

            // Sección de agregar ejercicio: tono gris más claro
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Agregar ejercicio a la rutina",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = nombreEjercicio,
                            onValueChange = { nombreEjercicio = it },
                            label = { Text("Nombre del ejercicio (ej. Press Inclinado)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = seriesText,
                                onValueChange = { seriesText = it },
                                label = { Text("Series") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = kilosText,
                                onValueChange = { kilosText = it },
                                label = { Text("Kilos (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val nombreLimpio = nombreEjercicio.trim()
                                val seriesNum = seriesText.trim().toIntOrNull() ?: 0
                                val kilosNum = kilosText.trim().replace(",", ".").toFloatOrNull() ?: 0f

                                if (nombreLimpio.isBlank() || seriesNum <= 0) {
                                    errorValidacion = "Ingresa el nombre del ejercicio y al menos 1 serie."
                                    return@OutlinedButton
                                }

                                errorValidacion = null
                                ejercicios.add(
                                    EjercicioRutina(
                                        nombre = nombreLimpio,
                                        grupoMuscular = "General",
                                        seriesObjetivo = seriesNum,
                                        kilosBase = kilosNum
                                    )
                                )
                                nombreEjercicio = ""
                                seriesText = ""
                                kilosText = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Añadir ejercicio a la lista")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Ejercicios incluidos (${ejercicios.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Tarjetas de ejercicios incluidos: tono gris más oscuro
            items(ejercicios, key = { it.id }) { ejercicio ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ejercicio.nombre, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${ejercicio.seriesObjetivo} series • ${ejercicio.kilosBase} kg",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { ejercicios.remove(ejercicio) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Quitar ejercicio",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            errorValidacion?.let { msg ->
                item {
                    Text(text = msg, color = MaterialTheme.colorScheme.error)
                }
            }

            item {
                Button(
                    onClick = {
                        val nombreRutinaLimpio = nombreRutina.trim()
                        if (nombreRutinaLimpio.isBlank()) {
                            errorValidacion = "Ingresa un nombre para la rutina."
                            return@Button
                        }
                        if (ejercicios.isEmpty()) {
                            errorValidacion = "Agrega al menos un ejercicio antes de guardar."
                            return@Button
                        }

                        val totalSeries = ejercicios.sumOf { it.seriesObjetivo }

                        val rutinaPayload = Rutina(
                            id = rutinaExistente?.id ?: "",
                            nombre = nombreRutinaLimpio,
                            grupoMuscular = rutinaExistente?.grupoMuscular ?: "General",
                            series = totalSeries,
                            repeticiones = rutinaExistente?.repeticiones ?: 0,
                            activa = activa,
                            fechaCreacion = rutinaExistente?.fechaCreacion ?: LocalDate.now().toString()
                        )

                        if (rutinaExistente == null) {
                            viewModel.createRutinaConEjercicios(rutinaPayload, ejercicios.toList())
                        } else {
                            viewModel.updateRutinaConEjercicios(rutinaPayload, ejercicios.toList())
                        }
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (rutinaExistente == null) "Guardar Rutina" else "Actualizar Rutina")
                }
            }
        }
    }
}