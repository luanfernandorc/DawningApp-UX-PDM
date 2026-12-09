package com.example.dawningapp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.dawningapp.data.Atividade
import com.example.dawningapp.data.DawningDatabase
import com.example.dawningapp.data.Evento
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PreferenciasDawning {
    private const val ARQUIVO = "preferencias_dawning"
    const val NOTIFICAR_ROTINA = "notificar_rotina"
    const val NOTIFICAR_EVENTOS = "notificar_eventos"
    const val SOM_NOTIFICACOES = "som_notificacoes"
    const val NOTIFICAR_ATRASADAS = "notificar_atrasadas"

    fun ativado(context: Context, chave: String, padrao: Boolean = true): Boolean =
        context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE).getBoolean(chave, padrao)

    fun salvar(context: Context, chave: String, valor: Boolean) {
        context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)
            .edit().putBoolean(chave, valor).apply()
    }
}

object NotificacoesDawning {
    private const val CANAL_COM_SOM = "dawning_lembretes_som"
    private const val CANAL_SEM_SOM = "dawning_lembretes_silencioso"
    private const val EXTRA_TIPO = "tipo"
    private const val EXTRA_ID = "registro_id"
    private const val EXTRA_TITULO = "titulo"
    private const val EXTRA_TEXTO = "texto"
    private val formatoDataHora = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun atualizarAgendamentos(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val banco = DawningDatabase.getDatabase(context)
            val atividades = banco.atividadeDao().listarTodas()
            val eventos = banco.eventoDao().listarTodos()
            withContext(Dispatchers.Main) {
                cancelarAgendamentosConhecidos(context, atividades, eventos)
                if (PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_ROTINA)) {
                    atividades.filter { it.ativa }.forEach { runCatching { agendarProximaAtividade(context, it) } }
                }
                if (PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_EVENTOS)) {
                    eventos.filter { it.lembreteMinutosAntes != null }
                        .forEach { agendarEvento(context, it) }
                }
            }
        }
    }

    private fun cancelarAgendamentosConhecidos(context: Context, atividades: List<Atividade>, eventos: List<Evento>) {
        atividades.forEach { atividade ->
            cancelar(context, "atividade", atividade.id)
            cancelar(context, "atividade_antes", atividade.id)
            cancelar(context, "atividade_atraso", atividade.id)
        }
        eventos.forEach { evento -> cancelar(context, "evento", evento.id) }
    }

    private fun cancelar(context: Context, tipo: String, id: Int) {
        val intent = Intent(context, ReceptorNotificacao::class.java).apply {
            putExtra(EXTRA_TIPO, tipo)
            putExtra(EXTRA_ID, id)
        }
        val pending = PendingIntent.getBroadcast(
            context, codigoPedido(tipo, id), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
    }

    private fun codigoPedido(tipo: String, id: Int): Int =
        when (tipo) {
            "atividade" -> 100000
            "evento" -> 200000
            "atividade_antes" -> 500000
            else -> 600000
        } + id

    private fun criarPendingIntent(context: Context, tipo: String, id: Int, titulo: String, texto: String): PendingIntent {
        val intent = Intent(context, ReceptorNotificacao::class.java).apply {
            putExtra(EXTRA_TIPO, tipo)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITULO, titulo)
            putExtra(EXTRA_TEXTO, texto)
        }
        return PendingIntent.getBroadcast(
            context, codigoPedido(tipo, id), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private const val ATRASO_MINUTOS = 30

    /** Próximo disparo (ms) da atividade, somando [deslocamentoMs] ao horário da ocorrência. */
    private fun proximoDisparo(atividade: Atividade, deslocamentoMs: Long): Long? {
        val partes = atividade.horario.split(":")
        val hora = partes.getOrNull(0)?.toIntOrNull() ?: return null
        val minuto = partes.getOrNull(1)?.toIntOrNull() ?: return null
        val agora = System.currentTimeMillis()
        val c = Calendar.getInstance()
        for (dia in 0..62) {
            c.timeInMillis = agora
            c.add(Calendar.DAY_OF_YEAR, dia)
            if (!atividade.ocorreEm(c)) continue
            c.set(Calendar.HOUR_OF_DAY, hora)
            c.set(Calendar.MINUTE, minuto)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            val t = c.timeInMillis + deslocamentoMs
            if (t > agora) return t
        }
        return null
    }

    private fun agendarAlarme(context: Context, tipo: String, id: Int, quando: Long?, titulo: String, texto: String) {
        if (quando == null) return
        val pending = criarPendingIntent(context, tipo, id, titulo, texto)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pending)
    }

    private fun agendarProximaAtividade(context: Context, atividade: Atividade) {
        // Horário da atividade
        agendarAlarme(
            context, "atividade", atividade.id, proximoDisparo(atividade, 0L),
            "Hora da sua rotina", "Está na hora de: ${atividade.nome}"
        )
        // RF29 - lembrete antecipado
        atividade.lembreteMinutosAntes?.let { min ->
            agendarAlarme(
                context, "atividade_antes", atividade.id, proximoDisparo(atividade, -min * 60_000L),
                "", ""
            )
        }
        // RF32 - alerta de atividade atrasada
        if (PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_ATRASADAS)) {
            agendarAlarme(
                context, "atividade_atraso", atividade.id, proximoDisparo(atividade, ATRASO_MINUTOS * 60_000L),
                "", ""
            )
        }
    }

    private fun agendarEvento(context: Context, evento: Evento) {
        val minutos = evento.lembreteMinutosAntes ?: return
        val dataHora = try {
            formatoDataHora.parse("${evento.data} ${evento.horario}")?.time
        } catch (_: Exception) { null } ?: return
        val horarioAlerta = dataHora - minutos * 60_000L
        if (horarioAlerta <= System.currentTimeMillis()) return

        val pending = criarPendingIntent(
            context, "evento", evento.id, "Lembrete: ${evento.titulo}",
            if (minutos == 0) "Seu compromisso começa agora." else "Seu compromisso começa em $minutos minuto(s)."
        )
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, horarioAlerta, pending)
    }

    fun criarCanais(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val som = NotificationChannel(CANAL_COM_SOM, "Lembretes do Dawning", NotificationManager.IMPORTANCE_DEFAULT)
            som.description = "Avisos de atividades e compromissos"
            val silencioso = NotificationChannel(CANAL_SEM_SOM, "Lembretes silenciosos", NotificationManager.IMPORTANCE_DEFAULT)
            silencioso.description = "Avisos sem som"
            silencioso.setSound(null, null)
            manager.createNotificationChannel(som)
            manager.createNotificationChannel(silencioso)
        }
    }

    fun exibir(context: Context, titulo: String, texto: String, id: Int) {
        criarCanais(context)
        val canal = if (PreferenciasDawning.ativado(context, PreferenciasDawning.SOM_NOTIFICACOES)) CANAL_COM_SOM else CANAL_SEM_SOM
        val abrirApp = Intent(context, MainActivity::class.java)
        val abrirAppPendente = PendingIntent.getActivity(
            context,
            id,
            abrirApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacao = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(abrirAppPendente)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notificacao)
        } catch (_: SecurityException) { }
    }

    fun agendarNovamenteAtividade(context: Context, atividade: Atividade) {
        if (PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_ROTINA) && atividade.ativa) {
            agendarProximaAtividade(context, atividade)
        }
    }

    fun lembretesAtivos(context: Context): Boolean =
        PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_ROTINA) ||
            PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_EVENTOS)
}

class ReceptorNotificacao : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tipo = intent.getStringExtra("tipo") ?: return
        val id = intent.getIntExtra("registro_id", -1)
        if (id < 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val banco = DawningDatabase.getDatabase(context)
                if (tipo.startsWith("atividade")) {
                    val atividade = banco.atividadeDao().buscarPorId(id)
                    if (atividade != null && atividade.ativa && PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_ROTINA)) {
                        when (tipo) {
                            "atividade" ->
                                NotificacoesDawning.exibir(context, "Hora da sua rotina", "Está na hora de: ${atividade.nome}", id + 300000)
                            "atividade_antes" -> {
                                val min = atividade.lembreteMinutosAntes ?: 0
                                NotificacoesDawning.exibir(
                                    context, "Em breve: ${atividade.nome}",
                                    "Começa em $min minuto(s), às ${atividade.horario}.", id + 800000
                                )
                            }
                            "atividade_atraso" -> {
                                val hoje = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                                val concluida = banco.conclusaoAtividadeDao().buscar(id, hoje)?.concluida == true
                                val adiada = banco.adiamentoAtividadeDao().listarTodos()
                                    .any { it.atividadeId == id && it.dataOriginal == hoje }
                                if (!concluida && !adiada) {
                                    NotificacoesDawning.exibir(
                                        context, "Atividade atrasada",
                                        "\"${atividade.nome}\" estava marcada para ${atividade.horario} e ainda não foi concluída.",
                                        id + 900000
                                    )
                                }
                            }
                        }
                        NotificacoesDawning.agendarNovamenteAtividade(context, atividade)
                    }
                } else if (tipo == "evento" && PreferenciasDawning.ativado(context, PreferenciasDawning.NOTIFICAR_EVENTOS)) {
                    val evento: Evento? = banco.eventoDao().buscarPorId(id)
                    if (evento != null) {
                        val minutos = evento.lembreteMinutosAntes ?: 0
                        val texto = if (minutos == 0) "Seu compromisso começa agora." else "Seu compromisso começa em $minutos minuto(s)."
                        NotificacoesDawning.exibir(context, "Lembrete: ${evento.titulo}", texto, id + 400000)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReceptorInicializacao : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificacoesDawning.atualizarAgendamentos(context)
        }
    }
}
