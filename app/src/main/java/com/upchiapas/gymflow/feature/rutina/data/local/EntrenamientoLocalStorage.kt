package com.upchiapas.gymflow.feature.rutina.data.local

import android.content.Context
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.feature.rutina.domain.model.EjercicioRutina
import com.upchiapas.gymflow.feature.rutina.domain.model.SerieEjecucion
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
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
                    grupoMuscular = obj.getString("grupoMuscular"),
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
                val kilosIniciales = previo?.kilosPrevios?.takeIf { it > 0f } ?: ejercicio.kilosBase
                val repsIniciales = previo?.repeticionesPrevias ?: 0

                SerieEjecucion(
                    numeroSerie = numSerie,
                    kilosActuales = kilosIniciales,
                    repeticionesActuales = repsIniciales,
                    kilosPrevios = previo?.kilosPrevios ?: 0f,
                    repeticionesPrevias = previo?.repeticionesPrevias ?: 0,
                    completada = false
                )
            }
            ejercicio.copy(seriesEjecucion = seriesArmadas)
        }
    }

    fun guardarHistorialSesion(rutinaId: String, ejerciciosCompletados: List<EjercicioRutina>) {
        val prefijo = prefijoUsuario()
        val editor = prefs.edit()
        ejerciciosCompletados.forEach { ejercicio ->
            val array = JSONArray()
            ejercicio.seriesEjecucion.forEach { serie ->
                val obj = JSONObject().apply {
                    put("numeroSerie", serie.numeroSerie)
                    put("kilos", serie.kilosActuales.toDouble())
                    put("reps", serie.repeticionesActuales)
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
        prefs.edit().remove("${prefijoUsuario()}ejercicios_$rutinaId").apply()
    }
}