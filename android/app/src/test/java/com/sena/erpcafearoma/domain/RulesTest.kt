package com.sena.erpcafearoma.domain

import com.sena.erpcafearoma.data.ServerAddress
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun rolesDiferencianConsultasDeOperacionesAdministrativas() {
        assertEquals(8, Module.entries.count { it.visibleTo(Role.ADMINISTRADOR) })
        assertEquals(setOf(Module.SALES, Module.PRODUCTS, Module.CUSTOMERS, Module.REPORTS, Module.INVENTORY),
            Module.entries.filter { it.visibleTo(Role.EMPLEADO) }.toSet())
        assertEquals(listOf(Module.SALES), Module.entries.filter { it.writableBy(Role.EMPLEADO) })
    }

    @Test fun direccionesAdmitenElEmuladorLanYHttps() {
        assertEquals("http://10.0.2.2:8080", ServerAddress.normalize(" http://10.0.2.2:8080/ ").toASCIIString())
        assertEquals("http://192.168.1.10:8080", ServerAddress.normalize("http://192.168.1.10:8080").toASCIIString())
        assertEquals("https://cafe.example", ServerAddress.normalize("https://cafe.example").toASCIIString())
    }

    @Test fun direccionesRechazanHttpPúblicoYPrefijosIncompatibles() {
        listOf("http://cafe.example", "http://172.32.0.1", "https://x:y@cafe.example", "https://cafe.example/api").forEach {
            assertThrows(IllegalArgumentException::class.java) { ServerAddress.normalize(it) }
        }
    }

    @Test fun cantidadesAdmitenComaYPuntoYRechazanPosicionesExtra() {
        assertEquals(BigDecimal("12.50"), Inputs.amount("12,50", "el precio"))
        assertEquals(BigDecimal("-1.25"), Inputs.amount("-1.25", "el ajuste", null))
        assertThrows(IllegalArgumentException::class.java) { Inputs.amount("1.234", "el precio") }
        assertThrows(IllegalArgumentException::class.java) { Inputs.amount("-1.00", "el precio") }
    }

    @Test fun cédulaConservaCerosYRechazaLetras() {
        assertEquals("00123456", Inputs.citizenId(" 00123456 "))
        assertThrows(IllegalArgumentException::class.java) { Inputs.citizenId("12A456") }
    }

    @Test fun fechaDeNacimientoRechazaUnaFechaFutura() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals(LocalDate.of(2001, 6, 12), Inputs.birthDate("2001-06-12", today))
        assertThrows(IllegalArgumentException::class.java) { Inputs.birthDate("2027-01-01", today) }
    }

    @Test fun correoSeNormalizaYContraseñaConservaLosCaracteres() {
        assertEquals("ana@ejemplo.co", Inputs.email(" ANA@EJEMPLO.CO "))
        assertEquals(" clave-café ", Inputs.password(" clave-café "))
        assertThrows(IllegalArgumentException::class.java) { Inputs.email("ana@ejemplo") }
        assertThrows(IllegalArgumentException::class.java) { Inputs.password("á".repeat(37)) }
    }

    @Test fun ajustesRechazanValorCero() {
        assertThrows(IllegalArgumentException::class.java) { AdjustmentInput(2, BigDecimal.ZERO, "Inventario") }
    }

    @Test fun csvConservaComillasYNeutralizaUnCampoQueComienzaConIgual() {
        val csv = ReportCsv.export(listOf(SalesLine("P-01", "Tueste \"oscuro\", molido", "1.00", "4200.00"),
            SalesLine("P-02", "=1+1", "3", "5000")))
        assertTrue(csv.startsWith("\uFEFFcodigo,producto,cantidad,total_cop\r\n"))
        assertTrue(csv.contains("\"P-01\",\"Tueste \"\"oscuro\"\", molido\",1.00,4200.00\r\n"))
        assertTrue(csv.contains("\"'=1+1\""))
    }
}
