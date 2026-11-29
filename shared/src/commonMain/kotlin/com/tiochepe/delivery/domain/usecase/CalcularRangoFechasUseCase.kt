@file:OptIn(ExperimentalTime::class)

package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.model.RangoFechas
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Convierte el filtro del admin en un rango [desde, hasta) de fechaCreacion.
 * Los dias se cuentan en la zona horaria del telefono (Peru: UTC-5).
 */
class CalcularRangoFechasUseCase(
    private val zona: TimeZone = TimeZone.currentSystemDefault(),
    private val reloj: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    /**
     * Para PERSONALIZADO se usan [desde] y [hasta] (ambos incluidos);
     * devuelve null si faltan o si hasta es anterior a desde.
     */
    operator fun invoke(
        filtro: FiltroReporte,
        desde: LocalDate? = null,
        hasta: LocalDate? = null
    ): RangoFechas? {
        val hoy = Instant.fromEpochMilliseconds(reloj()).toLocalDateTime(zona).date
        val manana = hoy.plus(1, DateTimeUnit.DAY)
        return when (filtro) {
            FiltroReporte.HOY -> rango(hoy, manana)
            FiltroReporte.ULTIMOS_7_DIAS -> rango(hoy.minus(6, DateTimeUnit.DAY), manana)
            FiltroReporte.ESTE_MES -> rango(LocalDate(hoy.year, hoy.month, 1), manana)
            FiltroReporte.PERSONALIZADO -> {
                if (desde == null || hasta == null || hasta < desde) null
                else rango(desde, hasta.plus(1, DateTimeUnit.DAY))
            }
        }
    }

    /** Dia local de un instante, para mostrar el rango en pantalla y en el CSV. */
    fun fechaLocal(millis: Long): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zona).date

    private fun rango(desdeIncluido: LocalDate, hastaExcluido: LocalDate) = RangoFechas(
        desdeMillis = desdeIncluido.atStartOfDayIn(zona).toEpochMilliseconds(),
        hastaMillis = hastaExcluido.atStartOfDayIn(zona).toEpochMilliseconds()
    )

    companion object {
        /** El DateRangePicker de Material3 entrega la medianoche UTC del dia elegido. */
        fun fechaDesdeSelector(utcMillis: Long): LocalDate =
            Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date
    }
}
