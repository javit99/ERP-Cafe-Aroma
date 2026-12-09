package com.sena.erpcafearoma.presentation

import android.text.InputType
import com.sena.erpcafearoma.MainActivity
import com.sena.erpcafearoma.data.records
import com.sena.erpcafearoma.data.text
import com.sena.erpcafearoma.domain.*
import java.time.LocalDate

class ReportScreen(private val app: MainActivity) {
    private val views get() = app.views

    fun open() {
        if (app.role == Role.EMPLEADO) employeeSummary()
        else render(LocalDate.now().withDayOfMonth(1), LocalDate.now())
    }

    private fun render(from: LocalDate, to: LocalDate) {
        app.load({ report(from, to) }) { report ->
            val lines = report.getJSONArray("sales").records().map {
                SalesLine(it.text("code"), it.text("product"), it.text("quantity"), it.text("total"))
            }
            val body = app.page("Reportes")
            views.card(body, "Ventas · ${money(report.text("salesTotal"))}", "Compras · ${money(report.text("purchasesTotal"))}")
            val start = views.field(body, "Desde", from.toString(), "AAAA-MM-DD", InputType.TYPE_CLASS_DATETIME)
            val end = views.field(body, "Hasta", to.toString(), "AAAA-MM-DD", InputType.TYPE_CLASS_DATETIME)
            views.button(body, "Consultar período") {
                app.attempt {
                    val first = Inputs.date(start.value, "la fecha inicial")
                    val last = Inputs.date(end.value, "la fecha final")
                    Inputs.period(first, last)
                    render(first, last)
                }
            }
            views.button(body, "Guardar ventas en CSV", false) { app.saveCsv(ReportCsv.export(lines)) }
            views.heading(body, "Ventas por producto")
            if (lines.isEmpty()) views.detail(body, "El período no tiene ventas.")
            lines.forEach { line -> views.card(body, line.name, "${line.code} · ${number(line.quantity)} unidades",
                money(line.total)) }
            views.heading(body, "Alertas de inventario")
            val alerts = report.getJSONArray("alerts").records()
            if (alerts.isEmpty()) views.detail(body, "No hay alertas actuales.")
            alerts.forEach { row -> views.card(body, row.text("name"),
                "Existencias ${row.quantity("stock")} · Mínimo ${row.quantity("minimum")}") }
        }
    }

    private fun employeeSummary() {
        app.load({ dashboard() }) { dashboard ->
            val body = app.page("Reportes")
            views.card(body, "Resumen operativo", "Ventas de hoy · ${money(dashboard.text("salesToday"))}",
                "${dashboard.getJSONArray("alerts").length()} alertas de inventario")
            views.heading(body, "Ventas de los últimos siete días")
            val daily = dashboard.getJSONArray("daily").records()
            if (daily.isEmpty()) views.detail(body, "Aún no hay ventas en este período.")
            daily.forEach { row -> views.card(body, row.text("date"), money(row.text("total"))) }
        }
    }
}
