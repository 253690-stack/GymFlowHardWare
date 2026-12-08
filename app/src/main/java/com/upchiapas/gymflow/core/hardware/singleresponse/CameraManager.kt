package com.upchiapas.gymflow.core.hardware.singleresponse

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun guardarFotoTemporal(bitmap: Bitmap): String {
        val archivo = File(context.cacheDir, "progreso_${System.currentTimeMillis()}.jpg")
        FileOutputStream(archivo).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return archivo.absolutePath
    }
}