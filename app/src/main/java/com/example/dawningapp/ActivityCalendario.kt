
package com.example.dawningapp

import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.dawningapp.data.DawningDatabase
import com.example.dawningapp.data.Evento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ActivityCalendario : AppCompatActivity() {

    private lateinit var banco: DawningDatabase

    private lateinit var gridDias: GridLayout
    private lateinit var txtMesAno: TextView
    private lateinit var txtDataSelecionada: TextView
    private lateinit var txtDiaSemanaSelecionado: TextView

    private lateinit var listaEventosDia: LinearLayout
    private lateinit var txtSemEventos: TextView

    private lateinit var btnMesAnterior: TextView
    private lateinit var btnProximoMes: TextView
    private lateinit var btnAdicionarEvento: TextView
    private lateinit var btnAdicionarEventoDia: TextView
    private lateinit var btnPesquisarEvento: TextView
    private lateinit var btnIrHoje: TextView

    private lateinit var navInicio: TextView
    private lateinit var navRotina: TextView
    private lateinit var navCalendario: TextView
    private lateinit var navConfiguracoes: TextView

    private val calendarioMes = Calendar.getInstance()
    private val dataSelecionada = Calendar.getInstance()

    private var eventos: List<Evento> = emptyList()

    private val formatoBanco =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private val formatoMes =
        SimpleDateFormat("MMMM yyyy", Locale("pt", "BR"))

    private val formatoDataCompleta =
        SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("pt", "BR"))

    private val formatoDiaSemana =
        SimpleDateFormat("EEEE", Locale("pt", "BR"))

    private val tiposEvento = arrayOf(
        "Tarefa",
        "Evento",
        "Anotação",
        "Lembrete"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        val temaEscuro = getSharedPreferences("dawning_preferencias", MODE_PRIVATE).getBoolean("tema_escuro", false)
        AppCompatDelegate.setDefaultNightMode(if (temaEscuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendario)

        banco = DawningDatabase.getDatabase(this)

        inicializarComponentes()
        configurarNavegacao()
        configurarBotoes()

        calendarioMes.time = dataSelecionada.time

        atualizarCalendario()
        carregarEventos()
    }

    override fun onResume() {
        super.onResume()
        NotificacoesDawning.atualizarAgendamentos(this)

        if (::banco.isInitialized) {
            carregarEventos()
        }
    }

    private fun inicializarComponentes() {
        gridDias = findViewById(R.id.gridDiasCalendario)

        txtMesAno = findViewById(R.id.txtMesAno)
        txtDataSelecionada = findViewById(R.id.txtDataSelecionada)
        txtDiaSemanaSelecionado = findViewById(R.id.txtDiaSemanaSelecionado)

        listaEventosDia = findViewById(R.id.listaEventosDia)
        txtSemEventos = findViewById(R.id.txtSemEventos)

        btnMesAnterior = findViewById(R.id.btnMesAnterior)
        btnProximoMes = findViewById(R.id.btnProximoMes)
        btnAdicionarEvento = findViewById(R.id.btnAdicionarEvento)
        btnAdicionarEventoDia = findViewById(R.id.btnAdicionarEventoDia)
        btnPesquisarEvento = findViewById(R.id.btnPesquisarEvento)
        btnIrHoje = findViewById(R.id.btnIrHojeCalendario)
        atualizarRotulosDiasSemana()

        navInicio = findViewById(R.id.navInicio)
        navRotina = findViewById(R.id.navRotina)
        navCalendario = findViewById(R.id.navCalendario)
        navConfiguracoes = findViewById(R.id.navConfiguracoes)
    }

    private fun configurarNavegacao() {
        navInicio.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        navRotina.setOnClickListener {
            startActivity(Intent(this, ActivityRotina::class.java))
            finish()
        }

        navCalendario.setOnClickListener {
        }

        navConfiguracoes.setOnClickListener {
            startActivity(Intent(this, ActivityConfiguracoes::class.java))
            finish()
        }
    }

    private fun configurarBotoes() {
        val grupoVisao = findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(R.id.grupoVisaoCalendario)
        grupoVisao.check(if (visaoSemanal()) R.id.btnVisaoSemana else R.id.btnVisaoMes)
        grupoVisao.addOnButtonCheckedListener { _, id, marcado ->
            if (!marcado) return@addOnButtonCheckedListener
            getSharedPreferences("dawning_preferencias", MODE_PRIVATE).edit()
                .putString("visao_calendario", if (id == R.id.btnVisaoSemana) "semana" else "mes").apply()
            calendarioMes.time = dataSelecionada.time
            atualizarCalendario()
        }

        btnMesAnterior.setOnClickListener {
            if (visaoSemanal()) mudarSemana(-1) else {
                calendarioMes.add(Calendar.MONTH, -1)
                selecionarPrimeiroDiaDoMes()
            }
        }

        btnProximoMes.setOnClickListener {
            if (visaoSemanal()) mudarSemana(1) else {
                calendarioMes.add(Calendar.MONTH, 1)
                selecionarPrimeiroDiaDoMes()
            }
        }

        btnAdicionarEvento.setOnClickListener {
            abrirFormularioEvento()
        }

        btnAdicionarEventoDia.setOnClickListener {
            abrirFormularioEvento()
        }

        btnPesquisarEvento.setOnClickListener {
            pesquisarEventos()
        }

        btnIrHoje.setOnClickListener {
            dataSelecionada.time = Calendar.getInstance().time
            calendarioMes.time = dataSelecionada.time
            atualizarCalendario()
            atualizarDataSelecionada()
            exibirEventosDoDia()
        }
    }

    /** RF21 - visão padrão do calendário, definida em Configurações. */
    private fun visaoSemanal(): Boolean =
        getSharedPreferences("dawning_preferencias", MODE_PRIVATE)
            .getString("visao_calendario", "mes") == "semana"

    private fun mudarSemana(quantidade: Int) {
        dataSelecionada.add(Calendar.WEEK_OF_YEAR, quantidade)
        calendarioMes.time = dataSelecionada.time
        atualizarCalendario()
        atualizarDataSelecionada()
        exibirEventosDoDia()
    }

    private fun selecionarPrimeiroDiaDoMes() {
        dataSelecionada.time = calendarioMes.time
        dataSelecionada.set(Calendar.DAY_OF_MONTH, 1)
        calendarioMes.set(Calendar.DAY_OF_MONTH, 1)

        atualizarCalendario()
        atualizarDataSelecionada()
        exibirEventosDoDia()
    }

    private fun carregarEventos() {
        lifecycleScope.launch {
            try {
                eventos = withContext(Dispatchers.IO) {
                    banco.eventoDao().listarTodos()
                }

                atualizarCalendario()
                atualizarDataSelecionada()
                exibirEventosDoDia()

            } catch (erro: Exception) {
                Toast.makeText(
                    this@ActivityCalendario,
                    "Não foi possível carregar os eventos.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun atualizarRotulosDiasSemana() {
        val domingoPrimeiro = getSharedPreferences("dawning_preferencias", MODE_PRIVATE)
            .getString("primeiro_dia", "segunda") == "domingo"
        val rotulos = if (domingoPrimeiro) {
            listOf("D", "S", "T", "Q", "Q", "S", "S")
        } else {
            listOf("S", "T", "Q", "Q", "S", "S", "D")
        }
        rotulos.forEachIndexed { indice, rotulo ->
            val id = resources.getIdentifier("rotuloDia${indice + 1}", "id", packageName)
            findViewById<TextView>(id).text = rotulo
        }
    }

    private fun atualizarCalendario() {
        gridDias.removeAllViews()

        txtMesAno.text = formatoMes.format(calendarioMes.time)
            .replaceFirstChar { it.uppercase() }

        val primeiroDia = calendarioMes.clone() as Calendar
        primeiroDia.set(Calendar.DAY_OF_MONTH, 1)

        val primeiroDiaSemana = if (getSharedPreferences("dawning_preferencias", MODE_PRIVATE).getString("primeiro_dia", "segunda") == "domingo") Calendar.SUNDAY else Calendar.MONDAY
        val deslocamento = (primeiroDia.get(Calendar.DAY_OF_WEEK) - primeiroDiaSemana + 7) % 7

        val quantidadeDias =
            calendarioMes.getActualMaximum(Calendar.DAY_OF_MONTH)

        val mesAnterior = calendarioMes.clone() as Calendar
        mesAnterior.add(Calendar.MONTH, -1)

        val diasMesAnterior =
            mesAnterior.getActualMaximum(Calendar.DAY_OF_MONTH)

        val semanal = visaoSemanal()
        val inicioSemana = dataSelecionada.clone() as Calendar
        inicioSemana.add(
            Calendar.DAY_OF_MONTH,
            -((inicioSemana.get(Calendar.DAY_OF_WEEK) - primeiroDiaSemana + 7) % 7)
        )
        if (semanal) txtMesAno.text = formatoMes.format(dataSelecionada.time).replaceFirstChar { it.uppercase() }

        for (indice in 0 until (if (semanal) 7 else 42)) {

            val numeroDia = indice - deslocamento + 1
            val dataDia = Calendar.getInstance()

            val pertenceAoMes: Boolean

            if (semanal) {
                dataDia.time = inicioSemana.time
                dataDia.add(Calendar.DAY_OF_MONTH, indice)
                pertenceAoMes = true

            } else if (numeroDia < 1) {
                dataDia.time = mesAnterior.time
                dataDia.set(
                    Calendar.DAY_OF_MONTH,
                    diasMesAnterior + numeroDia
                )
                pertenceAoMes = false

            } else if (numeroDia > quantidadeDias) {
                dataDia.time = calendarioMes.time
                dataDia.add(Calendar.MONTH, 1)
                dataDia.set(
                    Calendar.DAY_OF_MONTH,
                    numeroDia - quantidadeDias
                )
                pertenceAoMes = false

            } else {
                dataDia.time = calendarioMes.time
                dataDia.set(Calendar.DAY_OF_MONTH, numeroDia)
                pertenceAoMes = true
            }

            val dataTexto = formatoBanco.format(dataDia.time)

            val possuiEvento = eventos.any {
                it.data == dataTexto && categoriaVisivel(it.tipo)
            }

            val selecionado = mesmoDia(dataDia, dataSelecionada)
            val hoje = mesmoDia(dataDia, Calendar.getInstance())

            val dia = TextView(this).apply {
                text = if (possuiEvento) {
                    "${dataDia.get(Calendar.DAY_OF_MONTH)}\n•"
                } else {
                    dataDia.get(Calendar.DAY_OF_MONTH).toString()
                }

                gravity = Gravity.CENTER
                textSize = if (possuiEvento) 11f else 12f

                setTextColor(
                    when {
                        selecionado -> Color.WHITE
                        !pertenceAoMes -> cor(R.color.placeholder)
                        possuiEvento -> cor(R.color.roxo)
                        else -> cor(R.color.texto)
                    }
                )

                if (selecionado) {
                    setBackgroundResource(
                        R.drawable.bg_dia_calendario_selecionado
                    )
                } else {
                    setBackgroundColor(Color.TRANSPARENT)
                }

                if (hoje && !selecionado) {
                    typeface = FormularioUi.fonte(this@ActivityCalendario, true)
                }

                isClickable = true
                isFocusable = true

                setOnClickListener {
                    dataSelecionada.time = dataDia.time
                    calendarioMes.time = dataDia.time

                    atualizarCalendario()
                    atualizarDataSelecionada()
                    exibirEventosDoDia()
                }
            }

            val parametros = GridLayout.LayoutParams().apply {
                width = 0
                height = 44.dp()
                columnSpec = GridLayout.spec(indice % 7, 1f)
                rowSpec = GridLayout.spec(indice / 7)
                setMargins(1.dp(), 1.dp(), 1.dp(), 1.dp())
            }

            dia.layoutParams = parametros
            gridDias.addView(dia)
        }
    }

    private fun mesmoDia(
        primeiro: Calendar,
        segundo: Calendar
    ): Boolean {
        return primeiro.get(Calendar.YEAR) ==
                segundo.get(Calendar.YEAR) &&
                primeiro.get(Calendar.MONTH) ==
                segundo.get(Calendar.MONTH) &&
                primeiro.get(Calendar.DAY_OF_MONTH) ==
                segundo.get(Calendar.DAY_OF_MONTH)
    }

    private fun atualizarDataSelecionada() {
        txtDataSelecionada.text =
            formatoDataCompleta.format(dataSelecionada.time)
                .replaceFirstChar { it.uppercase() }

        txtDiaSemanaSelecionado.text =
            formatoDiaSemana.format(dataSelecionada.time)
                .replaceFirstChar { it.uppercase() }
    }

    private fun dataSelecionadaTexto(): String {
        return formatoBanco.format(dataSelecionada.time)
    }

    private fun exibirEventosDoDia() {
        listaEventosDia.removeAllViews()

        atualizarDataSelecionada()

        val data = dataSelecionadaTexto()

        val eventosDoDia = eventos
            .filter { it.data == data && categoriaVisivel(it.tipo) }
            .sortedBy { it.horario }

        if (eventosDoDia.isEmpty()) {
            txtSemEventos.visibility = View.VISIBLE
            return
        }

        txtSemEventos.visibility = View.GONE

        eventosDoDia.forEachIndexed { indice, evento ->

            val linha = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8.dp(), 0, 8.dp())
                isClickable = true
                isFocusable = true
            }

            val faixa = View(this).apply {
                setBackgroundColor(corTipo(evento.tipo))

                layoutParams = LinearLayout.LayoutParams(
                    4.dp(),
                    42.dp()
                )
            }

            val informacoes = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(10.dp(), 0, 0, 0)

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val titulo = TextView(this).apply {
                text = evento.titulo
                textSize = 13f
                setTextColor(cor(R.color.texto))
                typeface = FormularioUi.fonte(this@ActivityCalendario, true)
            }

            val detalhes = TextView(this).apply {
                text = "${evento.horario} • ${evento.tipo}"
                textSize = 12f
                setTextColor(cor(R.color.cinza))
                setPadding(0, 3.dp(), 0, 0)
            }

            informacoes.addView(titulo)
            informacoes.addView(detalhes)

            val botao = TextView(this).apply {
                text = "⋮"
                textSize = 24f
                gravity = Gravity.CENTER
                setTextColor(cor(R.color.cinza))
                layoutParams = LinearLayout.LayoutParams(
                    40.dp(),
                    42.dp()
                )
                isClickable = true
                isFocusable = true
            }

            linha.addView(faixa)
            linha.addView(informacoes)
            linha.addView(botao)

            linha.setOnClickListener {
                abrirDetalhesEvento(evento)
            }

            botao.setOnClickListener {
                abrirDetalhesEvento(evento)
            }

            listaEventosDia.addView(linha)

            if (indice != eventosDoDia.lastIndex) {
                val divisor = View(this).apply {
                    setBackgroundColor(cor(R.color.borda))

                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1.dp()
                    )
                }

                listaEventosDia.addView(divisor)
            }
        }
    }

    private fun categoriaVisivel(tipo: String): Boolean {
        val preferencias = getSharedPreferences("dawning_preferencias", MODE_PRIVATE)
        val chave = when (tipo) {
            "Tarefa" -> "filtro_tarefa"
            "Evento" -> "filtro_evento"
            "Anotação" -> "filtro_anotacao"
            "Lembrete" -> "filtro_lembrete"
            else -> "filtro_evento"
        }
        return preferencias.getBoolean(chave, true)
    }

    private fun corTipo(tipo: String): Int {
        return when (tipo) {
            "Tarefa" -> cor(R.color.roxo)
            "Evento" -> cor(R.color.sucesso)
            "Anotação" -> cor(R.color.aviso)
            "Lembrete" -> cor(R.color.vermelho)
            else -> cor(R.color.roxo)
        }
    }

    private fun abrirFormularioEvento(evento: Evento? = null) {
        val vista = layoutInflater.inflate(R.layout.sheet_evento, null)
        val painel = FormularioUi.criarPainel(this, vista)

        val txtTitulo = vista.findViewById<TextView>(R.id.txtTituloSheet)
        val txtSubtitulo = vista.findViewById<TextView>(R.id.txtSubtituloSheet)
        val txtIcone = vista.findViewById<TextView>(R.id.txtIconeSheet)
        val campoTituloLayout = vista.findViewById<TextInputLayout>(R.id.campoTituloLayout)
        val campoTitulo = vista.findViewById<TextInputEditText>(R.id.campoTitulo)
        val campoDescricao = vista.findViewById<TextInputEditText>(R.id.campoDescricao)
        val grupoTipo = vista.findViewById<ChipGroup>(R.id.grupoTipo)
        val grupoAtalhosData = vista.findViewById<ChipGroup>(R.id.grupoAtalhosData)
        val grupoLembrete = vista.findViewById<ChipGroup>(R.id.grupoLembrete)
        val seletorData = vista.findViewById<View>(R.id.seletorData)
        val seletorHorario = vista.findViewById<View>(R.id.seletorHorario)
        val txtData = vista.findViewById<TextView>(R.id.txtData)
        val txtHorario = vista.findViewById<TextView>(R.id.txtHorario)
        val btnSalvar = vista.findViewById<MaterialButton>(R.id.btnSalvarSheet)
        val btnCancelar = vista.findViewById<MaterialButton>(R.id.btnCancelarSheet)

        if (evento != null) {
            txtTitulo.text = "Editar compromisso"
            txtSubtitulo.text = "Ajuste os detalhes e salve"
            btnSalvar.text = "Atualizar compromisso"
        }

        campoTitulo.setText(evento?.titulo ?: "")
        campoDescricao.setText(evento?.descricao ?: "")

        var data = evento?.data ?: dataSelecionadaTexto()
        var horario = evento?.horario ?: horarioSugerido()

        fun atualizarDataHora() {
            txtData.text = FormularioUi.dataAmigavel(data)
            txtHorario.text = horario
        }
        atualizarDataHora()

        // Tipo
        val icones = mapOf("Tarefa" to "✅", "Evento" to "📅", "Anotação" to "📝", "Lembrete" to "🔔")
        var tipoSelecionado = evento?.tipo?.takeIf { it in tiposEvento } ?: "Evento"
        tiposEvento.forEach { tipo ->
            val chip = FormularioUi.criarChip(this, "${icones[tipo] ?: ""}  $tipo")
            chip.tag = tipo
            chip.isChecked = tipo == tipoSelecionado
            grupoTipo.addView(chip)
        }
        txtIcone.text = icones[tipoSelecionado] ?: "📅"
        grupoTipo.setOnCheckedStateChangeListener { grupo, ids ->
            val chip = ids.firstOrNull()?.let { grupo.findViewById<Chip>(it) } ?: return@setOnCheckedStateChangeListener
            tipoSelecionado = chip.tag as String
            txtIcone.text = icones[tipoSelecionado] ?: "📅"
            FormularioUi.vibrarLeve(chip)
        }

        // Atalhos de data
        val atalhosData = listOf("Hoje" to 0, "Amanhã" to 1, "Em 1 semana" to 7)
        fun marcarAtalhoData() {
            grupoAtalhosData.clearCheck()
            atalhosData.forEachIndexed { indice, (_, dias) ->
                val alvo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dias) }
                if (FormularioUi.formatarData(alvo) == data) {
                    (grupoAtalhosData.getChildAt(indice) as? Chip)?.isChecked = true
                }
            }
        }
        atalhosData.forEach { (rotulo, dias) ->
            val chip = FormularioUi.criarChip(this, rotulo)
            chip.setOnClickListener {
                val alvo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dias) }
                data = FormularioUi.formatarData(alvo)
                atualizarDataHora()
                marcarAtalhoData()
            }
            grupoAtalhosData.addView(chip)
        }
        marcarAtalhoData()

        seletorData.setOnClickListener {
            FormularioUi.escolherData(this, "Data do compromisso", data) {
                data = it
                atualizarDataHora()
                marcarAtalhoData()
            }
        }
        seletorHorario.setOnClickListener {
            FormularioUi.escolherHorario(this, horario) {
                horario = it
                atualizarDataHora()
            }
        }

        // Lembrete
        val opcoesLembrete = mutableListOf<Pair<String, Int?>>(
            "Sem lembrete" to null,
            "Na hora" to 0,
            "5 min antes" to 5,
            "15 min antes" to 15,
            "30 min antes" to 30,
            "1 h antes" to 60,
            "1 dia antes" to 1440
        )
        val lembreteAtual = evento?.lembreteMinutosAntes
        if (lembreteAtual != null && opcoesLembrete.none { it.second == lembreteAtual }) {
            opcoesLembrete.add("$lembreteAtual min antes" to lembreteAtual)
        }
        var lembreteSelecionado: Int? = lembreteAtual
        opcoesLembrete.forEach { (rotulo, minutos) ->
            val chip = FormularioUi.criarChip(this, if (minutos == null) rotulo else "🔔 $rotulo")
            chip.isChecked = minutos == lembreteAtual
            chip.setOnClickListener {
                lembreteSelecionado = minutos
                FormularioUi.vibrarLeve(chip)
            }
            grupoLembrete.addView(chip)
        }

        campoTitulo.doAfterTextChanged { campoTituloLayout.error = null }

        btnCancelar.setOnClickListener { painel.dismiss() }

        btnSalvar.setOnClickListener {
            val titulo = campoTitulo.text?.toString()?.trim().orEmpty()
            if (titulo.isEmpty()) {
                campoTituloLayout.error = "Dê um nome ao compromisso"
                campoTitulo.requestFocus()
                return@setOnClickListener
            }
            if (!validarData(data) || !validarHorario(horario)) {
                Toast.makeText(this, "Verifique a data e o horário.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val novoEvento = Evento(
                id = evento?.id ?: 0,
                titulo = titulo,
                descricao = campoDescricao.text?.toString()?.trim().orEmpty(),
                data = data,
                horario = horario,
                tipo = tipoSelecionado,
                lembreteMinutosAntes = lembreteSelecionado
            )

            it.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            salvarEvento(novoEvento, evento != null)
            painel.dismiss()
        }

        painel.show()
        if (evento == null) {
            campoTitulo.requestFocus()
        }
    }

    /** Próxima hora cheia (ex.: agora 14:20 -> 15:00). */
    private fun horarioSugerido(): String {
        val agora = Calendar.getInstance()
        val hora = (agora.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
        return String.format(Locale.US, "%02d:00", hora)
    }

    private fun validarData(data: String): Boolean {
        if (!data.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            return false
        }

        return try {
            val formato = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
            )
            formato.isLenient = false
            formato.parse(data) != null
        } catch (erro: Exception) {
            false
        }
    }

    private fun validarHorario(horario: String): Boolean {
        if (!horario.matches(Regex("\\d{2}:\\d{2}"))) {
            return false
        }

        return try {
            val partes = horario.split(":")
            val hora = partes[0].toInt()
            val minuto = partes[1].toInt()

            hora in 0..23 && minuto in 0..59
        } catch (erro: Exception) {
            false
        }
    }

    private fun salvarEvento(evento: Evento, editar: Boolean) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (editar) {
                        banco.eventoDao().atualizar(evento)
                    } else {
                        banco.eventoDao().inserir(evento)
                    }
                }

                Toast.makeText(
                    this@ActivityCalendario,
                    if (editar) "Evento atualizado!"
                    else "Evento cadastrado!",
                    Toast.LENGTH_SHORT
                ).show()

                carregarEventos()
                NotificacoesDawning.atualizarAgendamentos(this@ActivityCalendario)

            } catch (erro: Exception) {
                Toast.makeText(
                    this@ActivityCalendario,
                    "Não foi possível salvar o evento.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun abrirDetalhesEvento(evento: Evento) {
        val icones = mapOf("Tarefa" to "✅", "Evento" to "📅", "Anotação" to "📝", "Lembrete" to "🔔")
        val lembrete = when (val m = evento.lembreteMinutosAntes) {
            null -> "Sem lembrete"
            0 -> "Na hora"
            1440 -> "1 dia antes"
            60 -> "1 h antes"
            else -> "$m min antes"
        }
        val descricao = evento.descricao.ifBlank { "Nenhuma nota adicionada." }
        val mensagem = "${icones[evento.tipo] ?: "📅"}  ${evento.tipo}\n" +
                "🗓  ${FormularioUi.dataAmigavel(evento.data)} às ${evento.horario}\n" +
                "🔔  $lembrete\n\n" +
                descricao

        MaterialAlertDialogBuilder(this)
            .setTitle(evento.titulo)
            .setMessage(mensagem)
            .setPositiveButton("Editar") { _, _ -> abrirFormularioEvento(evento) }
            .setNeutralButton("Excluir") { _, _ -> confirmarExclusao(evento) }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun confirmarExclusao(evento: Evento) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Excluir compromisso?")
            .setMessage("\"${evento.titulo}\" será removido da sua agenda.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ ->
                excluirEvento(evento)
            }
            .show()
    }

    private fun excluirEvento(evento: Evento) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    banco.eventoDao().excluir(evento)
                }

                Snackbar.make(
                    findViewById(android.R.id.content),
                    "Compromisso excluído",
                    Snackbar.LENGTH_LONG
                ).setAction("Desfazer") {
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) { banco.eventoDao().inserir(evento) }
                        carregarEventos()
                        NotificacoesDawning.atualizarAgendamentos(this@ActivityCalendario)
                    }
                }.show()

                carregarEventos()
                NotificacoesDawning.atualizarAgendamentos(this@ActivityCalendario)

            } catch (erro: Exception) {
                Toast.makeText(
                    this@ActivityCalendario,
                    "Não foi possível excluir o evento.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun pesquisarEventos() {
        val campoPesquisa = EditText(this).apply {
            hint = "Digite o título do evento"
            setSingleLine(true)
            setPadding(20.dp(), 8.dp(), 20.dp(), 8.dp())
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Pesquisar compromissos")
            .setView(campoPesquisa)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Pesquisar") { _, _ ->

                val pesquisa =
                    campoPesquisa.text.toString().trim()

                if (pesquisa.isNotEmpty()) {
                    executarPesquisa(pesquisa)
                }
            }
            .show()
    }

    private fun executarPesquisa(pesquisa: String) {
        lifecycleScope.launch {
            try {
                val resultados = withContext(Dispatchers.IO) {
                    banco.eventoDao().pesquisar(pesquisa)
                }

                if (resultados.isEmpty()) {
                    Toast.makeText(
                        this@ActivityCalendario,
                        "Nenhum compromisso encontrado.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                val descricoes = resultados.map {
                    "${it.titulo} • ${it.data} • ${it.horario}"
                }

                MaterialAlertDialogBuilder(this@ActivityCalendario)
                    .setTitle("Resultados da pesquisa")
                    .setItems(descricoes.toTypedArray()) { _, indice ->

                        val evento = resultados[indice]
                        val partes = evento.data.split("-")

                        if (partes.size == 3) {
                            dataSelecionada.set(
                                partes[0].toInt(),
                                partes[1].toInt() - 1,
                                partes[2].toInt()
                            )

                            calendarioMes.time = dataSelecionada.time

                            atualizarCalendario()
                            atualizarDataSelecionada()
                            exibirEventosDoDia()

                            abrirDetalhesEvento(evento)
                        }
                    }
                    .setNegativeButton("Fechar", null)
                    .show()

            } catch (erro: Exception) {
                Toast.makeText(
                    this@ActivityCalendario,
                    "Erro ao pesquisar eventos.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun Int.dp(): Int {
        return (
                this * resources.displayMetrics.density
                ).toInt()
    }
}
