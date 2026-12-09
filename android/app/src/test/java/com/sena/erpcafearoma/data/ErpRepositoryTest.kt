package com.sena.erpcafearoma.data

import com.sena.erpcafearoma.domain.*
import java.math.BigDecimal
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ErpRepositoryTest {
    private val transport = RecordingTransport()
    private val repo = ErpRepository(transport)
    private val stock = BigDecimal("3.25")

    @Test fun accesoEnvíaFormularioYConsultaElRol() {
        transport.csrf()
        transport.reply(302)
        transport.reply(200, """{"usuario":"admin@ejemplo.co","rol":"ADMINISTRADOR"}""")
        assertEquals(Session("admin@ejemplo.co", Role.ADMINISTRADOR), repo.login("admin@ejemplo.co", "demo &+ dato"))
        assertEquals(listOf("/api/v1/csrf", "/login", "/api/v1/sesion"), transport.paths())
        val login = transport.calls[1]
        assertEquals("POST", login.method)
        assertTrue(login.type.orEmpty().startsWith("application/x-www-form-urlencoded"))
        assertEquals("email=admin%40ejemplo.co&password=demo+%26%2B+dato&_csrf=token-local", login.body)
    }

    @Test fun accesoIncorrectoDescartaLaSesión() {
        transport.csrf(); transport.reply(302); transport.reply(401)
        val error = assertThrows(ApiError::class.java) { repo.login("admin@ejemplo.co", "clave-incorrecta") }
        assertEquals("El correo o la contraseña son incorrectos.", error.message)
        assertEquals(2, transport.cleaned)
    }

    @Test fun cerrarSesiónUsaCsrfYLiberaCookiesAunSiElServidorRechaza() {
        transport.csrf(); transport.reply(403)
        assertThrows(ApiError::class.java) { repo.logout() }
        assertEquals("/logout", transport.calls.last().path)
        assertEquals("token-local", transport.calls.last().headers["X-CSRF-TOKEN"])
        assertEquals(1, transport.cleaned)
    }

    @Test fun panelConsultaTotalesYAlertas() {
        transport.reply(200, """{"salesToday":37500,"alerts":[{"name":"Café"}],"daily":[]}""")
        val summary = repo.dashboard()
        assertEquals(37500, summary.getInt("salesToday"))
        assertEquals("Café", summary.getJSONArray("alerts").getJSONObject(0).getString("name"))
        assertEquals(listOf("/api/v1/inicio"), transport.paths())
    }

    @Test fun productosConsultaCategoríasYEnvíaLosFiltrosCodificados() {
        transport.reply(200, """[{"id":2,"name":"Café"}]""")
        transport.reply(200, """[{"id":5,"code":"P-005","name":"Café tostado"}]""")
        assertEquals("Café", repo.categories().single().text("name"))
        assertEquals("P-005", repo.products("Café tostado", "2026-11-20", "2026-12-08").single().text("code"))
        assertEquals("/api/v1/productos?q=Caf%C3%A9+tostado&from=2026-11-20&to=2026-12-08", transport.paths().last())
    }

    @Test fun productosAltaEdiciónYEliminaciónUsanMétodosYTiposCorrectos() {
        transport.csrf(); transport.reply(201, """{"id":8}""")
        transport.csrf(); transport.reply(200, """{"id":8,"name":"Tostado"}""")
        transport.csrf(); transport.reply(204)
        val draft = ProductInput(2, "P-008", "Tostado", "", "unidad", BigDecimal("6200.00"), stock, true)
        assertEquals(8L, repo.saveProduct(null, draft).getLong("id"))
        assertEquals("Tostado", repo.saveProduct(8, draft).getString("name"))
        repo.deleteProduct(8)
        val changes = transport.calls.filter { it.method != "GET" }
        assertEquals(listOf("POST", "PUT", "DELETE"), changes.map { it.method })
        assertEquals(listOf("/api/v1/productos", "/api/v1/productos/8", "/api/v1/productos/8"), changes.map { it.path })
        assertEquals("6200.00", JSONObject(changes[0].body!!).getString("price"))
        assertEquals("3.25", JSONObject(changes[1].body!!).getString("minimumStock"))
        assertTrue(changes.all { it.headers["X-CSRF-TOKEN"] == "token-local" })
        assertNull(changes[2].body)
    }

    @Test fun inventarioLeeSaldosYMovimientosSinConfundirlos() {
        transport.reply(200, """[{"id":3,"currentStock":2,"belowMinimum":true}]""")
        transport.reply(200, """[{"origin":"VENTA","quantity":-1,"stock":2}]""")
        assertTrue(repo.inventory().single().getBoolean("belowMinimum"))
        assertEquals(-1, repo.movements().single().getInt("quantity"))
        assertEquals(listOf("/api/v1/inventario", "/api/v1/inventario/movimientos"), transport.paths())
    }

    @Test fun inventarioEnvíaUnAjusteConSignoYMotivo() {
        transport.csrf(); transport.reply(200, """{"stock":3}""")
        assertEquals(3, repo.adjust(AdjustmentInput(9, BigDecimal("-1.25"), "Conteo")).getInt("stock"))
        assertEquals("/api/v1/inventario/ajustes", transport.paths().last())
        assertEquals(-1.25, transport.lastJson().getDouble("quantity"), 0.0)
        assertEquals("Conteo", transport.lastJson().getString("note"))
    }

    @Test fun ventasLeeOpcionesYRegistraComprobanteSinCliente() {
        transport.reply(200, """{"products":[{"id":2}],"partners":[{"id":3}]}""")
        transport.csrf(); transport.reply(201, """{"total":15000,"stock":8}""")
        val choices = repo.tradeOptions(Module.SALES)
        assertEquals(2L, choices.products.single().getLong("id"))
        assertEquals(3L, choices.partners.single().getLong("id"))
        assertEquals(15000, repo.sell(TradeInput("V-1", 2, stock, null), "TARJETA").getInt("total"))
        assertTrue(transport.lastJson().isNull("customerId"))
        assertEquals("TARJETA", transport.lastJson().getString("payment"))
        assertEquals("/api/v1/ventas", transport.paths().last())
    }

    @Test fun ventasPropagaSaldoInsuficienteDelServidor() {
        transport.csrf(); transport.reply(400, """{"mensaje":"Inventario insuficiente."}""")
        val result = assertThrows(ApiError::class.java) {
            repo.sell(TradeInput("V-2", 2, BigDecimal.ONE, 4), "EFECTIVO")
        }
        assertEquals("Inventario insuficiente.", result.message)
    }

    @Test fun comprasConsultaHistorialYUsaProveedorYCosto() {
        transport.reply(200, """[{"invoice":"C-ANTERIOR","total":3000}]""")
        transport.csrf(); transport.reply(201, """{"invoice":"C-2","stock":8}""")
        assertEquals("C-ANTERIOR", repo.trades(Module.PURCHASES).single().text("invoice"))
        assertEquals("C-2", repo.purchase(TradeInput("C-2", 2, stock, 10), BigDecimal("7100.00")).text("invoice"))
        assertEquals(10L, transport.lastJson().getLong("supplierId"))
        assertEquals(7100.0, transport.lastJson().getDouble("cost"), 0.0)
        assertEquals("/api/v1/compras", transport.paths().last())
    }

    @Test fun comprasRequiereProveedorAntesDeSolicitarAlServidor() {
        assertThrows(IllegalArgumentException::class.java) {
            repo.purchase(TradeInput("C-3", 2, BigDecimal.ONE, null), BigDecimal.ONE)
        }
        assertTrue(transport.calls.isEmpty())
    }

    @Test fun clientesListanYCreanLaCuentaDeContacto() {
        transport.reply(200, """[{"id":1,"name":"Ana"}]""")
        transport.csrf(); transport.reply(201)
        assertEquals("Ana", repo.partners(Module.CUSTOMERS).single().text("name"))
        repo.savePartner(Module.CUSTOMERS, null, contact("CC"))
        assertEquals("/api/v1/clientes", transport.paths().last())
        assertEquals("CC", transport.lastJson().getString("documentType"))
        assertEquals("POST", transport.calls.last().method)
    }

    @Test fun proveedoresEditanUnContactoConSuIdentificador() {
        transport.csrf(); transport.reply(204)
        repo.savePartner(Module.SUPPLIERS, 18, contact("NIT"))
        assertEquals("PUT", transport.calls.last().method)
        assertEquals("/api/v1/proveedores/18", transport.paths().last())
        assertEquals("Contacto", transport.lastJson().getString("contact"))
    }

    @Test fun usuariosListanYRegistranElRolSinCambiarLaClave() {
        transport.reply(200, """[{"email":"empleado@ejemplo.co","role":"EMPLEADO"}]""")
        transport.csrf(); transport.reply(201)
        assertEquals("EMPLEADO", repo.users().single().text("role"))
        repo.register(UserInput("Ana", "Pérez", "123456789", LocalDate.of(1995, 4, 1),
            "ana@ejemplo.co", " clave de prueba ", Role.EMPLEADO))
        assertEquals("/api/v1/usuarios", transport.paths().last())
        assertEquals("1995-04-01", transport.lastJson().getString("birthDate"))
        assertEquals("EMPLEADO", transport.lastJson().getString("role"))
        assertEquals(" clave de prueba ", transport.lastJson().getString("password"))
    }

    @Test fun usuariosRecibenConflictoAlRegistrarDuplicados() {
        transport.csrf(); transport.reply(409, """{"mensaje":"Registro duplicado."}""")
        val user = UserInput("Ana", "Pérez", "123456789", LocalDate.of(1995, 4, 1),
            "ana@ejemplo.co", "clave-de-prueba", Role.EMPLEADO)
        assertEquals(409, assertThrows(ApiError::class.java) { repo.register(user) }.code)
    }

    @Test fun reportesConsultanElPeríodoSolicitado() {
        transport.reply(200, """{"salesTotal":40000,"purchasesTotal":50000,"sales":[],"alerts":[]}""")
        val from = LocalDate.of(2026, 12, 1)
        assertEquals(50000, repo.report(from, from.plusDays(7)).getInt("purchasesTotal"))
        assertEquals("/api/v1/reportes?desde=2026-12-01&hasta=2026-12-08", transport.paths().single())
    }

    @Test fun reportesRechazanPeríodosInvertidosSinHacerUnaPetición() {
        val today = LocalDate.of(2026, 12, 8)
        assertThrows(IllegalArgumentException::class.java) { repo.report(today, today.minusDays(1)) }
        assertTrue(transport.calls.isEmpty())
    }

    private fun contact(type: String) = PartnerInput(type, "900123", "Empresa", "Contacto",
        "3001234567", "contacto@ejemplo.co", "Bogotá", true)

    private data class Call(val method: String, val path: String, val body: String?, val type: String?,
                            val headers: Map<String, String>)

    private class RecordingTransport : Transport {
        val calls = mutableListOf<Call>()
        val pending = ArrayDeque<Reply>()
        var cleaned = 0

        override fun request(method: String, path: String, body: String?, type: String?, headers: Map<String, String>): Reply {
            calls.add(Call(method, path, body, type, headers))
            return pending.removeFirst()
        }

        override fun clearSession() { cleaned++ }
        fun csrf() = reply(200, """{"parameterName":"_csrf","headerName":"X-CSRF-TOKEN","token":"token-local"}""")
        fun reply(code: Int, body: String = "") { pending.add(Reply(code, body)) }
        fun paths() = calls.map { it.path }
        fun lastJson() = JSONObject(calls.last().body!!)
    }
}
