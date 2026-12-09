package com.sena.erpcafearoma.domain

enum class Role(val label: String) {
    ADMINISTRADOR("Administrador"), EMPLEADO("Empleado")
}

data class Session(val email: String, val role: Role)

enum class Module(val path: String, val title: String, private val staffReads: Boolean) {
    USERS("usuarios", "Usuarios", false),
    PRODUCTS("productos", "Productos", true),
    INVENTORY("inventario", "Inventario", true),
    SALES("ventas", "Ventas", true),
    PURCHASES("compras", "Compras", false),
    CUSTOMERS("clientes", "Clientes", true),
    SUPPLIERS("proveedores", "Proveedores", false),
    REPORTS("reportes", "Reportes", true);

    fun visibleTo(role: Role) = role == Role.ADMINISTRADOR || staffReads
    fun writableBy(role: Role) = this != REPORTS && (role == Role.ADMINISTRADOR || this == SALES)
}

data class Option<T>(val value: T, val label: String) {
    override fun toString() = label
}
