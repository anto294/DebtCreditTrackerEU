package com.drsprojects.monitoraggiocreditidebiti.notifiche

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.drsprojects.monitoraggiocreditidebiti.MainActivity
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.TipoPosizione
import com.drsprojects.monitoraggiocreditidebiti.domain.Avviso
import com.drsprojects.monitoraggiocreditidebiti.ui.Formato

object Notifiche {

    private const val CANALE = "scadenze"

    fun permesso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun identificativo(posizioneId: Long, numeroRata: Int): Int = "$posizioneId-$numeroRata".hashCode()

    @SuppressLint("MissingPermission")
    fun mostra(context: Context, avviso: Avviso) {
        if (!permesso(context)) return
        creaCanale(context)
        val p = avviso.posizione
        val debito = p.tipo == TipoPosizione.DEBITO
        val numero = avviso.rata.numero
        val giorni = avviso.giorniMancanti
        val testo = when {
            giorni == 0 -> context.getString(R.string.scade_oggi, numero)
            giorni > 0 -> context.resources.getQuantityString(R.plurals.scade_tra, giorni, giorni, numero)
            else -> context.getString(R.string.scaduta_il, numero, Formato.data(avviso.rata.scadenza))
        }
        val id = identificativo(p.id, avviso.rata.numero)
        val apri = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val salda = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, SegnaPagataReceiver::class.java)
                .putExtra(SegnaPagataReceiver.POSIZIONE, p.id)
                .putExtra(SegnaPagataReceiver.RATA, avviso.rata.numero),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notifica = NotificationCompat.Builder(context, CANALE)
            .setSmallIcon(R.drawable.ic_notifica)
            .setContentTitle("${p.nome}: ${Formato.euro(avviso.rata.importo)}")
            .setContentText(testo)
            .setContentIntent(apri)
            // Sulla schermata di blocco non compaiono nomi né importi.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .addAction(0, context.getString(if (debito) R.string.segna_pagata else R.string.segna_incassata), salda)
            .build()
        NotificationManagerCompat.from(context).notify(id, notifica)
    }

    private fun creaCanale(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CANALE,
                    context.getString(R.string.canale_scadenze),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
    }
}
