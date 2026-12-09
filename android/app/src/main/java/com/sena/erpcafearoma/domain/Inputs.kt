package com.sena.erpcafearoma.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

object Inputs {
    val units = listOf("unidad", "gramo", "kilogramo", "litro", "mililitro", "paquete")
    val payments = listOf("EFECTIVO", "TARJETA", "TRANSFERENCIA")
    val documentTypes = listOf("CC", "CE", "NIT", "PASAPORTE")
    private val emailPattern = Regex("^[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+$")
    private val codePattern = Regex("[A-Z0-9][A-Z0-9-]*")
    private val amountPattern = Regex("-?[0-9]{1,10}(?:[.,][0-9]{1,2})?")

    fun text(raw: String, name: String, max: Int, required: Boolean = true): String {
        val clean = raw.trim()
        require(clean.length <= max && (clean.isNotEmpty() || !required) &&
            clean.none { it.isISOControl() }) { "Revise $name. El máximo es de $max caracteres." }
        return clean
    }

    fun email(raw: String, required: Boolean = true): String {
        val clean = text(raw, "el correo electrónico", 120, required).lowercase(Locale.ROOT)
        require(clean.isEmpty() || emailPattern.matches(clean)) { "Indique un correo electrónico válido." }
        return clean
    }

    fun password(raw: String): String {
        require(raw.length >= 8 && raw.isNotBlank() && raw.toByteArray(Charsets.UTF_8).size <= 72) {
            "La contraseña requiere al menos 8 caracteres y hasta 72 bytes."
        }
        return raw
    }

    fun identifier(raw: String, name: String, max: Int): String {
        val clean = text(raw, name, max).uppercase(Locale.ROOT)
        require(codePattern.matches(clean)) { "Use letras, números y guiones en $name." }
        return clean
    }

    fun citizenId(raw: String): String = raw.trim().also {
        require(Regex("[0-9]{6,10}").matches(it)) { "La cédula debe tener entre 6 y 10 dígitos." }
    }

    fun productCode(raw: String): String = raw.trim().also {
        require(Regex("[A-Za-z0-9-]{1,30}").matches(it)) { "Ingrese un código de 1 a 30 letras, números o guiones." }
    }

    fun amount(raw: String, name: String, minimum: BigDecimal? = BigDecimal.ZERO): BigDecimal {
        val clean = raw.trim()
        require(amountPattern.matches(clean)) { "Revise $name. Use hasta dos decimales." }
        val value = BigDecimal(clean.replace(',', '.'))
        require(minimum == null || value >= minimum) {
            if (minimum == BigDecimal.ZERO) "$name debe ser mayor o igual a cero."
            else "$name debe ser mayor que cero."
        }
        return value
    }

    fun date(raw: String, name: String): LocalDate {
        val parsed = runCatching { LocalDate.parse(raw.trim()) }.getOrNull()
        require(parsed != null && parsed.year in 1900..9998) { "Indique $name en formato AAAA-MM-DD." }
        return parsed
    }

    fun birthDate(raw: String, today: LocalDate = LocalDate.now()): LocalDate =
        date(raw, "la fecha de nacimiento").also {
            require(!it.isAfter(today)) { "La fecha de nacimiento no puede ser futura." }
        }

    fun period(from: LocalDate, to: LocalDate) {
        require(!from.isAfter(to) && ChronoUnit.DAYS.between(from, to) <= 366 &&
            from.year >= 1900 && to.year <= 9998) { "Indique un período válido de hasta 366 días." }
    }
}

data class ProductInput(
    val categoryId: Long, val code: String, val name: String, val description: String,
    val unit: String, val price: BigDecimal, val minimum: BigDecimal, val active: Boolean
) {
    init {
        require(categoryId > 0 && unit in Inputs.units) { "Seleccione categoría y unidad." }
        require(price.signum() >= 0 && minimum.signum() >= 0) { "Revise el precio y el stock mínimo." }
    }
}

data class TradeInput(val invoice: String, val product: Long, val quantity: BigDecimal, val partner: Long?) {
    init {
        require(product > 0 && quantity.signum() > 0) { "Seleccione un producto e indique una cantidad positiva." }
    }
}

data class AdjustmentInput(val product: Long, val quantity: BigDecimal, val note: String) {
    init {
        require(product > 0 && quantity.signum() != 0 && note.isNotBlank()) {
            "Seleccione un producto e indique una cantidad distinta de cero y un motivo."
        }
    }
}

data class PartnerInput(val type: String, val document: String, val name: String, val contact: String,
                        val phone: String, val email: String, val address: String, val active: Boolean) {
    init { require(type in Inputs.documentTypes) { "Seleccione un tipo de documento." } }
}

data class UserInput(val firstName: String, val lastName: String, val document: String,
                     val birthDate: LocalDate, val email: String, val password: String, val role: Role)
