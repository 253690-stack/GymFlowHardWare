package com.upchiapas.gymflow.core.hardware.singleresponse

import android.content.Context
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class ContactoRaw(
    val nombre: String,
    val telefono: String
)

@Singleton
class ContactsManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun obtenerTodosLosContactos(): List<ContactoRaw> {
        val lista = mutableListOf<ContactoRaw>()
        val telefonosVistos = mutableSetOf<String>()

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )

        cursor?.use {
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (it.moveToNext()) {
                val nombre = if (nameIdx != -1) it.getString(nameIdx) ?: "Atleta" else "Atleta"
                val numero = if (numIdx != -1) it.getString(numIdx)?.replace("\\s+".toRegex(), "") ?: "" else ""

                if (numero.isNotBlank() && telefonosVistos.add(numero)) {
                    lista.add(ContactoRaw(nombre = nombre, telefono = numero))
                }
            }
        }
        return lista
    }
}