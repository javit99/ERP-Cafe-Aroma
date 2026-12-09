package com.sena.erpcafearoma.presentation

import android.app.AlertDialog
import android.text.InputType
import android.widget.LinearLayout
import com.sena.erpcafearoma.MainActivity
import com.sena.erpcafearoma.data.text
import com.sena.erpcafearoma.domain.*
import org.json.JSONObject

class CatalogScreens(private val app: MainActivity) {
    private val views get() = app.views

    fun products(query: String = "", from: String = "", to: String = "", notice: String = "") {
        val manager = app.role == Role.ADMINISTRADOR
        app.load({
            if (manager) products(query, from, to) else tradeOptions(Module.SALES).products.filter {
                "${it.text("code")} ${it.text("name")}".contains(query, ignoreCase = true)
            }
        }) { rows ->
            val body = app.page("Productos")
            if (notice.isNotBlank()) views.notice(body, notice)
            if (manager) views.button(body, "Nuevo producto") { editProduct(null) }
            else views.detail(body, "Catálogo disponible para ventas.")
            val queryField = views.field(body, "Buscar por código o nombre", query)
            val dates = if (manager) listOf(
                views.field(body, "Actualizado desde", from, "AAAA-MM-DD", InputType.TYPE_CLASS_DATETIME),
                views.field(body, "Hasta", to, "AAAA-MM-DD", InputType.TYPE_CLASS_DATETIME)
            ) else emptyList()
            views.button(body, "Buscar", false) {
                app.attempt {
                    val first = dates.getOrNull(0)?.value.orEmpty().trim()
                    val last = dates.getOrNull(1)?.value.orEmpty().trim()
                    val start = first.takeIf { it.isNotEmpty() }?.let { Inputs.date(it, "la fecha inicial") }
                    val end = last.takeIf { it.isNotEmpty() }?.let { Inputs.date(it, "la fecha final") }
                    require(start == null || end == null || !start.isAfter(end)) {
                        "La fecha inicial no puede superar la fecha final."
                    }
                    products(queryField.value.trim(), first, last)
                }
            }
            if (rows.isEmpty()) views.detail(body, "No se encontraron productos.")
            rows.forEach { row ->
                val stock = row.quantity(if (manager) "currentStock" else "stock")
                val details = if (manager) "${row.text("categoryName")} · ${active(row.optBoolean("active"))}" else ""
                val card = views.card(body, row.text("name"), "${row.text("code")} · ${money(row.text("price"))}",
                    "Existencias $stock", details)
                if (manager) views.button(card, "Editar producto", false) { editProduct(row) }
            }
        }
    }

    private fun editProduct(existing: JSONObject?) {
        app.load({ categories() }) { categories ->
            val body = app.page(if (existing == null) "Nuevo producto" else "Editar producto", { products() })
            fun initial(key: String) = existing?.text(key).orEmpty()
            val options = listOf(Option(0L, "Seleccione una categoría")) + categories.map {
                Option(it.getLong("id"), it.getString("name"))
            }
            val category = views.choice(body, "Categoría", options, existing?.optLong("categoryId"))
            val code = views.field(body, "Código", initial("code"), "P-001")
            val name = views.field(body, "Nombre", initial("name"))
            val description = views.field(body, "Descripción opcional", initial("description"))
            val unit = views.choice(body, "Unidad", Inputs.units.map { Option(it, it) }, initial("unit"))
            val price = views.field(body, "Precio unitario COP", initial("price"), "0", DECIMAL)
            val minimum = views.field(body, "Stock mínimo", initial("minimumStock").ifBlank { "0" }, "0", DECIMAL)
            val active = views.check(body, "Producto activo", existing?.optBoolean("active") ?: true)
            views.button(body, "Guardar producto") {
                app.attempt {
                    val draft = ProductInput(category.value() ?: 0, Inputs.productCode(code.value),
                        Inputs.text(name.value, "el nombre", 100), Inputs.text(description.value, "la descripción", 255, false),
                        unit.value().orEmpty(), Inputs.amount(price.value, "El precio"),
                        Inputs.amount(minimum.value, "El stock mínimo"), active.isChecked)
                    app.load({ saveProduct(existing?.getLong("id"), draft) }) { products(notice = "Producto guardado.") }
                }
            }
            if (existing != null) views.button(body, "Eliminar producto", false) {
                AlertDialog.Builder(app).setTitle("Eliminar producto")
                    .setMessage("¿Confirma que desea eliminar ${existing.text("name")}? El servidor verifica sus movimientos.")
                    .setNegativeButton("Cancelar", null).setPositiveButton("Eliminar") { _, _ ->
                        app.load({ deleteProduct(existing.getLong("id")) }) { products(notice = "Producto eliminado.") }
                    }.show()
            }
        }
    }

    fun inventory(notice: String = "") {
        val writable = Module.INVENTORY.writableBy(app.role)
        app.load({ inventory() }) { rows ->
            val body = app.page("Inventario")
            if (notice.isNotBlank()) views.notice(body, notice)
            if (writable) views.button(body, "Registrar ajuste") { adjust() }
            views.button(body, "Ver movimientos", false, ::movements)
            val search = views.field(body, "Buscar producto")
            val filter = views.choice(body, "Estado", listOf(Option("todos", "Todos"),
                Option("minimo", "Bajo mínimo"), Option("agotado", "Agotado")))
            val results = views.column()
            fun render() {
                results.removeAllViews()
                val visible = rows.filter { row ->
                    "${row.text("code")} ${row.text("name")}".contains(search.value.trim(), ignoreCase = true) &&
                        when (filter.value()) {
                            "minimo" -> row.optBoolean("belowMinimum")
                            "agotado" -> row.optDouble("currentStock") == 0.0
                            else -> true
                        }
                }
                if (visible.isEmpty()) views.detail(results, "No hay existencias que coincidan con el filtro.")
                visible.forEach { row ->
                    val status = when {
                        row.optDouble("currentStock") == 0.0 -> "Agotado"
                        row.optBoolean("belowMinimum") -> "Bajo mínimo"
                        else -> "En existencia"
                    }
                    views.card(results, row.text("name"), "${row.text("code")} · $status",
                        "Existencias ${row.quantity("currentStock")} · Mínimo ${row.quantity("minimumStock")}")
                }
            }
            views.button(body, "Filtrar inventario", false, ::render)
            views.add(body, results, 6)
            render()
        }
    }

    private fun adjust() {
        app.load({ tradeOptions(Module.SALES).products }) { products ->
            val body = app.page("Ajuste de inventario", { inventory() })
            val product = views.choice(body, "Producto", productOptions(products))
            val quantity = views.field(body, "Cantidad del ajuste", hint = "Ej. -1 o 10", input = SIGNED_DECIMAL)
            val note = views.field(body, "Motivo")
            views.button(body, "Guardar ajuste") {
                app.attempt {
                    val draft = AdjustmentInput(product.value() ?: 0,
                        Inputs.amount(quantity.value, "la cantidad del ajuste", null),
                        Inputs.text(note.value, "el motivo", 160))
                    app.load({ adjust(draft) }) { result -> inventory("Ajuste registrado. Saldo ${result.quantity("stock")}.") }
                }
            }
        }
    }

    private fun movements() {
        app.load({ movements() }) { rows ->
            val body = app.page("Movimientos de inventario", { inventory() })
            if (rows.isEmpty()) views.detail(body, "Aún no hay movimientos registrados.")
            rows.forEach { row -> views.card(body, "${row.text("origin")} · ${row.text("product")}",
                "${row.text("reference")} · ${localTime(row.text("date"))}",
                "Cantidad ${row.quantity("quantity")} · Saldo ${row.quantity("stock")}", row.text("note")) }
        }
    }
}

internal const val DECIMAL = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
private const val SIGNED_DECIMAL = DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED

internal fun productOptions(rows: List<JSONObject>): List<Option<Long>> =
    listOf(Option(0L, "Seleccione un producto")) + rows.map {
        Option(it.getLong("id"), "${it.text("name")} · ${it.quantity("stock")}")
    }
