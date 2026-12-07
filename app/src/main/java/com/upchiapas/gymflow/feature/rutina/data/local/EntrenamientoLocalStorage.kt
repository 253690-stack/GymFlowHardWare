package com.upchiapas.gymflow.feature.rutina.data.local

import android.content.Context
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.FotoProgreso
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntrenamientoLocalStorage @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("gymflow_entrenamientos_prefs", Context.MODE_PRIVATE)

    fun guardarEjerciciosDeRutina(claveRutina: String, ejercicios: List<EjercicioRutina>) {
        val jsonArray = JSONArray()
        ejercicios.forEach { ej ->
            val obj = JSONObject().apply {
                put("id", ej.id)
                put("nombre", ej.nombre)
                put("grupoMuscular", ej.grupoMuscular)
                put("seriesObjetivo", ej.seriesObjetivo)
                put("kilosBase", ej.kilosBase.toDouble())
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("ejercicios_$claveRutina", jsonArray.toString()).apply()
    }

    fun obtenerEjerciciosConHistorial(
        rutinaId: String,
        nombreRutinaFallback: String,
        grupoFallback: String,
        seriesFallback: Int
    ): List<EjercicioRutina> {
        val raw = prefs.getString("ejercicios_$rutinaId", null)
            ?: prefs.getString("ejercicios_$nombreRutinaFallback", null)

        val baseEjercicios = if (!raw.isNullOrBlank()) {
            val array = JSONArray(raw)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                EjercicioRutina(
                    id = obj.getString("id"),
                    nombre = obj.getString("nombre"),
                    grupoMuscular = obj.optString("grupoMuscular", "General"),
                    seriesObjetivo = obj.getInt("seriesObjetivo"),
                    kilosBase = obj.getDouble("kilosBase").toFloat()
                )
            }
        } else {
            listOf(
                EjercicioRutina(
                    id = "base_$rutinaId",
                    nombre = nombreRutinaFallback,
                    grupoMuscular = grupoFallback,
                    seriesObjetivo = seriesFallback.coerceAtLeast(1),
                    kilosBase = 0f
                )
            )
        }

        return baseEjercicios.map { ejercicio ->
            val historialPrevio = obtenerHistorialSeries(rutinaId, ejercicio.nombre)
            val seriesArmadas = (1..ejercicio.seriesObjetivo).map { numSerie ->
                val previo = historialPrevio.find { it.numeroSerie == numSerie }
                val kilosReferencia = previo?.kilosPrevios?.takeIf { it > 0f } ?: ejercicio.kilosBase
                val repsReferencia = previo?.repeticionesPrevias ?: 0

                // kilosActuales y repeticionesActuales inician en 0 para que el campo quede limpio
                // y muestre kilosPrevios / repeticionesPrevias como placeholder de fondo
                SerieEjecucion(
                    numeroSerie = numSerie,
                    kilosActuales = 0f,
                    repeticionesActuales = 0,
                    kilosPrevios = kilosReferencia,
                    repeticionesPrevias = repsReferencia,
                    completada = false
                )
            }
            ejercicio.copy(seriesEjecucion = seriesArmadas)
        }
    }

    fun guardarHistorialSesion(rutinaId: String, ejerciciosCompletados: List<EjercicioRutina>) {
        val editor = prefs.edit()
        ejerciciosCompletados.forEach { ejercicio ->
            val array = JSONArray()
            ejercicio.seriesEjecucion.forEach { serie ->
                // Si el usuario dejó el campo vacío pero tenía referencia previa, conservamos la referencia
                val kilosFinal = if (serie.kilosActuales > 0f) serie.kilosActuales else serie.kilosPrevios
                val repsFinal = if (serie.repeticionesActuales > 0) serie.repeticionesActuales else serie.repeticionesPrevias

                val obj = JSONObject().apply {
                    put("numeroSerie", serie.numeroSerie)
                    put("kilos", kilosFinal.toDouble())
                    put("reps", repsFinal)
                }
                array.put(obj)
            }
            editor.putString("historial_${rutinaId}_${ejercicio.nombre}", array.toString())
        }
        editor.apply()
    }

    private fun obtenerHistorialSeries(rutinaId: String, nombreEjercicio: String): List<SerieEjecucion> {
        val raw = prefs.getString("historial_${rutinaId}_${nombreEjercicio}", null) ?: return emptyList()
        val array = JSONArray(raw)
        return List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            SerieEjecucion(
                numeroSerie = obj.getInt("numeroSerie"),
                kilosActuales = 0f,
                kilosPrevios = obj.getDouble("kilos").toFloat(),
                repeticionesPrevias = obj.getInt("reps")
            )
        }
    }

    fun eliminarDatosDeRutina(rutinaId: String) {
        prefs.edit().remove("ejercicios_$rutinaId").apply()
    }

    // --- GALERÍA DE FOTOS DE PROGRESO POR FECHA ---

    fun guardarFotoProgreso(rutaArchivo: String, rutinaNombre: String): FotoProgreso {
        val fechaHoy = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val nuevaFoto = FotoProgreso(
            rutaArchivo = rutaArchivo,
            fecha = fechaHoy,
            rutinaNombre = rutinaNombre.ifBlank { "Entrenamiento" }
        )
        val listaActual = obtenerFotosProgreso().toMutableList()
        listaActual.add(0, nuevaFoto) // Más reciente primero

        val jsonArray = JSONArray()
        listaActual.forEach { foto ->
            jsonArray.put(JSONObject().apply {
                put("id", foto.id)
                put("rutaArchivo", foto.rutaArchivo)
                put("fecha", foto.fecha)
                put("rutinaNombre", foto.rutinaNombre)
            })
        }
        prefs.edit().putString("fotos_progreso_galeria", jsonArray.toString()).apply()
        return nuevaFoto
    }

    fun obtenerFotosProgreso(): List<FotoProgreso> {
        val raw = prefs.getString("fotos_progreso_galeria", null) ?: return emptyList()
        val array = JSONArray(raw)
        return List(array.length()) { i ->
            val obj = array.getJSONObject(i)
            FotoProgreso(
                id = obj.getString("id"),
                rutaArchivo = obj.getString("rutaArchivo"),
                fecha = obj.getString("fecha"),
                rutinaNombre = obj.optString("rutinaNombre", "Entrenamiento")
            )
        }
    }
}