package com.sena.erpcafearoma.data

import com.sena.erpcafearoma.domain.*
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

class ApiError(val code: Int, message: String) : IOException(message)

fun JSONArray.records(): List<JSONObject> = (0 until length()).map(::getJSONObject)

fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key)

data class TradeOptions(val products: List<JSONObject>, val partners: List<JSONObject>)

class ErpRepository(private val transport: Transport) {
    private data class Csrf(val parameter: String, val header: String, val token: String)

    fun login(email: String, password: String): Session {
        transport.clearSession()
        try {
            val csrf = csrf()
            val form = mapOf("email" to email, "password" to password, csrf.parameter to csrf.token)
                .entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }
            ensure(transport.request("POST", "/login", form,
                "application/x-www-form-urlencoded; charset=UTF-8"), 302, 303, 200)
            val session = getObject("sesion")
            val role = runCatching { Role.valueOf(session.getString("rol")) }.getOrNull()
                ?: throw ApiError(403, "El rol de la cuenta no está habilitado para la aplicación.")
            return Session(session.getString("usuario"), role)
        } catch (error: Exception) {
            transport.clearSession()
            if (error is ApiError && error.code == 401) {
                throw ApiError(401, "El correo o la contraseña son incorrectos.")
            }
            throw error
        }
    }

    fun logout() {
        try {
            val token = csrf()
            ensure(transport.request("POST", "/logout", headers = mapOf(token.header to token.token)), 302, 303, 204)
        } finally {
            transport.clearSession()
        }
    }

    fun dashboard(): JSONObject = getObject("inicio")
    fun categories(): List<JSONObject> = getRecords("categorias")

    fun products(query: String, from: String, to: String): List<JSONObject> =
        getRecords("productos?q=${encode(query)}&from=${encode(from)}&to=${encode(to)}")

    fun saveProduct(id: Long?, value: ProductInput): JSONObject = JSONObject(write(
        if (id == null) "POST" else "PUT", recordPath(Module.PRODUCTS, id), json(
            "categoryId" to value.categoryId.toString(), "code" to value.code, "name" to value.name,
            "description" to value.description, "unit" to value.unit,
            "price" to value.price.toPlainString(), "minimumStock" to value.minimum.toPlainString(),
            "active" to value.active
        ), if (id == null) 201 else 200
    ))

    fun deleteProduct(id: Long) { write("DELETE", recordPath(Module.PRODUCTS, id), null, 204) }
    fun inventory(): List<JSONObject> = getRecords("inventario")
    fun movements(): List<JSONObject> = getRecords("inventario/movimientos")

    fun adjust(value: AdjustmentInput): JSONObject = JSONObject(write("POST", "inventario/ajustes",
        json("productId" to value.product, "quantity" to value.quantity, "note" to value.note), 200))

    fun tradeOptions(module: Module): TradeOptions {
        require(module == Module.SALES || module == Module.PURCHASES)
        val options = getObject("${module.path}/opciones")
        return TradeOptions(options.getJSONArray("products").records(), options.getJSONArray("partners").records())
    }

    fun trades(module: Module): List<JSONObject> {
        require(module == Module.SALES || module == Module.PURCHASES)
        return getRecords(module.path)
    }

    fun sell(value: TradeInput, payment: String): JSONObject {
        require(payment in Inputs.payments) { "Seleccione el medio de pago." }
        return JSONObject(write("POST", "ventas", json("invoice" to value.invoice,
            "productId" to value.product, "quantity" to value.quantity,
            "customerId" to value.partner, "payment" to payment), 201))
    }

    fun purchase(value: TradeInput, cost: BigDecimal): JSONObject {
        require(value.partner != null && value.partner > 0 && cost.signum() >= 0) {
            "Seleccione un proveedor e indique un costo válido."
        }
        return JSONObject(write("POST", "compras", json("invoice" to value.invoice,
            "productId" to value.product, "quantity" to value.quantity,
            "supplierId" to value.partner, "cost" to cost), 201))
    }

    fun partners(module: Module): List<JSONObject> {
        requireContactModule(module)
        return getRecords(module.path)
    }

    fun savePartner(module: Module, id: Long?, value: PartnerInput) {
        requireContactModule(module)
        write(if (id == null) "POST" else "PUT", recordPath(module, id), json(
            "documentType" to value.type, "document" to value.document, "name" to value.name,
            "contact" to value.contact, "phone" to value.phone, "email" to value.email,
            "address" to value.address, "active" to value.active
        ), if (id == null) 201 else 204)
    }

    fun users(): List<JSONObject> = getRecords("usuarios")

    fun register(value: UserInput) {
        write("POST", "usuarios", json("firstName" to value.firstName, "lastName" to value.lastName,
            "document" to value.document, "birthDate" to value.birthDate.toString(), "email" to value.email,
            "password" to value.password, "role" to value.role.name), 201)
    }

    fun report(from: LocalDate, to: LocalDate): JSONObject {
        Inputs.period(from, to)
        return getObject("reportes?desde=$from&hasta=$to")
    }

    private fun csrf(): Csrf = getObject("csrf").let {
        Csrf(it.getString("parameterName"), it.getString("headerName"), it.getString("token"))
    }

    private fun getObject(path: String) = JSONObject(ensure(transport.request("GET", "/api/v1/$path"), 200))
    private fun getRecords(path: String) = JSONArray(ensure(transport.request("GET", "/api/v1/$path"), 200)).records()

    private fun write(method: String, path: String, body: JSONObject?, expected: Int): String {
        val token = csrf()
        return ensure(transport.request(method, "/api/v1/$path", body?.toString(),
            headers = mapOf(token.header to token.token)), expected)
    }

    private fun ensure(reply: Reply, vararg expected: Int): String {
        if (reply.code in expected) return reply.body
        val message = runCatching { JSONObject(reply.body).text("mensaje") }.getOrDefault("")
        throw ApiError(reply.code, message.ifBlank {
            when (reply.code) {
                401 -> "La sesión terminó. Inicie sesión de nuevo."
                403 -> "La cuenta no tiene permiso para esta operación."
                404 -> "El registro no está disponible."
                409 -> "Los datos entran en conflicto con un registro existente."
                else -> "El servidor respondió con el código ${reply.code}."
            }
        })
    }

    private fun requireContactModule(module: Module) {
        require(module == Module.CUSTOMERS || module == Module.SUPPLIERS)
    }

    private fun recordPath(module: Module, id: Long?) = if (id == null) module.path else "${module.path}/$id"

    private fun json(vararg values: Pair<String, Any?>) = JSONObject().apply {
        values.forEach { (key, value) -> put(key, value ?: JSONObject.NULL) }
    }
}
