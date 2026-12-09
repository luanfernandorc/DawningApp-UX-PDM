package com.example.dawningapp

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import java.util.Date
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Utilitários visuais compartilhados pelos formulários do Dawning
 * (painéis inferiores, chips, seletores de data e hora).
 */
object FormularioUi {

    private val localeBr = Locale("pt", "BR")

    fun fonte(activity: AppCompatActivity, negrito: Boolean): Typeface =
        ResourcesCompat.getFont(
            activity,
            if (negrito) R.font.poppins_bold else R.font.poppins_regular
        ) ?: Typeface.DEFAULT

    /** Cria um painel inferior já expandido, com teclado empurrando o conteúdo. */
    fun criarPainel(activity: AppCompatActivity, conteudo: View): BottomSheetDialog {
        val painel = BottomSheetDialog(activity)
        painel.setContentView(conteudo)
        painel.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        painel.behavior.skipCollapsed = true
        painel.setOnShowListener {
            val folha = painel.findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            folha?.layoutParams?.height = ViewGroup.LayoutParams.WRAP_CONTENT
            painel.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        return painel
    }

    fun criarChip(
        activity: AppCompatActivity,
        texto: String,
        corPonto: Int? = null
    ): Chip {
        val chip = LayoutInflater.from(activity)
            .inflate(R.layout.item_chip, null, false) as Chip
        chip.text = texto
        chip.id = View.generateViewId()
        if (corPonto != null) {
            chip.chipIcon = ContextCompat.getDrawable(activity, R.drawable.ic_ponto)
            chip.chipIconTint = ColorStateList.valueOf(corPonto)
            chip.chipIconSize = 10f * activity.resources.displayMetrics.density
            chip.iconStartPadding = 6f * activity.resources.displayMetrics.density
        } else {
            chip.isChipIconVisible = false
        }
        return chip
    }

    fun criarChipDia(activity: AppCompatActivity, texto: String): Chip {
        val chip = LayoutInflater.from(activity)
            .inflate(R.layout.item_chip_dia, null, false) as Chip
        chip.text = texto
        chip.id = View.generateViewId()
        chip.isChipIconVisible = false
        return chip
    }

    fun corPrioridade(context: Context, prioridade: String): Int = context.cor(
        when (prioridade) {
            "Alta" -> R.color.prioridade_alta
            "Baixa" -> R.color.prioridade_baixa
            else -> R.color.prioridade_media
        }
    )

    /** Cartãozinho retangular arredondado, com fundo translúcido na cor [corBase]. */
    fun criarTag(activity: AppCompatActivity, texto: String, corBase: Int): TextView {
        val d = activity.resources.displayMetrics.density
        return TextView(activity).apply {
            text = texto
            textSize = 12f
            setTextColor(corBase)
            typeface = fonte(activity, true)
            setPadding((8 * d).toInt(), (3 * d).toInt(), (8 * d).toInt(), (3 * d).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 8 * d
                setColor(ColorUtils.setAlphaComponent(corBase, 38))
            }
        }
    }

    /** RF32 - atividade não concluída cujo horário já passou. */
    fun atrasada(data: String, horario: String): Boolean {
        val agora = Date()
        val hoje = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(agora)
        val hora = SimpleDateFormat("HH:mm", Locale.getDefault()).format(agora)
        return data < hoje || (data == hoje && horario < hora)
    }

    fun vibrarLeve(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    /** "2026-12-02" -> "Qua, 2 de dez." (e "Hoje"/"Amanhã" quando aplicável) */
    fun dataAmigavel(data: String): String {
        val cal = paraCalendario(data) ?: return data
        val hoje = Calendar.getInstance()
        val amanha = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val base = SimpleDateFormat("EEE, d 'de' MMM", localeBr).format(cal.time)
            .replaceFirstChar { it.uppercase() }
        return when {
            mesmoDia(cal, hoje) -> "Hoje · ${SimpleDateFormat("d MMM", localeBr).format(cal.time)}"
            mesmoDia(cal, amanha) -> "Amanhã · ${SimpleDateFormat("d MMM", localeBr).format(cal.time)}"
            else -> base
        }
    }

    fun paraCalendario(data: String): Calendar? {
        val partes = data.split("-").mapNotNull { it.toIntOrNull() }
        if (partes.size != 3) return null
        return Calendar.getInstance().apply {
            clear()
            set(partes[0], partes[1] - 1, partes[2])
        }
    }

    fun formatarData(cal: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)

    private fun mesmoDia(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    /** Abre o calendário Material. Data no formato yyyy-MM-dd. */
    fun escolherData(
        activity: AppCompatActivity,
        titulo: String,
        dataAtual: String,
        apenasFuturo: Boolean = false,
        aoEscolher: (String) -> Unit
    ) {
        val utc = TimeZone.getTimeZone("UTC")
        val selecao = paraCalendario(dataAtual)?.let { local ->
            Calendar.getInstance(utc).apply {
                clear()
                set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        } ?: MaterialDatePicker.todayInUtcMilliseconds()

        val construtor = MaterialDatePicker.Builder.datePicker()
            .setTitleText(titulo)
            .setSelection(selecao)
            .setPositiveButtonText("Confirmar")
            .setNegativeButtonText("Cancelar")

        if (apenasFuturo) {
            construtor.setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setStart(MaterialDatePicker.todayInUtcMilliseconds())
                    .setValidator(
                        com.google.android.material.datepicker.DateValidatorPointForward.now()
                    )
                    .build()
            )
        }

        val seletor = construtor.build()
        seletor.addOnPositiveButtonClickListener { millis ->
            val formato = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            formato.timeZone = utc
            aoEscolher(formato.format(millis))
        }
        seletor.show(activity.supportFragmentManager, "seletor_data")
    }

    /** Abre o relógio Material. Horário no formato HH:mm. */
    fun escolherHorario(
        activity: AppCompatActivity,
        horarioAtual: String,
        aoEscolher: (String) -> Unit
    ) {
        val partes = horarioAtual.split(":").mapNotNull { it.toIntOrNull() }
        val hora = partes.getOrNull(0)?.coerceIn(0, 23) ?: 8
        val minuto = partes.getOrNull(1)?.coerceIn(0, 59) ?: 0

        val seletor = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(hora)
            .setMinute(minuto)
            .setTitleText("Escolha o horário")
            .setPositiveButtonText("Confirmar")
            .setNegativeButtonText("Cancelar")
            .build()

        seletor.addOnPositiveButtonClickListener {
            aoEscolher(String.format(Locale.US, "%02d:%02d", seletor.hour, seletor.minute))
        }
        seletor.show(activity.supportFragmentManager, "seletor_horario")
    }
}
