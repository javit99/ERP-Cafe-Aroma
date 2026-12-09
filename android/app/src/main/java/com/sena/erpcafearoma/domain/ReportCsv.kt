package com.sena.erpcafearoma.domain

data class SalesLine(val code: String, val name: String, val quantity: String, val total: String)

object ReportCsv {
    fun export(rows: List<SalesLine>): String = buildString {
        append("\uFEFFcodigo,producto,cantidad,total_cop\r\n")
        rows.forEach {
            appendLine(listOf(quote(it.code), quote(it.name), it.quantity, it.total).joinToString(",") + "\r")
        }
    }

    private fun quote(value: String): String {
        val safe = if (value.trimStart().firstOrNull()?.let { it in "=+-@" } == true) "'$value" else value
        return "\"${safe.replace("\"", "\"\"")}\""
    }
}
