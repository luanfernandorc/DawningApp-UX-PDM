
package com.example.dawningapp

import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.dawningapp.data.AdiamentoAtividade
import com.example.dawningapp.data.Atividade
import com.example.dawningapp.data.ConclusaoAtividade
import com.example.dawningapp.data.DawningDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ActivityRotina : AppCompatActivity() {

    private lateinit var navInicio: TextView
    private lateinit var navRotina: TextView
    private lateinit var navCalendario: TextView
    private lateinit var navConfiguracoes: TextView

    private lateinit var btnAdicionarRotina: TextView
    private lateinit var btnHojeRotina: TextView
    private lateinit var btnSemanaRotina: TextView

    private lateinit var containerAtividades: LinearLayout
    private lateinit var txtListaVazia: TextView
    private lateinit var txtTituloLista: TextView
    private lateinit var campoPesquisaRotina: EditText
    private lateinit var filtroPrioridadeRotina: Spinner
    private lateinit var filtroTipoRotina: Spinner
    private var gruposCarregados: List<GrupoAtividades> = emptyList()

    private lateinit var txtTituloProgressoRotina: TextView
    private lateinit var txtResumoRotina: TextView
    private lateinit var txtPorcentagemRotina: TextView

    private lateinit var barraProgressoRotina: View
    private lateinit var barraProgressoRestante: View

    private lateinit var banco: DawningDatabase

    private var mostrarSemana = false

    private val formatoData =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private val formatoTituloDia =
        SimpleDateFormat("EEEE, dd/MM", Locale("pt", "BR"))

    private data class ItemAtividade(
        val atividade: Atividade,
        val concluida: Boolean,
        val data: String,
        val dataOriginal: String = data
    )

    private data class GrupoAtividades(
        val titulo: String,
        val itens: List<ItemAtividade>
    )

    private fun dataAtual(): String {
        return formatoData.format(Date())
    }

    private fun diaSemana(calendar: Calendar): Int {
        return (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val temaEscuro = getSharedPreferences("dawning_preferencias", MODE_PRIVATE).getBoolean("tema_escuro", false)
        AppCompatDelegate.setDefaultNightMode(if (temaEscuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rotina)

        banco = DawningDatabase.getDatabase(this)

        inicializarComponentes()
        configurarNavegacao()
        configurarAbas()
        configurarBotaoAdicionar()
        prepararBanco()
    }

    override fun onResume() {
        super.onResume()
        NotificacoesDawning.atualizarAgendamentos(this)
    }

    private fun inicializarComponentes() {
        navInicio = findViewById(R.id.navInicio)
        navRotina = findViewById(R.id.navRotina)
        navCalendario = findViewById(R.id.navCalendario)
        navConfiguracoes = findViewById(R.id.navConfiguracoes)

        btnAdicionarRotina = findViewById(R.id.btnAdicionarRotina)
        btnHojeRotina = findViewById(R.id.btnHojeRotina)
        btnSemanaRotina = findViewById(R.id.btnSemanaRotina)

        containerAtividades = findViewById(R.id.containerAtividadesRotina)
        txtListaVazia = findViewById(R.id.txtListaVaziaRotina)
        txtTituloLista = findViewById(R.id.txtTituloListaRotina)
        campoPesquisaRotina = findViewById(R.id.campoPesquisaRotina)
        filtroPrioridadeRotina = findViewById(R.id.filtroPrioridadeRotina)
        filtroTipoRotina = findViewById(R.id.filtroTipoRotina)

        txtTituloProgressoRotina = findViewById(R.id.txtTituloProgressoRotina)
        txtResumoRotina = findViewById(R.id.txtResumoRotina)
        txtPorcentagemRotina = findViewById(R.id.txtPorcentagemRotina)

        barraProgressoRotina = findViewById(R.id.barraProgressoRotina)
        barraProgressoRestante = findViewById(R.id.barraProgressoRestante)
        configurarFiltros()
    }

    private fun configurarNavegacao() {
        navInicio.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        navRotina.setOnClickListener {
        }

        navCalendario.setOnClickListener {
            startActivity(Intent(this, ActivityCalendario::class.java))
            finish()
        }

        navConfiguracoes.setOnClickListener {
            startActivity(Intent(this, ActivityConfiguracoes::class.java))
            finish()
        }
    }

    private fun configurarAbas() {
        btnHojeRotina.setOnClickListener {
            if (mostrarSemana) {
                mostrarSemana = false
                atualizarAparenciaAbas()
                carregarAtividades()
            }
        }

        btnSemanaRotina.setOnClickListener {
            if (!mostrarSemana) {
                mostrarSemana = true
                atualizarAparenciaAbas()
                carregarAtividades()
            }
        }

        atualizarAparenciaAbas()
    }

    private fun atualizarAparenciaAbas() {
        if (mostrarSemana) {
            btnSemanaRotina.setBackgroundResource(R.drawable.bg_tab_dawning_ativa)
            btnSemanaRotina.setTextColor(Color.WHITE)
            btnSemanaRotina.typeface = FormularioUi.fonte(this, true)

            btnHojeRotina.setBackgroundColor(Color.TRANSPARENT)
            btnHojeRotina.setTextColor(cor(R.color.cinza))
            btnHojeRotina.typeface = FormularioUi.fonte(this, false)

            txtTituloLista.text = "Atividades da semana"
            txtTituloProgressoRotina.text = "Progresso da semana"
        } else {
            btnHojeRotina.setBackgroundResource(R.drawable.bg_tab_dawning_ativa)
            btnHojeRotina.setTextColor(Color.WHITE)
            btnHojeRotina.typeface = FormularioUi.fonte(this, true)

            btnSemanaRotina.setBackgroundColor(Color.TRANSPARENT)
            btnSemanaRotina.setTextColor(cor(R.color.cinza))
            btnSemanaRotina.typeface = FormularioUi.fonte(this, false)

            txtTituloLista.text = "Atividades de hoje"
            txtTituloProgressoRotina.text = "Progresso de hoje"
        }
    }

    private fun configurarBotaoAdicionar() {
        btnAdicionarRotina.setOnClickListener {
            abrirFormularioAtividade()
        }
        if (intent.getBooleanExtra("abrir_formulario", false)) {
            intent.removeExtra("abrir_formulario")
            btnAdicionarRotina.post { btnAdicionarRotina.performClick() }
        }
    }

    private fun prepararBanco() {
        carregarAtividades()
        NotificacoesDawning.atualizarAgendamentos(this)
    }

    private fun configurarFiltros() {
        val prioridades = arrayOf("Todas prioridades", "Alta", "Média", "Baixa")
        filtroPrioridadeRotina.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, prioridades
        )
        val tipos = arrayOf("Todos os tipos", "Hábito", "Tarefa")
        filtroTipoRotina.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, tipos
        )
        val atualizar = { exibirGrupos(gruposCarregados) }
        filtroPrioridadeRotina.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = atualizar()
        }
        filtroTipoRotina.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = atualizar()
        }
        campoPesquisaRotina.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = atualizar()
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun carregarAtividades() {
        lifecycleScope.launch {
            try {
                val grupos = withContext(Dispatchers.IO) {
                    val calendarioInicial = Calendar.getInstance()

                    calendarioInicial.set(Calendar.HOUR_OF_DAY, 0)
                    calendarioInicial.set(Calendar.MINUTE, 0)
                    calendarioInicial.set(Calendar.SECOND, 0)
                    calendarioInicial.set(Calendar.MILLISECOND, 0)

                    if (mostrarSemana) {
                        val diasDesdeSegunda =
                            (calendarioInicial.get(Calendar.DAY_OF_WEEK) + 5) % 7

                        calendarioInicial.add(
                            Calendar.DAY_OF_MONTH,
                            -diasDesdeSegunda
                        )
                    }

                    val quantidadeDias = if (mostrarSemana) 7 else 1

                    val adiamentos = banco.adiamentoAtividadeDao().listarTodos()
                    (0 until quantidadeDias).map { indice ->
                        val calendarioDia =
                            calendarioInicial.clone() as Calendar

                        calendarioDia.add(Calendar.DAY_OF_MONTH, indice)

                        val data = formatoData.format(calendarioDia.time)
                        val numeroDia = diaSemana(calendarioDia)

                        val todasAtividades = banco.atividadeDao().listarTodas().filter { it.ativa }
                        val adiadasParaODia = adiamentos.filter { it.dataNova == data }
                        val atividadesOriginais = todasAtividades.filter { atividade ->
                            atividade.ocorreEm(calendarioDia) &&
                                adiamentos.none { it.atividadeId == atividade.id && it.dataOriginal == data }
                        }
                        val atividadesAdicionadas = adiadasParaODia.mapNotNull { adiamento ->
                            todasAtividades.firstOrNull { it.id == adiamento.atividadeId }
                        }
                        val atividades = (atividadesOriginais + atividadesAdicionadas).distinctBy { it.id }

                        val itens = atividades.map { atividade ->
                            val conclusao = banco.conclusaoAtividadeDao()
                                .buscar(atividade.id, data)

                            ItemAtividade(
                                atividade = atividade,
                                concluida = conclusao?.concluida ?: false,
                                data = data,
                                dataOriginal = adiamentos.firstOrNull { it.atividadeId == atividade.id && it.dataNova == data }?.dataOriginal
                                    ?: data
                            )
                        }

                        val titulo = formatoTituloDia
                            .format(calendarioDia.time)
                            .replaceFirstChar { it.uppercase() }

                        GrupoAtividades(
                            titulo = titulo,
                            itens = itens
                        )
                    }
                }

                gruposCarregados = grupos
                exibirGrupos(grupos)

            } catch (erro: Exception) {
                Toast.makeText(
                    this@ActivityRotina,
                    "Não foi possível carregar as atividades.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun exibirGrupos(grupos: List<GrupoAtividades>) {
        containerAtividades.removeAllViews()

        val termo = campoPesquisaRotina.text.toString().trim().lowercase(Locale.getDefault())
        val prioridadeSelecionada = filtroPrioridadeRotina.selectedItem?.toString() ?: "Todas prioridades"
        val tipoSelecionado = filtroTipoRotina.selectedItem?.toString() ?: "Todos os tipos"
        val gruposFiltrados = grupos.map { grupo ->
            grupo.copy(itens = grupo.itens.filter { item ->
                val a = item.atividade
                (termo.isBlank() || a.nome.lowercase(Locale.getDefault()).contains(termo) ||
                    a.categoria.lowercase(Locale.getDefault()).contains(termo) ||
                    a.descricao.lowercase(Locale.getDefault()).contains(termo)) &&
                    (prioridadeSelecionada == "Todas prioridades" || a.prioridade == prioridadeSelecionada) &&
                    (tipoSelecionado == "Todos os tipos" || a.tipo == tipoSelecionado)
            })
        }
        val todosItens = gruposFiltrados.flatMap { it.itens }

        if (todosItens.isEmpty()) {
            containerAtividades.visibility = View.GONE
            txtListaVazia.visibility = View.VISIBLE
            txtListaVazia.text = if (grupos.flatMap { it.itens }.isEmpty()) {
                "Nenhuma atividade cadastrada. Toque em \"Adicionar atividade\" para começar."
            } else {
                "Nenhuma atividade corresponde aos filtros selecionados."
            }
            atualizarProgresso(emptyList())
            return
        }

        containerAtividades.visibility = View.VISIBLE
        txtListaVazia.visibility = View.GONE

        gruposFiltrados.forEachIndexed { indiceGrupo, grupo ->

            if (mostrarSemana) {
                adicionarTituloDia(grupo.titulo)
            }

            if (grupo.itens.isEmpty()) {
                if (mostrarSemana) {
                    val vazio = TextView(this).apply {
                        text = "Nenhuma atividade neste dia."
                        textSize = 13f
                        setTextColor(cor(R.color.cinza))
                        setPadding(0, 8.dp(), 0, 14.dp())
                    }

                    containerAtividades.addView(vazio)
                }
            } else {
                val periodos = listOf(
                    "Manhã" to grupo.itens.filter { it.atividade.horario < "12:00" },
                    "Tarde" to grupo.itens.filter { it.atividade.horario >= "12:00" && it.atividade.horario < "18:00" },
                    "Noite" to grupo.itens.filter { it.atividade.horario >= "18:00" }
                ).filter { it.second.isNotEmpty() }

                var totalExibido = 0
                periodos.forEach { (periodo, itensPeriodo) ->
                    adicionarTituloDia(periodo)
                    itensPeriodo.forEach { item ->
                        totalExibido++
                        adicionarLinhaAtividade(
                            item = item,
                            ultima = totalExibido == todosItens.size
                        )
                    }
                }
            }

            if (mostrarSemana && indiceGrupo != gruposFiltrados.lastIndex) {
                val divisorDia = View(this).apply {
                    setBackgroundColor(cor(R.color.borda))

                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1.dp()
                    )

                    val parametros = layoutParams as LinearLayout.LayoutParams
                    parametros.setMargins(0, 10.dp(), 0, 10.dp())
                    layoutParams = parametros
                }

                containerAtividades.addView(divisorDia)
            }
        }

        atualizarProgresso(todosItens)
    }

    private fun adicionarTituloDia(titulo: String) {
        val texto = TextView(this).apply {
            text = titulo
            textSize = 13f
            setTextColor(cor(R.color.roxo_texto))
            typeface = FormularioUi.fonte(this@ActivityRotina, true)
            setPadding(0, 14.dp(), 0, 4.dp())
        }

        containerAtividades.addView(texto)
    }

    private fun adicionarLinhaAtividade(
        item: ItemAtividade,
        ultima: Boolean
    ) {
        val atividade = item.atividade
        val atrasada = !item.concluida && FormularioUi.atrasada(item.data, atividade.horario)

        val cartao = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_item_atividade)
            setPadding(8.dp(), 8.dp(), 10.dp(), 8.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 5.dp(), 0, 5.dp()) }
        }

        val check = CheckBox(this).apply {
            buttonTintList = ColorStateList.valueOf(cor(R.color.sucesso))
            minimumWidth = 48.dp()
            minimumHeight = 48.dp()
            contentDescription = "Concluir ${atividade.nome}"
            isChecked = item.concluida
        }

        check.setOnCheckedChangeListener { _, marcado ->
            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        banco.conclusaoAtividadeDao().salvar(
                            ConclusaoAtividade(atividadeId = atividade.id, data = item.data, concluida = marcado)
                        )
                    }
                    carregarAtividades()
                } catch (erro: Exception) {
                    Toast.makeText(this@ActivityRotina, "Não foi possível salvar a conclusão.", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Centro: nome + horário/categoria, alinhados à esquerda no mesmo eixo
        val centro = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginEnd = 8.dp() }
        }

        val nome = TextView(this).apply {
            text = atividade.nome
            textSize = 15f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            typeface = FormularioUi.fonte(this@ActivityRotina, true)
            setTextColor(cor(if (item.concluida) R.color.texto_concluida else R.color.texto))
            if (item.concluida) paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            setOnClickListener { abrirFormularioAtividade(atividade) }
        }

        val meta = ChipGroup(this).apply {
            chipSpacingHorizontal = 6.dp()
            chipSpacingVertical = 4.dp()
            setPadding(0, 6.dp(), 0, 0)
        }
        meta.addView(FormularioUi.criarTag(this, "🕒 ${atividade.horario}", cor(R.color.cinza)))
        meta.addView(FormularioUi.criarTag(this, atividade.categoria, cor(R.color.roxo_texto)))
        if (atrasada) meta.addView(FormularioUi.criarTag(this, "Atrasada", cor(R.color.vermelho)))

        centro.addView(nome)
        centro.addView(meta)

        // Direita: prioridade + olho (detalhes) + excluir
        val direita = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val tagPrioridade = FormularioUi.criarTag(
            this, atividade.prioridade, FormularioUi.corPrioridade(this, atividade.prioridade)
        )
        val acoes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val ver = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_olho)
            setPadding(8.dp(), 8.dp(), 8.dp(), 8.dp())
            layoutParams = LinearLayout.LayoutParams(48.dp(), 48.dp())
            contentDescription = "Ver detalhes de ${atividade.nome}"
            setOnClickListener { mostrarDetalhes(atividade) }
        }
        val excluir = TextView(this).apply {
            text = "×"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(cor(R.color.vermelho_texto))
            layoutParams = LinearLayout.LayoutParams(40.dp(), 40.dp())
            contentDescription = "Excluir atividade"
            setOnClickListener { confirmarExclusao(atividade) }
        }
        acoes.addView(ver)
        direita.addView(tagPrioridade)
        direita.addView(acoes)

        cartao.addView(check)
        cartao.addView(centro)
        cartao.addView(direita)
        containerAtividades.addView(cartao)
    }

    private fun resumoRepeticao(a: Atividade): String {
        if (a.recorrencia == "mensal") return "Todo mês, dia ${a.diaMes}"
        val nomes = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
        val dias = a.diasSemana.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        return when {
            dias.size == 7 -> "Todos os dias"
            dias == (1..5).toSet() -> "Dias úteis"
            dias == setOf(6, 7) -> "Fins de semana"
            else -> dias.sorted().joinToString(", ") { nomes[it - 1] }
        }
    }

    private fun textoLembrete(min: Int?): String = when (min) {
        null -> "Sem lembrete antecipado"
        60 -> "1 hora antes"
        else -> "$min min antes"
    }

    private fun mostrarDetalhes(a: Atividade) {
        val notas = if (a.descricao.isBlank()) "" else "\n\nNotas:\n${a.descricao}"
        MaterialAlertDialogBuilder(this)
            .setTitle(a.nome)
            .setMessage(
                "Tipo: ${a.tipo}\n" +
                    "Horário: ${a.horario}\n" +
                    "Categoria: ${a.categoria}\n" +
                    "Prioridade: ${a.prioridade}\n" +
                    "Repetição: ${resumoRepeticao(a)}\n" +
                    "Lembrete: ${textoLembrete(a.lembreteMinutosAntes)}" + notas
            )
            .setNegativeButton("Fechar", null)
            .setNeutralButton("Excluir") { _, _ -> confirmarExclusao(a) }
            .setPositiveButton("Editar") { _, _ -> abrirFormularioAtividade(a) }
            .show()
    }

    private fun confirmarExclusao(atividade: Atividade) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Excluir atividade?")
            .setMessage(
                "Deseja realmente excluir \"${atividade.nome}\"?"
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ ->

                lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            banco.atividadeDao().excluir(atividade)
                        }

                        Snackbar.make(
                            findViewById(android.R.id.content),
                            "Atividade excluída",
                            Snackbar.LENGTH_LONG
                        ).setAction("Desfazer") {
                            lifecycleScope.launch {
                                withContext(Dispatchers.IO) { banco.atividadeDao().inserir(atividade) }
                                carregarAtividades()
                                NotificacoesDawning.atualizarAgendamentos(this@ActivityRotina)
                            }
                        }.show()

                        carregarAtividades()
                        NotificacoesDawning.atualizarAgendamentos(this@ActivityRotina)

                    } catch (erro: Exception) {
                        Toast.makeText(
                            this@ActivityRotina,
                            "Não foi possível excluir a atividade.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }

    private fun abrirFormularioAtividade(atividadeExistente: Atividade? = null) {
        val vista = layoutInflater.inflate(R.layout.sheet_atividade, null)
        val painel = FormularioUi.criarPainel(this, vista)

        val txtTitulo = vista.findViewById<TextView>(R.id.txtTituloSheet)
        val txtSubtitulo = vista.findViewById<TextView>(R.id.txtSubtituloSheet)
        val txtIcone = vista.findViewById<TextView>(R.id.txtIconeSheet)
        val grupoTipo = vista.findViewById<MaterialButtonToggleGroup>(R.id.grupoTipoAtividade)
        val campoNomeLayout = vista.findViewById<TextInputLayout>(R.id.campoNomeLayout)
        val campoNome = vista.findViewById<TextInputEditText>(R.id.campoNome)
        val seletorHorario = vista.findViewById<View>(R.id.seletorHorario)
        val txtHorario = vista.findViewById<TextView>(R.id.txtHorario)
        val campoCategoriaLayout = vista.findViewById<TextInputLayout>(R.id.campoCategoriaLayout)
        val campoCategoria = vista.findViewById<TextInputEditText>(R.id.campoCategoria)
        val grupoCategorias = vista.findViewById<ChipGroup>(R.id.grupoCategorias)
        val grupoPrioridade = vista.findViewById<ChipGroup>(R.id.grupoPrioridade)
        val linhaDias = vista.findViewById<LinearLayout>(R.id.linhaDias)
        val grupoAtalhosDias = vista.findViewById<ChipGroup>(R.id.grupoAtalhosDias)
        val txtResumoDias = vista.findViewById<TextView>(R.id.txtResumoDias)
        val btnMaisOpcoes = vista.findViewById<TextView>(R.id.btnMaisOpcoes)
        val blocoMaisOpcoes = vista.findViewById<View>(R.id.blocoMaisOpcoes)
        fun alternarMaisOpcoes(abrir: Boolean) {
            blocoMaisOpcoes.visibility = if (abrir) View.VISIBLE else View.GONE
            btnMaisOpcoes.text = if (abrir) "Mais opções  ▾  repetição, lembrete e notas" else "Mais opções  ▸  repetição, lembrete e notas"
        }
        btnMaisOpcoes.setOnClickListener { alternarMaisOpcoes(blocoMaisOpcoes.visibility != View.VISIBLE) }
        alternarMaisOpcoes(atividadeExistente != null)
        val grupoRecorrencia = vista.findViewById<MaterialButtonToggleGroup>(R.id.grupoRecorrencia)
        val cabecalhoDias = vista.findViewById<View>(R.id.cabecalhoDias)
        val blocoMensal = vista.findViewById<View>(R.id.blocoMensal)
        val spinnerDiaMes = vista.findViewById<Spinner>(R.id.spinnerDiaMes)
        val grupoLembrete = vista.findViewById<ChipGroup>(R.id.grupoLembreteAtividade)
        val campoDescricao = vista.findViewById<TextInputEditText>(R.id.campoDescricao)
        val btnSalvar = vista.findViewById<MaterialButton>(R.id.btnSalvarSheet)
        val btnCancelar = vista.findViewById<MaterialButton>(R.id.btnCancelarSheet)

        if (atividadeExistente != null) {
            txtTitulo.text = "Editar atividade"
            txtSubtitulo.text = "Ajuste os detalhes e salve"
            btnSalvar.text = "Atualizar atividade"
        }

        campoNome.setText(atividadeExistente?.nome ?: "")
        campoDescricao.setText(atividadeExistente?.descricao ?: "")
        campoCategoria.setText(atividadeExistente?.categoria ?: "")

        // Tipo (Hábito / Tarefa)
        var tipoSelecionado = atividadeExistente?.tipo ?: "Hábito"
        grupoTipo.check(if (tipoSelecionado == "Tarefa") R.id.btnTipoTarefa else R.id.btnTipoHabito)
        txtIcone.text = if (tipoSelecionado == "Tarefa") "✅" else "🌱"
        grupoTipo.addOnButtonCheckedListener { _, id, marcado ->
            if (!marcado) return@addOnButtonCheckedListener
            tipoSelecionado = if (id == R.id.btnTipoTarefa) "Tarefa" else "Hábito"
            txtIcone.text = if (tipoSelecionado == "Tarefa") "✅" else "🌱"
            FormularioUi.vibrarLeve(grupoTipo)
        }

        // Horário
        var horario = atividadeExistente?.horario ?: "07:30"
        txtHorario.text = horario
        seletorHorario.setOnClickListener {
            FormularioUi.escolherHorario(this, horario) {
                horario = it
                txtHorario.text = it
            }
        }

        // Categorias sugeridas
        val sugestoes = listOf(
            "📚 Estudos" to "Estudos",
            "💪 Saúde" to "Saúde",
            "💼 Trabalho" to "Trabalho",
            "🏠 Casa" to "Casa",
            "🎮 Lazer" to "Lazer",
            "✨ Pessoal" to "Pessoal"
        )
        sugestoes.forEach { (rotulo, valor) ->
            val chip = FormularioUi.criarChip(this, rotulo)
            chip.isChecked = campoCategoria.text?.toString().equals(valor, ignoreCase = true)
            chip.setOnClickListener {
                campoCategoria.setText(valor)
                campoCategoria.setSelection(valor.length)
                campoCategoriaLayout.error = null
            }
            grupoCategorias.addView(chip)
        }
        campoCategoria.doAfterTextChanged { texto ->
            campoCategoriaLayout.error = null
            val atual = texto?.toString()?.trim().orEmpty()
            sugestoes.forEachIndexed { indice, (_, valor) ->
                (grupoCategorias.getChildAt(indice) as? Chip)?.isChecked = atual.equals(valor, ignoreCase = true)
            }
        }

        // Prioridade
        val prioridades = listOf(
            "Baixa" to cor(R.color.prioridade_baixa),
            "Média" to cor(R.color.prioridade_media),
            "Alta" to cor(R.color.prioridade_alta)
        )
        var prioridadeSelecionada = atividadeExistente?.prioridade ?: "Média"
        prioridades.forEach { (nome, corPonto) ->
            val chip = FormularioUi.criarChip(this, nome, corPonto)
            chip.isChecked = nome == prioridadeSelecionada
            chip.setOnClickListener {
                prioridadeSelecionada = nome
                FormularioUi.vibrarLeve(chip)
            }
            grupoPrioridade.addView(chip)
        }

        // Dias da semana (1 = segunda ... 7 = domingo)
        val iniciais = listOf("S", "T", "Q", "Q", "S", "S", "D")
        val nomesDias = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
        val selecionados = atividadeExistente?.diasSemana?.split(",")?.toSet()
            ?: setOf("1", "2", "3", "4", "5", "6", "7")

        val chipsDias = iniciais.mapIndexed { indice, letra ->
            FormularioUi.criarChipDia(this, letra).apply {
                isChecked = (indice + 1).toString() in selecionados
                contentDescription = nomesDias[indice]
            }
        }

        fun atualizarResumoDias() {
            val ativos = chipsDias.mapIndexedNotNull { i, c -> if (c.isChecked) i + 1 else null }.toSet()
            txtResumoDias.text = when {
                ativos.size == 7 -> "Todos os dias"
                ativos == (1..5).toSet() -> "Dias úteis"
                ativos == setOf(6, 7) -> "Fins de semana"
                ativos.isEmpty() -> "Nenhum dia"
                else -> ativos.sorted().joinToString(", ") { nomesDias[it - 1] }
            }
        }

        chipsDias.forEachIndexed { indice, chip ->
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            if (indice > 0) params.marginStart = 6.dp()
            chip.setOnCheckedChangeListener { _, _ -> atualizarResumoDias() }
            linhaDias.addView(chip, params)
        }
        atualizarResumoDias()

        listOf(
            "Todos" to (1..7).toSet(),
            "Dias úteis" to (1..5).toSet(),
            "Fim de semana" to setOf(6, 7)
        ).forEach { (rotulo, dias) ->
            val chip = FormularioUi.criarChip(this, rotulo)
            chip.isCheckable = false
            chip.setOnClickListener {
                chipsDias.forEachIndexed { i, c -> c.isChecked = (i + 1) in dias }
                FormularioUi.vibrarLeve(chip)
            }
            grupoAtalhosDias.addView(chip)
        }

        // Recorrência semanal / mensal (RF14)
        spinnerDiaMes.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, (1..31).map { it.toString() }
        )
        spinnerDiaMes.setSelection(
            (atividadeExistente?.diaMes ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)).coerceIn(1, 31) - 1
        )
        var recorrencia = atividadeExistente?.recorrencia ?: "semanal"
        fun aplicarRecorrencia() {
            val mensal = recorrencia == "mensal"
            blocoMensal.visibility = if (mensal) View.VISIBLE else View.GONE
            val visSemanal = if (mensal) View.GONE else View.VISIBLE
            cabecalhoDias.visibility = visSemanal
            linhaDias.visibility = visSemanal
            grupoAtalhosDias.visibility = visSemanal
        }
        grupoRecorrencia.check(if (recorrencia == "mensal") R.id.btnRecMensal else R.id.btnRecSemanal)
        aplicarRecorrencia()
        grupoRecorrencia.addOnButtonCheckedListener { _, id, marcado ->
            if (!marcado) return@addOnButtonCheckedListener
            recorrencia = if (id == R.id.btnRecMensal) "mensal" else "semanal"
            aplicarRecorrencia()
        }

        // Lembrete antecipado (RF29)
        var lembreteSelecionado: Int? = atividadeExistente?.lembreteMinutosAntes
        listOf<Pair<String, Int?>>(
            "Nenhum" to null, "5 min" to 5, "10 min" to 10,
            "15 min" to 15, "30 min" to 30, "1 hora" to 60
        ).forEach { (rotulo, minutos) ->
            val chip = FormularioUi.criarChip(this, rotulo)
            chip.isChecked = minutos == lembreteSelecionado
            chip.setOnClickListener { lembreteSelecionado = minutos }
            grupoLembrete.addView(chip)
        }

        campoNome.doAfterTextChanged { campoNomeLayout.error = null }
        btnCancelar.setOnClickListener { painel.dismiss() }

        btnSalvar.setOnClickListener { botao ->
            val nomeTexto = campoNome.text?.toString()?.trim().orEmpty()
            val categoriaTexto = campoCategoria.text?.toString()?.trim().orEmpty()
            val diasTexto = chipsDias.mapIndexedNotNull { i, c -> if (c.isChecked) (i + 1).toString() else null }
                .joinToString(",")

            if (nomeTexto.isBlank()) {
                campoNomeLayout.error = "Dê um nome à atividade"
                vista.findViewById<androidx.core.widget.NestedScrollView>(R.id.scrollSheet)?.smoothScrollTo(0, 0)
                Toast.makeText(this, "Dê um nome à atividade.", Toast.LENGTH_SHORT).show()
                campoNome.requestFocus()
                return@setOnClickListener
            }
            if (categoriaTexto.isBlank()) {
                campoCategoriaLayout.error = "Escolha ou digite uma categoria"
                vista.findViewById<androidx.core.widget.NestedScrollView>(R.id.scrollSheet)?.smoothScrollTo(0, campoCategoriaLayout.top)
                Toast.makeText(this, "Escolha ou digite uma categoria.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (recorrencia == "semanal" && diasTexto.isBlank()) {
                alternarMaisOpcoes(true)
                Toast.makeText(this, "Selecione pelo menos um dia da semana.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val registro = Atividade(
                id = atividadeExistente?.id ?: 0,
                nome = nomeTexto,
                horario = horario,
                categoria = categoriaTexto,
                descricao = campoDescricao.text?.toString()?.trim().orEmpty(),
                prioridade = prioridadeSelecionada,
                tipo = tipoSelecionado,
                diasSemana = diasTexto.ifBlank { "1,2,3,4,5,6,7" },
                ativa = atividadeExistente?.ativa ?: true,
                recorrencia = recorrencia,
                diaMes = (spinnerDiaMes.selectedItemPosition + 1).coerceIn(1, 31),
                lembreteMinutosAntes = lembreteSelecionado
            )
            botao.isEnabled = false
            FormularioUi.vibrarLeve(botao)
            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        if (atividadeExistente == null) banco.atividadeDao().inserir(registro)
                        else banco.atividadeDao().atualizar(registro)
                    }
                    painel.dismiss()
                    carregarAtividades()
                    NotificacoesDawning.atualizarAgendamentos(this@ActivityRotina)
                    Snackbar.make(
                        findViewById(android.R.id.content),
                        if (atividadeExistente == null) "Atividade criada ✨" else "Atividade atualizada",
                        Snackbar.LENGTH_SHORT
                    ).show()
                } catch (erro: Exception) {
                    botao.isEnabled = true
                    android.util.Log.e("Dawning", "Erro ao salvar atividade", erro)
                    Toast.makeText(this@ActivityRotina, "Não foi possível salvar a atividade: ${erro.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

        painel.show()
        if (atividadeExistente == null) campoNome.requestFocus()
    }

    private fun atualizarProgresso(
        atividades: List<ItemAtividade>
    ) {
        val total = atividades.size
        val concluidas = atividades.count { it.concluida }

        val porcentagem = if (total == 0) {
            0
        } else {
            (concluidas * 100) / total
        }

        txtResumoRotina.text =
            "$concluidas de $total atividades concluídas"

        txtPorcentagemRotina.text = "$porcentagem%"

        val parametrosBarra =
            barraProgressoRotina.layoutParams as LinearLayout.LayoutParams

        parametrosBarra.weight = porcentagem.toFloat()
        barraProgressoRotina.layoutParams = parametrosBarra

        val parametrosRestante =
            barraProgressoRestante.layoutParams as LinearLayout.LayoutParams

        parametrosRestante.weight = (100 - porcentagem).toFloat()
        barraProgressoRestante.layoutParams = parametrosRestante
    }

    private fun Int.dp(): Int {
        return (
                this * resources.displayMetrics.density
                ).toInt()
    }
}
