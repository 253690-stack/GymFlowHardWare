package com.upchiapas.gymflow.feature.rutina.presentation.screen

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.gymflow.feature.rutina.domain.model.FotoProgreso
import com.upchiapas.gymflow.feature.rutina.domain.model.Rutina
import com.upchiapas.gymflow.feature.rutina.presentation.viewmodel.RutinaViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutinaListScreen(
    viewModel: RutinaViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToForm: (String?) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var rutinaAEliminar by remember { mutableStateOf<Rutina?>(null) }
    var tabSeleccionada by remember { mutableIntStateOf(0) } // 0 = Rutinas, 1 = Fotos de Progreso

    LaunchedEffect(Unit) {
        viewModel.cargarFotosProgreso()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Rutinas") },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                }
            )
        },
        floatingActionButton = {
            if (tabSeleccionada == 0) {
                FloatingActionButton(onClick = { onNavigateToForm(null) }) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Rutina")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Selector interno entre Rutinas y Galería de Fotos de Progreso
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = tabSeleccionada == 0,
                    onClick = { tabSeleccionada = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Rutinas (${uiState.rutinas.size})")
                }
                SegmentedButton(
                    selected = tabSeleccionada == 1,
                    onClick = {
                        viewModel.cargarFotosProgreso()
                        tabSeleccionada = 1
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Fotos (${uiState.fotosProgreso.size})")
                }
            }

            if (tabSeleccionada == 0) {
                // --- VISTA 1: LISTA DE RUTINAS ---
                Box(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    } else if (uiState.rutinas.isEmpty()) {
                        Text("No tienes rutinas registradas.", modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.rutinas, key = { it.id }) { rutina ->
                                val cantidadEjercicios = remember(rutina) {
                                    viewModel.obtenerEjerciciosGuardados(rutina).size
                                }
                                RutinaCard(
                                    rutina = rutina,
                                    cantidadEjercicios = cantidadEjercicios,
                                    onOpenDetail = { onNavigateToDetail(rutina.id) },
                                    onToggleActiva = { nuevoEstado ->
                                        viewModel.updateRutina(rutina.copy(activa = nuevoEstado))
                                    },
                                    onEdit = { onNavigateToForm(rutina.id) },
                                    onDelete = { rutinaAEliminar = rutina }
                                )
                            }
                        }
                    }

                    uiState.errorMessage?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        )
                    }
                }
            } else {
                // --- VISTA 2: GALERÍA DE FOTOS ORDENADA POR FECHA ---
                GaleriaFotosProgresoView(fotos = uiState.fotosProgreso)
            }
        }
    }

    rutinaAEliminar?.let { rutina ->
        AlertDialog(
            onDismissRequest = { rutinaAEliminar = null },
            title = { Text("Eliminar Rutina") },
            text = { Text("¿Estás seguro de eliminar '${rutina.nombre}'?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteRutina(rutina.id)
                    rutinaAEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { rutinaAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun GaleriaFotosProgresoView(fotos: List<FotoProgreso>) {
    if (fotos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Aún no tienes fotos de progreso.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Toma una al final de tu rutina para ver tu avance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val fotosPorFecha = remember(fotos) {
        fotos.groupBy { it.fecha }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        fotosPorFecha.forEach { (fecha, listaDelDia) ->
            item(key = "header_$fecha") {
                Text(
                    text = fecha, // Ej. 11/07/2026
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(listaDelDia, key = { it.id }) { foto ->
                FotoProgresoCard(foto = foto)
            }
        }
    }
}

@Composable
private fun FotoProgresoCard(foto: FotoProgreso) {
    val imageBitmap = remember(foto.rutaArchivo) {
        val archivo = File(foto.rutaArchivo)
        if (archivo.exists()) {
            BitmapFactory.decodeFile(archivo.absolutePath)?.asImageBitmap()
        } else null
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${foto.rutinaNombre} • ${foto.fecha}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Progreso ${foto.fecha}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Imagen temporal no disponible en este dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun RutinaCard(
    rutina: Rutina,
    cantidadEjercicios: Int,
    onOpenDetail: () -> Unit,
    onToggleActiva: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rutina.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "$cantidadEjercicios ejercicio(s) • ${rutina.series} series totales",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (rutina.activa) "Estado: Activa" else "Estado: Inactiva",
                    color = if (rutina.activa) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = rutina.activa,
                    onCheckedChange = onToggleActiva
                )
            }
        }
    }
}