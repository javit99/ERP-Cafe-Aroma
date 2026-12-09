package com.sena.erpcafearoma.presentation

import android.text.InputType
import com.sena.erpcafearoma.MainActivity
import com.sena.erpcafearoma.data.text
import com.sena.erpcafearoma.domain.*
import org.json.JSONObject

class DirectoryScreens(private val app: MainActivity) {
    private val views get() = app.views

    fun partners(module: Module, notice: String = "") {
        val manager = app.role == Role.ADMINISTRADOR
        app.load({ if (manager) partners(module) else tradeOptions(Module.SALES).partners }) { rows ->
            val body = app.page(module.title)
            if (notice.isNotBlank()) views.notice(body, notice)
            if (manager) views.button(body, if (module == Module.CUSTOMERS) "Nuevo cliente" else "Nuevo proveedor") {
                form(module, null)
            } else views.detail(body, "Clientes activos disponibles para asociar a una venta.")
            if (rows.isEmpty()) views.detail(body, "Aún no hay contactos registrados.")
            rows.forEach { row ->
                val card = if (manager) views.card(body, row.text("name"),
                    "${row.text("documentType")} ${row.text("document")} · ${active(row.optBoolean("active"))}",
                    row.text("contact"), row.text("email"), row.text("phone"), row.text("address"))
                else views.card(body, row.text("name"))
                if (manager) views.button(card, "Editar contacto", false) { form(module, row) }
            }
        }
    }

    private fun form(module: Module, existing: JSONObject?) {
        val label = if (module == Module.CUSTOMERS) "cliente" else "proveedor"
        val body = app.page(if (existing == null) "Nuevo $label" else "Editar $label", { partners(module) })
        fun initial(key: String) = existing?.text(key).orEmpty()
        val type = views.choice(body, "Tipo de documento", Inputs.documentTypes.map { Option(it, it) }, initial("documentType"))
        val document = views.field(body, "Número de documento", initial("document"))
        val name = views.field(body, if (module == Module.SUPPLIERS) "Razón social" else "Nombre completo", initial("name"))
        val contact = if (module == Module.SUPPLIERS) views.field(body, "Persona de contacto", initial("contact")) else null
        val phone = views.field(body, "Teléfono opcional", initial("phone"), input = InputType.TYPE_CLASS_PHONE)
        val email = views.field(body, "Correo opcional", initial("email"),
            input = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val address = views.field(body, "Dirección opcional", initial("address"))
        val enabled = views.check(body, "Contacto activo", existing?.optBoolean("active") ?: true)
        views.button(body, "Guardar $label") {
            app.attempt {
                val draft = PartnerInput(type.value().orEmpty(), Inputs.identifier(document.value, "el documento", 25),
                    Inputs.text(name.value, "el nombre", if (module == Module.SUPPLIERS) 140 else 120),
                    Inputs.text(contact?.value.orEmpty(), "el contacto", 120, false),
                    Inputs.text(phone.value, "el teléfono", 25, false), Inputs.email(email.value, false),
                    Inputs.text(address.value, "la dirección", 180, false), enabled.isChecked)
                app.load({ savePartner(module, existing?.getLong("id"), draft) }) { partners(module, "Contacto guardado.") }
            }
        }
    }

    fun users() {
        app.load({ users() }) { rows ->
            val body = app.page("Usuarios")
            views.button(body, "Registrar usuario") { app.registerScreen() }
            if (rows.isEmpty()) views.detail(body, "Aún no hay usuarios registrados.")
            rows.forEach { record ->
                views.card(body, "${record.text("firstName")} ${record.text("lastName")}", record.text("email"),
                    "${record.text("role")} · ${active(record.optBoolean("active"))}")
            }
        }
    }
}
