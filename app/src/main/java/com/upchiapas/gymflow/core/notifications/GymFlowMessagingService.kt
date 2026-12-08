package com.upchiapas.gymflow.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.upchiapas.gymflow.MainActivity
import com.upchiapas.gymflow.R
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.remote.DeviceTokenDto
import com.upchiapas.gymflow.core.data.remote.GymApiService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GymFlowMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var apiService: GymApiService

    @Inject
    lateinit var tokenStorage: TokenStorage

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (tokenStorage.getToken() != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    apiService.registerDeviceToken(DeviceTokenDto(fcmToken = token))
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val titulo = message.notification?.title
            ?: message.data["title"]
            ?: "¡Nuevo plan de entrenamiento!"
        val cuerpo = message.notification?.body
            ?: message.data["body"]
            ?: "Tu coach te asignó una nueva rutina"
        val rutinaId = message.data["rutinaId"]

        mostrarNotificacion(titulo, cuerpo, rutinaId)
    }

    private fun mostrarNotificacion(titulo: String, cuerpo: String, rutinaId: String?) {
        val channelId = "gymflow_rutinas_channel"
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Asignación de Rutinas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones cuando un coach asigna un plan de entrenamiento"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!rutinaId.isNullOrBlank()) {
                putExtra("rutinaId", rutinaId)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}