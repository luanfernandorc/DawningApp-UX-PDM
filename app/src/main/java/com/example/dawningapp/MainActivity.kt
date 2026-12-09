
package com.example.dawningapp

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.dawningapp.data.Atividade
import com.example.dawningapp.data.ConclusaoAtividade
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.example.dawningapp.data.DawningDatabase
import com.example.dawningapp.data.Evento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var txtDataAtual: TextView
    private lateinit var txtTotalTarefas: TextView
    private lateinit var txtConcluidas: TextView
    private lateinit var txtPendentes: TextView

    private lateinit var containerAtividades: LinearLayout
    private lateinit var txtAtividadesVazias: TextView

    private lateinit var containerProximosPrazos: LinearLayout
    private lateinit var txtPrazosVazios: TextView

    private lateinit var txtProximaAtividade: TextView

    private lateinit var navInicio: TextView
    private lateinit var navRotina: TextView
    private lateinit var navCalendario: TextView
    private lateinit var navConfiguracoes: TextView

    private lateinit var banco: DawningDatabase

    private val formatoData =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private val formatoHorario =
        SimpleDateFormat("HH:mm", Locale.getDefault())

    private val formatoDataExibicao =
        SimpleDateFormat("EEEE, dd 'de' MMMM", Locale("pt", "BR"))

    private val formatoDiaMes =
        SimpleDateFormat("dd/MM", Locale("pt", "BR"))

    private data class DadosInicio(
        val atividades: List<Pair<Atividade, Boolean>>,
        val eventos: List<Evento>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        val temaEscuro = getSharedPreferences("dawning_preferencias", MODE_PRIVATE).getBoolean("tema_escuro", false)
        AppCompatDelegate.setDefaultNightMode(if (temaEscuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        banco = DawningDatabase.getDatabase(this)

        inicializarComponentes()
        exibirDataAtual()
        configurarNavegacao()
    }

    override fun onResume() {
        super.onResume()
        NotificacoesDawning.atualizarAgendamentos(this)

        if (::banco.isInitialized) {
            carregarDados()
        }
    }

    private val btnCadAtv by lazy { findViewById<TextView>(R.id.btnCadastrarAtividade) }
    private val btnCadPrazo by lazy { findViewById<TextView>(R.id.btnCadastrarPrazo) }

    private fun inicializarComponentes() {
        btnCadAtv.setOnClickListener { startActivity(Intent(this, ActivityRotina::class.java)) }
        btnCadPrazo.setOnClickListener { startActivity(Intent(this, ActivityCalendario::class.java)) }
        findViewById<View>(R.id.cartaoProximaAtividade).setOnClickListener {
            startActivity(Intent(this, ActivityRotina::class.java))
        }
        findViewById<View>(R.id.btnNovaAtividadeInicio).setOnClickListener {
            startActivity(Intent(this, ActivityRotina::class.java).putExtra("abrir_formulario", true))
        }
        mostrarDicaInicial()
        txtDataAtual = findViewById(R.id.txtDataAtual)
        txtTotalTarefas = findViewById(R.id.txtTotalTarefas)
        txtConcluidas = findViewById(R.id.txtConcluidas)
        txtPendentes = findViewById(R.id.txtPendentes)

        containerAtividades = findViewById(R.id.containerAtividadesInicio)
        txtAtividadesVazias = findViewById(R.id.txtAtividadesVazias)

        containerProximosPrazos = findViewById(R.id.containerProximosPrazos)
        txtPrazosVazios = findViewById(R.id.txtPrazosVazios)

        txtProximaAtividade = findViewById(R.id.txtProximaAtividade)

        navInicio = findViewById(R.id.navInicio)
        navRotina = findViewById(R.id.navRotina)
        navCalendario = findViewById(R.id.navCalendario)
        navConfiguracoes = findViewById(R.id.navConfiguracoes)
    }

    private fun mostrarDicaInicial() {
        val prefs = getSharedPreferences("dawning_preferencias", MODE_PRIVATE)
        if (prefs.getBoolean("dica_inicial_vista", false)) return
        MaterialAlertDialogBuilder(this)
            .setTitle("Bem-vindo ao Dawning")
            .setMessage(
                "1. Toque em \"Nova atividade\" para criar um hábito ou tarefa.\n\n" +
                    "2. Toque na bolinha de uma atividade para concluí-la. Dá para desfazer.\n\n" +
                    "3. No Calendário, escolha a visão por mês ou por semana."
            )
            .setPositiveButton("Entendi") { _, _ -> prefs.edit().putBoolean("dica_inicial_vista", true).apply() }
            .setCancelable(false)
            .show()
    }

    private fun alternarConclusao(atividade: Atividade, concluir: Boolean) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    banco.conclusaoAtividadeDao().salvar(
                        ConclusaoAtividade(atividadeId = atividade.id, data = formatoData.format(Date()), concluida = concluir)
                    )
                }
                carregarDados()
                if (concluir) {
                    Snackbar.make(findViewById(android.R.id.content), "\"${atividade.nome}\" concluída", Snackbar.LENGTH_LONG)
                        .setAction("Desfazer") { alternarConclusao(atividade, false) }
                        .show()
                }
            } catch (erro: Exception) {
                android.widget.Toast.makeText(this@MainActivity, "Não foi possível atualizar a atividade.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exibirDataAtual() {
        val data = formatoDataExibicao.format(Date())
        txtDataAtual.text = data.replaceFirstChar { it.uppercase() }

        val hora = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        findViewById<TextView>(R.id.txtSaudacao).text = when {
            hora < 12 -> "Bom dia!"
            hora < 18 -> "Boa tarde!"
            else -> "Boa noite!"
        }
    }

    private fun diaSemanaAtual(): Int {
        val dia = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return (dia + 5) % 7 + 1
    }

    private fun configurarNavegacao() {
        navInicio.setOnClickListener {
        }

        navRotina.setOnClickListener {
            startActivity(Intent(this, ActivityRotina::class.java))
        }

        navCalendario.setOnClickListener {
            startActivity(Intent(this, ActivityCalendario::class.java))
        }

        navConfiguracoes.setOnClickListener {
            startActivity(Intent(this, ActivityConfiguracoes::class.java))
        }
    }

    private fun carregarDados() {
        lifecycleScope.launch {
            try {
                val hoje = formatoData.format(Date())
                val horarioAtual = formatoHorario.format(Date())

                val dados = withContext(Dispatchers.IO) {

                    val agoraCal = Calendar.getInstance()
                    val atividadesDoDia = banco.atividadeDao().listarTodas()
                        .filter { it.ativa && it.ocorreEm(agoraCal) }

                    val atividadesComConclusao =
                        atividadesDoDia.map { atividade ->

                            val conclusao = banco.conclusaoAtividadeDao()
                                .buscar(atividade.id, hoje)

                            Pair(
                                atividade,
                                conclusao?.concluida ?: false
                            )
                        }

                    val todosEventos = banco.eventoDao().listarTodos()

                    DadosInicio(
                        atividades = atividadesComConclusao,
                        eventos = todosEventos
                    )
                }

                exibirAtividades(dados.atividades)

                exibirProximosPrazos(
                    dados.eventos,
                    hoje,
                    horarioAtual
                )

                exibirProximaAtividade(
                    dados.atividades,
                    horarioAtual
                )

            } catch (erro: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Não foi possível carregar os dados do Dawning.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun exibirAtividades(
        atividades: List<Pair<Atividade, Boolean>>
    ) {
        containerAtividades.removeAllViews()

        val total = atividades.size
        val concluidas = atividades.count { it.second }
        val pendentes = total - concluidas

        txtTotalTarefas.text = total.toString()
        txtConcluidas.text = concluidas.toString()
        txtPendentes.text = pendentes.toString()

        if (atividades.isEmpty()) {
            txtAtividadesVazias.visibility = View.VISIBLE
            btnCadAtv.visibility = View.VISIBLE
            return
        }

        txtAtividadesVazias.visibility = View.GONE
        btnCadAtv.visibility = View.GONE

        atividades.forEachIndexed { indice, item ->

            val atividade = item.first
            val concluida = item.second

            val atrasada = !concluida &&
                FormularioUi.atrasada(formatoData.format(Date()), atividade.horario)

            val linha = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 2.dp(), 0, 2.dp())
            }

            val marca = TextView(this).apply {
                text = if (concluida) "✓" else "○"
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(cor(if (concluida) R.color.sucesso else R.color.cinza))
                layoutParams = LinearLayout.LayoutParams(48.dp(), 48.dp())
                isClickable = true
                isFocusable = true
                contentDescription = if (concluida) "Desmarcar ${atividade.nome}" else "Marcar ${atividade.nome} como concluída"
                setOnClickListener { alternarConclusao(atividade, !concluida) }
            }

            val nome = TextView(this).apply {
                text = atividade.nome
                textSize = 14f
                setTextColor(cor(if (concluida) R.color.sucesso else R.color.texto))
                if (concluida) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val hora = TextView(this).apply {
                text = atividade.horario
                textSize = 13f
                setTextColor(cor(R.color.cinza))
                setPadding(8.dp(), 0, 8.dp(), 0)
            }

            linha.addView(marca)
            linha.addView(nome)
            linha.addView(hora)
            if (atrasada) {
                linha.addView(FormularioUi.criarTag(this, "Atrasada", cor(R.color.vermelho)).apply {
                    (this as TextView).setPadding(8.dp(), 3.dp(), 8.dp(), 3.dp())
                })
                linha.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(6.dp(), 1) })
            }
            linha.addView(
                FormularioUi.criarTag(this, atividade.prioridade, FormularioUi.corPrioridade(this, atividade.prioridade))
            )

            containerAtividades.addView(linha)

            if (indice != atividades.lastIndex) {

                val divisor = View(this).apply {
                    setBackgroundColor(cor(R.color.borda))

                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1.dp()
                    )
                }

                containerAtividades.addView(divisor)
            }
        }
    }

    private fun exibirProximosPrazos(
        eventos: List<Evento>,
        hoje: String,
        horarioAtual: String
    ) {
        containerProximosPrazos.removeAllViews()

        val proximosEventos = eventos
            .filter { evento ->
                evento.data > hoje ||
                        (evento.data == hoje && evento.horario >= horarioAtual)
            }
            .sortedWith(
                compareBy<Evento> { it.data }
                    .thenBy { it.horario }
            )
            .take(3)

        if (proximosEventos.isEmpty()) {
            txtPrazosVazios.visibility = View.VISIBLE
            btnCadPrazo.visibility = View.VISIBLE
            return
        }

        txtPrazosVazios.visibility = View.GONE
        btnCadPrazo.visibility = View.GONE

        proximosEventos.forEachIndexed { indice, evento ->

            val prazo = TextView(this).apply {
                text = "• ${evento.titulo} — ${formatarPrazo(evento.data)}"
                textSize = 14f
                setTextColor(cor(R.color.vermelho_texto))
                setPadding(0, 8.dp(), 0, 8.dp())
            }

            containerProximosPrazos.addView(prazo)

            if (indice != proximosEventos.lastIndex) {

                val divisor = View(this).apply {
                    setBackgroundColor(cor(R.color.vermelho_borda))

                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1.dp()
                    )
                }

                containerProximosPrazos.addView(divisor)
            }
        }
    }

    private fun formatarPrazo(data: String): String {
        return try {
            val dataEvento = formatoData.parse(data) ?: return data

            val hoje = Calendar.getInstance()
            val calendarioEvento = Calendar.getInstance()

            calendarioEvento.time = dataEvento

            hoje.set(Calendar.HOUR_OF_DAY, 0)
            hoje.set(Calendar.MINUTE, 0)
            hoje.set(Calendar.SECOND, 0)
            hoje.set(Calendar.MILLISECOND, 0)

            calendarioEvento.set(Calendar.HOUR_OF_DAY, 0)
            calendarioEvento.set(Calendar.MINUTE, 0)
            calendarioEvento.set(Calendar.SECOND, 0)
            calendarioEvento.set(Calendar.MILLISECOND, 0)

            val diferenca = (
                    calendarioEvento.timeInMillis - hoje.timeInMillis
                    ) / (24 * 60 * 60 * 1000)

            when (diferenca) {
                0L -> "Hoje"
                1L -> "Amanhã"
                else -> formatoDiaMes.format(dataEvento)
            }

        } catch (erro: Exception) {
            data
        }
    }

    private fun exibirProximaAtividade(
        atividades: List<Pair<Atividade, Boolean>>,
        horarioAtual: String
    ) {
        val proxima = atividades
            .filter { item ->
                !item.second && item.first.horario >= horarioAtual
            }
            .minByOrNull { item ->
                item.first.horario
            }

        if (proxima == null) {
            txtProximaAtividade.text =
                "Nenhuma atividade pendente para o restante do dia."
        } else {
            txtProximaAtividade.text =
                "${proxima.first.horario}  •  ${proxima.first.nome}"
        }
    }

    private fun Int.dp(): Int {
        return (
                this * resources.displayMetrics.density
                ).toInt()
    }
}
