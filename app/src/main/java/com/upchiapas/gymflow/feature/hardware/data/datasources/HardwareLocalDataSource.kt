package com.upchiapas.gymflow.feature.hardware.data.datasources

import android.graphics.BitmapFactory
import com.upchiapas.gymflow.core.hardware.actuator.VibrationManager
import com.upchiapas.gymflow.core.hardware.singleresponse.CameraManager
import com.upchiapas.gymflow.core.hardware.singleresponse.ContactoRaw
import com.upchiapas.gymflow.core.hardware.singleresponse.ContactsManager
import javax.inject.Inject

class HardwareLocalDataSource @Inject constructor(
    private val vibrationManager: VibrationManager,
    private val cameraManager: CameraManager,
    private val contactsManager: ContactsManager
) {
    fun vibrar(duracionMs: Long) {
        vibrationManager.vibrar(duracionMs)
    }

    fun guardarFoto(bytes: ByteArray): String {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        return cameraManager.guardarFotoTemporal(bitmap)
    }

    fun leerContactos(): List<ContactoRaw>{
        return contactsManager.obtenerTodosLosContactos()
    }
}