package com.sena.erpcafearoma.presentation

import com.sena.erpcafearoma.MainActivity
import com.sena.erpcafearoma.data.text
import com.sena.erpcafearoma.domain.Inputs
import com.sena.erpcafearoma.domain.Module
import com.sena.erpcafearoma.domain.Option
import com.sena.erpcafearoma.domain.TradeInput
import java.math.BigDecimal

class TradeScreens(private val app: MainActivity) {
    private val views get() = app.views

    fun list(module: Module, notice: String = "") {
        val sale = module == Module.SALES
        app.load({ trades(module) }) { rows ->
            val body = app.page(module.title)
            if (notice.isNotBlank()) views.notice(body, notice)
            views.button(body, if (sale) "Nueva venta" else "Nueva compra") { form(module) }
            if (rows.isEmpty()) views.detail(body, "Aún no hay comprobantes registrados.")
            rows.forEach { record ->
                views.card(body, record.text("invoice"), "${record.text("product")} · ${record.quantity("quantity")} unidades",
                    "${money(record.text("total"))} · ${record.text("status")}",
                    "${record.text("partner").ifBlank { "Consumidor final" }} · ${localTime(record.text("date"))}")
            }
        }
    }

    private fun form(module: Module) {
        val sale = module == Module.SALES
        app.load({ tradeOptions(module) }) { options ->
            val label = if (sale) "venta" else "compra"
            val body = app.page(if (sale) "Nueva venta" else "Nueva compra", { list(module) })
            if (options.products.isEmpty()) views.detail(body, "Registre un producto activo para continuar.")
            if (!sale && options.partners.isEmpty()) views.detail(body, "Registre un proveedor activo para continuar.")
            val invoice = views.field(body, "Número de factura", hint = if (sale) "V-001" else "C-001")
            val product = views.choice(body, "Producto", productOptions(options.products))
            val first = if (sale) "Consumidor final" else "Seleccione un proveedor"
            val partner = views.choice(body, if (sale) "Cliente" else "Proveedor", listOf(Option(0L, first)) +
                options.partners.map { Option(it.getLong("id"), it.text("name")) })
            val quantity = views.field(body, "Cantidad", hint = "1", input = DECIMAL)
            val payment = if (sale) views.choice(body, "Medio de pago", Inputs.payments.map {
                Option(it, it.lowercase().replaceFirstChar(Char::titlecase))
            }) else null
            val cost = if (sale) null else views.field(body, "Costo unitario COP", hint = "0", input = DECIMAL)
            views.button(body, "Registrar $label") {
                app.attempt {
                    val value = TradeInput(Inputs.identifier(invoice.value, "la factura", if (sale) 30 else 40), product.value() ?: 0,
                        Inputs.amount(quantity.value, "La cantidad", BigDecimal("0.01")), partner.value()?.takeIf { it > 0 })
                    val chosenPayment = payment?.value().orEmpty()
                    val unitCost = cost?.let { Inputs.amount(it.value, "El costo unitario") }
                    app.load({ if (unitCost == null) sell(value, chosenPayment) else purchase(value, unitCost) }) { receipt ->
                        val confirm = "${label.replaceFirstChar(Char::titlecase)} registrada. Saldo ${receipt.quantity("stock")}."
                        list(module, confirm)
                    }
                }
            }
        }
    }
}
