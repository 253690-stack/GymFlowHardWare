package com.upchiapas.gymflow.feature.rutina.data.local

import android.content.Context
import com.upchiapas.gymflow.core.data.local.TokenStorage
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
    @ApplicationContext context: Context,
    private val tokenStorage: TokenStorage
) {
    private val prefs = context.getSharedPreferences("gymflow_entrenamientos_prefs", Context.MODE_PRIVATE)

    private fun prefijoUsuario(): String {
        val email = tokenStorage.getUserEmail()
        return if (email.isNotBlank()) "${email}_" else "anon_"
    }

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
        prefs.edit().putString("${prefijoUsuario()}ejercicios_$claveRutina", jsonArray.toString()).apply()
    }

    fun obtenerEjerciciosConHistorial(
        rutinaId: String,
        nombreRutinaFallback: String,
        grupoFallback: String,
        seriesFallback: Int
    ): List<EjercicioRutina> {
        val prefijo = prefijoUsuario()
        val raw = prefs.getString("${prefijo}ejercicios_$rutinaId", null)
            ?: prefs.getString("${prefijo}ejercicios_$nombreRutinaFallback", null)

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

    // --- PERSISTENCIA DE SESIÓN EN CURSO ---

    fun guardarProgresoEnCurso(
        rutinaId: String,
        ejercicios: List<EjercicioRutina>,
        ejercicioActualIndex: Int
    ) {
        val root = JSONObject().apply {
            put("ejercicioActualIndex", ejercicioActualIndex)
            val ejArray = JSONArray()
            ejercicios.forEach { ej ->
                val seriesArray = JSONArray()
                ej.seriesEjecucion.forEach { s ->
                    seriesArray.put(JSONObject().apply {
                        put("numeroSerie", s.numeroSerie)
                        put("kilosActuales", s.kilosActuales.toDouble())
                        put("repeticionesActuales", s.repeticionesActuales)
                        put("kilosPrevios", s.kilosPrevios.toDouble())
                        put("repeticionesPrevias", s.repeticionesPrevias)
                        put("completada", s.completada)
                    })
                }
                ejArray.put(JSONObject().apply {
                    put("id", ej.id)
                    put("nombre", ej.nombre)
                    put("grupoMuscular", ej.grupoMuscular)
                    put("seriesObjetivo", ej.seriesObjetivo)
                    put("kilosBase", ej.kilosBase.toDouble())
                    put("series", seriesArray)
                })
            }
            put("ejercicios", ejArray)
        }
        prefs.edit().putString("${prefijoUsuario()}borrador_sesion_$rutinaId", root.toString()).apply()
    }

    fun obtenerProgresoEnCurso(rutinaId: String): Pair<List<EjercicioRutina>, Int>? {
        val raw = prefs.getString("${prefijoUsuario()}borrador_sesion_$rutinaId", null) ?: return null
        return try {
            val root = JSONObject(raw)
            val index = root.optInt("ejercicioActualIndex", 0)
            val ejArray = root.getJSONArray("ejercicios")
            val lista = List(ejArray.length()) { i ->
                val obj = ejArray.getJSONObject(i)
                val seriesArray = obj.getJSONArray("series")
                val seriesList = List(seriesArray.length()) { j ->
                    val sObj = seriesArray.getJSONObject(j)
                    SerieEjecucion(
                        numeroSerie = sObj.getInt("numeroSerie"),
                        kilosActuales = sObj.getDouble("kilosActuales").toFloat(),
                        repeticionesActuales = sObj.getInt("repeticionesActuales"),
                        kilosPrevios = sObj.getDouble("kilosPrevios").toFloat(),
                        repeticionesPrevias = sObj.getInt("repeticionesPrevias"),
                        completada = sObj.getBoolean("completada")
                    )
                }
                EjercicioRutina(
                    id = obj.getString("id"),
                    nombre = obj.getString("nombre"),
                    grupoMuscular = obj.optString("grupoMuscular", "General"),
                    seriesObjetivo = obj.getInt("seriesObjetivo"),
                    kilosBase = obj.getDouble("kilosBase").toFloat(),
                    seriesEjecucion = seriesList
                )
            }
            lista to index
        } catch (e: Exception) {
            null
        }
    }

    fun limpiarProgresoEnCurso(rutinaId: String) {
        prefs.edit().remove("${prefijoUsuario()}borrador_sesion_$rutinaId").apply()
    }

    // --- HISTORIAL FINALIZADO ---

    fun guardarHistorialSesion(rutinaId: String, ejerciciosCompletados: List<EjercicioRutina>) {
        val prefijo = prefijoUsuario()
        val editor = prefs.edit()
        ejerciciosCompletados.forEach { ejercicio ->
            val array = JSONArray()
            ejercicio.seriesEjecucion.forEach { serie ->
                val kilosFinal = if (serie.kilosActuales > 0f) serie.kilosActuales else serie.kilosPrevios
                val repsFinal = if (serie.repeticionesActuales > 0) serie.repeticionesActuales else serie.repeticionesPrevias

                val obj = JSONObject().apply {
                    put("numeroSerie", serie.numeroSerie)
                    put("kilos", kilosFinal.toDouble())
                    put("reps", repsFinal)
                }
                array.put(obj)
            }
            editor.putString("${prefijo}historial_${rutinaId}_${ejercicio.nombre}", array.toString())
        }
        editor.apply()
    }

    private fun obtenerHistorialSeries(rutinaId: String, nombreEjercicio: String): List<SerieEjecucion> {
        val prefijo = prefijoUsuario()
        val raw = prefs.getString("${prefijo}historial_${rutinaId}_${nombreEjercicio}", null) ?: return emptyList()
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
        val prefijo = prefijoUsuario()
        prefs.edit()
            .remove("${prefijo}ejercicios_$rutinaId")
            .remove("${prefijo}borrador_sesion_$rutinaId")
            .apply()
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
        listaActual.add(0, nuevaFoto)

        val jsonArray = JSONArray()
        listaActual.forEach { foto ->
            jsonArray.put(JSONObject().apply {
                put("id", foto.id)
                put("rutaArchivo", foto.rutaArchivo)
                put("fecha", foto.fecha)
                put("rutinaNombre", foto.rutinaNombre)
            })
        }
        prefs.edit().putString("${prefijoUsuario()}fotos_progreso_galeria", jsonArray.toString()).apply()
        return nuevaFoto
    }

    fun obtenerFotosProgreso(): List<FotoProgreso> {
        val raw = prefs.getString("${prefijoUsuario()}fotos_progreso_galeria", null) ?: return emptyList()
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