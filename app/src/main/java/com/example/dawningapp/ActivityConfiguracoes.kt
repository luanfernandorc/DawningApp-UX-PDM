package com.example.dawningapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.room.withTransaction
import com.example.dawningapp.data.AdiamentoAtividade
import com.example.dawningapp.data.Atividade
import com.example.dawningapp.data.ConclusaoAtividade
import com.example.dawningapp.data.DawningDatabase
import com.example.dawningapp.data.Evento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ActivityConfiguracoes : AppCompatActivity() {

    private lateinit var banco: DawningDatabase
    private lateinit var navInicio: TextView
    private lateinit var navRotina: TextView
    private lateinit var navCalendario: TextView
    private lateinit var navConfiguracoes: TextView
    private lateinit var switchRotina: SwitchCompat
    private lateinit var switchEventos: SwitchCompat
    private lateinit var switchSom: SwitchCompat
    private lateinit var switchTema: SwitchCompat
    private lateinit var switchAtrasadas: SwitchCompat
    private lateinit var spinnerVisao: Spinner
    private lateinit var spinnerPrimeiroDia: Spinner
    private lateinit var txtPermissao: TextView

    private val solicitarPermissao = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
        atualizarStatusPermissao()
        if (concedida) NotificacoesDawning.atualizarAgendamentos(this)
        Toast.makeText(this, if (concedida) "Permissão concedida." else "Permissão não concedida.", Toast.LENGTH_SHORT).show()
    }
    private val criarBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) exportarBackup(uri)
    }
    private val selecionarBackup = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) importarBackup(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val temaEscuro = getSharedPreferences("dawning_preferencias", MODE_PRIVATE).getBoolean("tema_escuro", false)
        AppCompatDelegate.setDefaultNightMode(if (temaEscuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_configuracoes)
        banco = DawningDatabase.getDatabase(this)
        navInicio = findViewById(R.id.navInicio)
        navRotina = findViewById(R.id.navRotina)
        navCalendario = findViewById(R.id.navCalendario)
        navConfiguracoes = findViewById(R.id.navConfiguracoes)
        switchRotina = findViewById(R.id.switchNotificacoesRotina)
        switchEventos = findViewById(R.id.switchNotificacoesEventos)
        switchSom = findViewById(R.id.switchSomNotificacoes)
        switchTema = findViewById(R.id.switchTemaEscuro)
        switchAtrasadas = findViewById(R.id.switchAtrasadas)
        spinnerVisao = findViewById(R.id.spinnerVisaoCalendario)
        spinnerPrimeiroDia = findViewById(R.id.spinnerPrimeiroDia)
        txtPermissao = findViewById(R.id.txtStatusPermissao)

        configurarNavegacao()
        configurarPreferencias()
        configurarDados()
        atualizarStatusPermissao()
        NotificacoesDawning.criarCanais(this)
        exibirVersao()
    }

    private fun configurarNavegacao() {
        navInicio.setOnClickListener { abrir(MainActivity::class.java) }
        navRotina.setOnClickListener { abrir(ActivityRotina::class.java) }
        navCalendario.setOnClickListener { abrir(ActivityCalendario::class.java) }
        navConfiguracoes.setOnClickListener { }
    }
    private fun abrir(tela: Class<*>) { startActivity(Intent(this, tela)); finish() }

    private fun configurarPreferencias() {
        switchRotina.isChecked = PreferenciasDawning.ativado(this, PreferenciasDawning.NOTIFICAR_ROTINA)
        switchEventos.isChecked = PreferenciasDawning.ativado(this, PreferenciasDawning.NOTIFICAR_EVENTOS)
        switchSom.isChecked = PreferenciasDawning.ativado(this, PreferenciasDawning.SOM_NOTIFICACOES)
        switchTema.isChecked = prefs().getBoolean("tema_escuro", false)
        switchAtrasadas.isChecked = PreferenciasDawning.ativado(this, PreferenciasDawning.NOTIFICAR_ATRASADAS)
        switchAtrasadas.setOnCheckedChangeListener { _, v -> PreferenciasDawning.salvar(this, PreferenciasDawning.NOTIFICAR_ATRASADAS, v); NotificacoesDawning.atualizarAgendamentos(this) }
        spinnerVisao.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Mensal", "Semanal"))
        spinnerVisao.setSelection(if (prefs().getString("visao_calendario", "mes") == "semana") 1 else 0)
        spinnerVisao.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs().edit().putString("visao_calendario", if (position == 1) "semana" else "mes").apply()
            }
        }

        val dias = listOf("Segunda-feira", "Domingo")
        spinnerPrimeiroDia.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, dias)
        spinnerPrimeiroDia.setSelection(if (prefs().getString("primeiro_dia", "segunda") == "domingo") 1 else 0)

        switchRotina.setOnCheckedChangeListener { _, v -> PreferenciasDawning.salvar(this, PreferenciasDawning.NOTIFICAR_ROTINA, v); NotificacoesDawning.atualizarAgendamentos(this) }
        switchEventos.setOnCheckedChangeListener { _, v -> PreferenciasDawning.salvar(this, PreferenciasDawning.NOTIFICAR_EVENTOS, v); NotificacoesDawning.atualizarAgendamentos(this) }
        switchSom.setOnCheckedChangeListener { _, v -> PreferenciasDawning.salvar(this, PreferenciasDawning.SOM_NOTIFICACOES, v) }
        switchTema.setOnCheckedChangeListener { _, escuro ->
            prefs().edit().putBoolean("tema_escuro", escuro).apply()
            AppCompatDelegate.setDefaultNightMode(if (escuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
        spinnerPrimeiroDia.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs().edit().putString("primeiro_dia", if (position == 1) "domingo" else "segunda").apply()
            }
        }

        configurarFiltro(R.id.filtroTarefa, "filtro_tarefa")
        configurarFiltro(R.id.filtroEvento, "filtro_evento")
        configurarFiltro(R.id.filtroAnotacao, "filtro_anotacao")
        configurarFiltro(R.id.filtroLembrete, "filtro_lembrete")
        findViewById<TextView>(R.id.btnPermissaoNotificacoes).setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) solicitarPermissao.launch(Manifest.permission.POST_NOTIFICATIONS)
            else Toast.makeText(this, "A permissão já está disponível para o aplicativo.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun configurarFiltro(id: Int, chave: String) {
        val controle = findViewById<SwitchCompat>(id)
        controle.isChecked = prefs().getBoolean(chave, true)
        controle.setOnCheckedChangeListener { _, marcado -> prefs().edit().putBoolean(chave, marcado).apply() }
    }

    private fun configurarDados() {
        findViewById<TextView>(R.id.btnExportarDados).setOnClickListener { criarBackup.launch("dawning_backup.json") }
        findViewById<TextView>(R.id.btnImportarDados).setOnClickListener { selecionarBackup.launch("application/json") }
        findViewById<TextView>(R.id.btnApagarDados).setOnClickListener {
            MaterialAlertDialogBuilder(this).setTitle("Apagar todos os dados?")
                .setMessage("Esta ação apagará atividades, adiamentos, conclusões e compromissos salvos neste dispositivo. Não pode ser desfeita. Recomendamos exportar um backup antes.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Apagar tudo") { _, _ -> apagarDados() }.show()
        }
    }

    private fun exportarBackup(uri: Uri) {
        lifecycleScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    val atividades = banco.atividadeDao().listarTodas()
                    val eventos = banco.eventoDao().listarTodos()
                    val conclusoes = banco.conclusaoAtividadeDao().listarTodas()
                    val adiamentos = banco.adiamentoAtividadeDao().listarTodos()
                    JSONObject().apply {
                        put("app", "Dawning")
                        put("backupVersion", 1)
                        put("preferencias", JSONObject().apply {
                            val p = prefs()
                            put("tema_escuro", p.getBoolean("tema_escuro", false))
                            put("primeiro_dia", p.getString("primeiro_dia", "segunda"))
                            put("visao_calendario", p.getString("visao_calendario", "mes"))
                            listOf("filtro_tarefa", "filtro_evento", "filtro_anotacao", "filtro_lembrete").forEach { chave -> put(chave, p.getBoolean(chave, true)) }
                        })
                        put("atividades", JSONArray().apply { atividades.forEach { a -> put(JSONObject().apply {
                            put("id", a.id); put("nome", a.nome); put("horario", a.horario); put("categoria", a.categoria); put("descricao", a.descricao); put("prioridade", a.prioridade); put("tipo", a.tipo); put("diasSemana", a.diasSemana); put("ativa", a.ativa); put("recorrencia", a.recorrencia); put("diaMes", a.diaMes); put("lembreteMinutosAntes", a.lembreteMinutosAntes ?: JSONObject.NULL)
                        }) } })
                        put("eventos", JSONArray().apply { eventos.forEach { e -> put(JSONObject().apply {
                            put("id", e.id); put("titulo", e.titulo); put("descricao", e.descricao); put("data", e.data); put("horario", e.horario); put("tipo", e.tipo); if (e.lembreteMinutosAntes != null) put("lembreteMinutosAntes", e.lembreteMinutosAntes) else put("lembreteMinutosAntes", JSONObject.NULL)
                        }) } })
                        put("conclusoes", JSONArray().apply { conclusoes.forEach { c -> put(JSONObject().apply { put("id", c.id); put("atividadeId", c.atividadeId); put("data", c.data); put("concluida", c.concluida) }) } })
                        put("adiamentos", JSONArray().apply { adiamentos.forEach { a -> put(JSONObject().apply { put("atividadeId", a.atividadeId); put("dataOriginal", a.dataOriginal); put("dataNova", a.dataNova) }) } })
                    }.toString(2)
                }
                withContext(Dispatchers.IO) { contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } ?: error("Não foi possível criar o arquivo.") }
                Toast.makeText(this@ActivityConfiguracoes, "Backup exportado com sucesso.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) { Toast.makeText(this@ActivityConfiguracoes, "Falha ao exportar: ${e.message}", Toast.LENGTH_LONG).show() }
        }
    }

    private fun importarBackup(uri: Uri) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val conteudo = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Arquivo não pôde ser lido.")
                    val raiz = JSONObject(conteudo)
                    require(raiz.optString("app") == "Dawning" && raiz.optInt("backupVersion") == 1) { "Arquivo não é um backup Dawning compatível." }
                    val atividadesJson = raiz.getJSONArray("atividades")
                    val eventosJson = raiz.getJSONArray("eventos")
                    val conclusoesJson = raiz.getJSONArray("conclusoes")
                    val adiamentosJson = raiz.optJSONArray("adiamentos") ?: JSONArray()
                    val atividades = (0 until atividadesJson.length()).map { i -> atividadesJson.getJSONObject(i).let { Atividade(it.getInt("id"), it.getString("nome"), it.getString("horario"), it.getString("categoria"), it.optString("descricao", ""), it.optString("prioridade", "Média"), it.optString("tipo", "Hábito"), it.optString("diasSemana", "1,2,3,4,5,6,7"), it.optBoolean("ativa", true), it.optString("recorrencia", "semanal"), it.optInt("diaMes", 1), if (it.isNull("lembreteMinutosAntes")) null else it.optInt("lembreteMinutosAntes")) } }
                    val eventos = (0 until eventosJson.length()).map { i -> eventosJson.getJSONObject(i).let { Evento(it.getInt("id"), it.getString("titulo"), it.optString("descricao", ""), it.getString("data"), it.getString("horario"), it.optString("tipo", "Evento"), if (it.isNull("lembreteMinutosAntes")) null else it.getInt("lembreteMinutosAntes")) } }
                    val conclusoes = (0 until conclusoesJson.length()).map { i -> conclusoesJson.getJSONObject(i).let { ConclusaoAtividade(it.getInt("atividadeId"), it.getString("data"), it.getBoolean("concluida"), it.getInt("id")) } }
                    val adiamentos = (0 until adiamentosJson.length()).map { i -> adiamentosJson.getJSONObject(i).let { AdiamentoAtividade(atividadeId = it.getInt("atividadeId"), dataOriginal = it.getString("dataOriginal"), dataNova = it.getString("dataNova")) } }
                    require(atividades.all { it.nome.isNotBlank() && it.horario.matches(Regex("([01]\\d|2[0-3]):[0-5]\\d")) }) { "Há atividades inválidas no backup." }
                    require(eventos.all { it.titulo.isNotBlank() && it.data.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }) { "Há compromissos inválidos no backup." }
                    require(conclusoes.all { c -> atividades.any { it.id == c.atividadeId } }) { "O backup possui conclusões sem atividade correspondente." }
                    require(adiamentos.all { a -> atividades.any { it.id == a.atividadeId } }) { "O backup possui adiamentos sem atividade correspondente." }
                    banco.withTransaction {
                        banco.adiamentoAtividadeDao().listarTodos().forEach { banco.adiamentoAtividadeDao().excluirDaAtividade(it.atividadeId) }
                        banco.conclusaoAtividadeDao().excluirTodas(); banco.eventoDao().excluirTodas(); banco.atividadeDao().excluirTodas()
                        atividades.forEach { banco.atividadeDao().inserir(it) }
                        eventos.forEach { banco.eventoDao().inserir(it) }
                        conclusoes.forEach { banco.conclusaoAtividadeDao().salvar(it) }
                        adiamentos.forEach { banco.adiamentoAtividadeDao().salvar(it) }
                    }
                    val preferencias = raiz.optJSONObject("preferencias")
                    if (preferencias != null) {
                        val editor = prefs().edit()
                        editor.putBoolean("tema_escuro", preferencias.optBoolean("tema_escuro", false))
                        editor.putString("primeiro_dia", preferencias.optString("primeiro_dia", "segunda"))
                        editor.putString("visao_calendario", preferencias.optString("visao_calendario", "mes"))
                        listOf("filtro_tarefa", "filtro_evento", "filtro_anotacao", "filtro_lembrete").forEach { chave -> editor.putBoolean(chave, preferencias.optBoolean(chave, true)) }
                        editor.apply()
                    }
                }
                val temaEscuro = prefs().getBoolean("tema_escuro", false)
                AppCompatDelegate.setDefaultNightMode(if (temaEscuro) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
                NotificacoesDawning.atualizarAgendamentos(this@ActivityConfiguracoes)
                Toast.makeText(this@ActivityConfiguracoes, "Backup importado. Os dados atuais foram substituídos.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) { Toast.makeText(this@ActivityConfiguracoes, "Backup não importado: ${e.message}", Toast.LENGTH_LONG).show() }
        }
    }

    private fun apagarDados() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { banco.withTransaction { banco.adiamentoAtividadeDao().listarTodos().forEach { banco.adiamentoAtividadeDao().excluirDaAtividade(it.atividadeId) }; banco.conclusaoAtividadeDao().excluirTodas(); banco.eventoDao().excluirTodas(); banco.atividadeDao().excluirTodas() } }
                NotificacoesDawning.atualizarAgendamentos(this@ActivityConfiguracoes)
                Toast.makeText(this@ActivityConfiguracoes, "Todos os dados foram apagados.", Toast.LENGTH_LONG).show()
            } catch (e: Exception) { Toast.makeText(this@ActivityConfiguracoes, "Não foi possível apagar os dados.", Toast.LENGTH_LONG).show() }
        }
    }

    private fun exibirVersao() {
        val versao = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0" } catch (_: Exception) { "2.0" }
        findViewById<TextView>(R.id.txtSobreApp).text = "Dawning • versão $versao\nAplicativo de organização de rotina, tarefas e compromissos.\n\nEquipe de desenvolvimento\nLuan F.\nJoão Davi\nArthur Pereira\nArthur Neres\nLuca S.\n\n3º ano — Técnico em Informática\nIFNMG • Início e entrega: 15/11/2026\n\nContato: dawning.apps@gmail.com"
    }

    private fun atualizarStatusPermissao() {
        val concedida = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        txtPermissao.text = if (concedida) "Permissão concedida. O Dawning pode exibir notificações." else "Permissão não concedida. Autorize para receber os lembretes."
    }

    private fun prefs() = getSharedPreferences("dawning_preferencias", MODE_PRIVATE)

    override fun onResume() {
        super.onResume()
        if (::txtPermissao.isInitialized) { atualizarStatusPermissao(); NotificacoesDawning.atualizarAgendamentos(this) }
    }
}
