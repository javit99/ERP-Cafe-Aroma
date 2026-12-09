package com.sena.erpcafearoma

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.sena.erpcafearoma.data.*
import com.sena.erpcafearoma.domain.*
import com.sena.erpcafearoma.presentation.*
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.Executors
import org.json.JSONException

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var shell: FrameLayout
    private lateinit var cover: FrameLayout
    internal lateinit var views: Views
        private set
    private var shown = R.id.loginScreen
    private var previous = R.id.loginScreen
    private var moduleBack: () -> Unit = {}
    private var busy = false
    private var session: Session? = null
    internal val role: Role get() = checkNotNull(session).role
    private var repository: ErpRepository? = null
    private var csvToSave: String? = null
    private lateinit var catalog: CatalogScreens
    private lateinit var trades: TradeScreens
    private lateinit var directories: DirectoryScreens
    private lateinit var reports: ReportScreen

    private val destinations = mapOf(
        Module.USERS to R.id.btnUsers, Module.PRODUCTS to R.id.btnProducts,
        Module.INVENTORY to R.id.btnInventory, Module.SALES to R.id.btnSales,
        Module.PURCHASES to R.id.btnPurchases, Module.CUSTOMERS to R.id.btnCustomers,
        Module.SUPPLIERS to R.id.btnSuppliers, Module.REPORTS to R.id.btnReports
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        views = Views(this)
        shell = findViewById(R.id.screenContainer)
        cover = FrameLayout(this).apply {
            visibility = View.GONE
            isClickable = true
            isFocusable = true
            contentDescription = "Procesando solicitud"
            setBackgroundColor(0x66FFF6E5)
            addView(ProgressBar(this@MainActivity), FrameLayout.LayoutParams(views.dp(46), views.dp(46), Gravity.CENTER))
        }
        shell.addView(cover, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT))
        catalog = CatalogScreens(this)
        trades = TradeScreens(this)
        directories = DirectoryScreens(this)
        reports = ReportScreen(this)
        bindAuth()
        bindRegistration()
        destinations.forEach { (module, id) -> listen(id) { open(module) } }
        listen(R.id.btnLogout) { logout() }
        listen(R.id.btnReviewError) { reveal(previous) }
        listen(R.id.btnErrorHome) { if (session == null) loginScreen() else dashboard() }
        loginScreen()
    }

    private fun bindAuth() {
        val email = edit(R.id.loginEmail)
        val password = edit(R.id.loginPassword).apply { isSaveEnabled = false }
        val show = findViewById<Button>(R.id.btnTogglePassword)
        listen(R.id.btnTogglePassword) {
            val isHidden = password.transformationMethod != null
            password.transformationMethod = if (isHidden) null else PasswordTransformationMethod.getInstance()
            password.setSelection(password.length())
            show.text = if (isHidden) "Ocultar" else "Mostrar"
            show.contentDescription = if (isHidden) "Ocultar contraseña" else "Mostrar contraseña"
        }
        listen(R.id.btnServer) { configureServer() }
        val enter = {
            attempt {
                val account = Inputs.email(email.value)
                val key = password.value
                require(key.isNotEmpty()) { "Ingrese su contraseña." }
                val client = ErpRepository(HttpTransport(server()))
                runTask({ client.login(account, key) }) { identity ->
                    session = identity
                    repository = client
                    password.text.clear()
                    dashboard()
                }
            }
        }
        listen(R.id.btnLogin, enter)
        password.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) { enter(); true } else false
        }
    }

    private fun configureServer() {
        val panel = views.column().apply { setPadding(views.dp(18), 0, views.dp(18), views.dp(12)) }
        val field = views.field(panel, "Dirección del servidor", server(), ServerAddress.EMULATOR,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val dialog = AlertDialog.Builder(this).setTitle("Servidor de Café Aroma").setView(panel)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                runCatching { ServerAddress.normalize(field.value).toASCIIString() }
                    .onSuccess {
                        getPreferences(MODE_PRIVATE).edit().putString("server", it).apply()
                        dialog.dismiss()
                        notify("Servidor configurado.")
                    }.onFailure { field.error = it.message }
            }
        }
        dialog.show()
    }

    private fun server() = getPreferences(MODE_PRIVATE).getString("server", ServerAddress.EMULATOR)
        ?: ServerAddress.EMULATOR

    private fun loginScreen() {
        edit(R.id.loginPassword).apply { text.clear(); transformationMethod = PasswordTransformationMethod.getInstance() }
        findViewById<Button>(R.id.btnTogglePassword).apply { text = "Mostrar"; contentDescription = "Mostrar contraseña" }
        reveal(R.id.loginScreen)
    }

    private fun dashboard() {
        val identity = session ?: return
        val metrics = findViewById<LinearLayout>(R.id.dashboardMetrics)
        metrics.removeAllViews()
        findViewById<TextView>(R.id.dashboardIdentity).text = identity.email
        findViewById<TextView>(R.id.dashboardHeading).text = "Panel · ${identity.role.label}"
        var index = 0
        destinations.forEach { (module, id) ->
            val button = findViewById<View>(id)
            button.visibility = if (module.visibleTo(identity.role)) View.VISIBLE else View.GONE
            if (button.visibility == View.VISIBLE) {
                val params = button.layoutParams as GridLayout.LayoutParams
                params.rowSpec = GridLayout.spec(index / 2)
                params.columnSpec = GridLayout.spec(index % 2, 1f)
                button.layoutParams = params
                index++
            }
        }
        reveal(R.id.dashboardScreen)
        load({ dashboard() }) { summary ->
            val series = summary.getJSONArray("daily").records()
            views.card(metrics, "Ventas de hoy · ${money(summary.text("salesToday"))}",
                "${summary.optInt("activeProducts")} productos activos · ${summary.getJSONArray("alerts").length()} alertas",
                "${series.count { it.optDouble("total", 0.0) > 0.0 }} días con ventas en la última semana")
        }
    }

    internal fun open(module: Module) {
        val identity = session ?: return
        if (!module.visibleTo(identity.role)) {
            problem("La cuenta no tiene acceso al módulo ${module.title}.")
            return
        }
        when (module) {
            Module.PRODUCTS -> catalog.products()
            Module.INVENTORY -> catalog.inventory()
            Module.SALES, Module.PURCHASES -> trades.list(module)
            Module.CUSTOMERS, Module.SUPPLIERS -> directories.partners(module)
            Module.USERS -> directories.users()
            Module.REPORTS -> reports.open()
        }
    }

    internal fun page(title: String, back: () -> Unit = ::dashboard): LinearLayout {
        moduleBack = back
        val holder = findViewById<LinearLayout>(R.id.moduleContent)
        holder.removeAllViews()
        views.toolbar(holder, title, back)
        val body = views.column().apply { setPadding(views.dp(16), views.dp(8), views.dp(16), views.dp(28)) }
        views.add(holder, body)
        reveal(R.id.moduleScreen)
        return body
    }

    private fun bindRegistration() {
        listen(R.id.btnBackFromRegister) { open(Module.USERS) }
        listen(R.id.btnClearRegister, ::clearRegistration)
        listen(R.id.btnSaveUser) {
            attempt {
                require(role == Role.ADMINISTRADOR) { "El registro corresponde al Administrador." }
                val roleSpinner = findViewById<Spinner>(R.id.roleSpinner)
                val selected = Role.entries.getOrNull(roleSpinner.selectedItemPosition - 1)
                    ?: throw IllegalArgumentException("Seleccione el rol de la cuenta.")
                val data = UserInput(Inputs.text(edit(R.id.firstNames).value, "los nombres", 80),
                    Inputs.text(edit(R.id.lastNames).value, "los apellidos", 80), Inputs.citizenId(edit(R.id.documentId).value),
                    Inputs.birthDate(edit(R.id.birthDate).value), Inputs.email(edit(R.id.registerEmail).value),
                    Inputs.password(edit(R.id.registerPassword).value), selected)
                load({ register(data) }) {
                    clearRegistration()
                    notify("Usuario registrado.")
                    open(Module.USERS)
                }
            }
        }
        edit(R.id.birthDate).apply {
            isFocusable = false
            setOnClickListener {
                val initial = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now().minusYears(20) }
                DatePickerDialog(this@MainActivity, { _, y, m, d -> setText(LocalDate.of(y, m + 1, d).toString()) },
                    initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
                    datePicker.maxDate = System.currentTimeMillis()
                }.show()
            }
        }
    }

    internal fun registerScreen() {
        clearRegistration()
        reveal(R.id.registerScreen)
    }

    private fun clearRegistration() {
        listOf(R.id.firstNames, R.id.lastNames, R.id.documentId, R.id.birthDate, R.id.registerEmail, R.id.registerPassword)
            .forEach { edit(it).text.clear() }
        findViewById<Spinner>(R.id.roleSpinner).setSelection(0)
    }

    private fun logout() {
        val current = repository ?: return
        runTask({ runCatching { current.logout() } }) { outcome ->
            session = null
            repository = null
            csvToSave = null
            clearRegistration()
            loginScreen()
            if (outcome.isFailure) notify("Sesión cerrada en el dispositivo.")
        }
    }

    internal fun <T> load(work: ErpRepository.() -> T, done: (T) -> Unit) {
        val current = repository ?: return
        runTask({ current.work() }, done)
    }

    private fun <T> runTask(work: () -> T, done: (T) -> Unit) {
        if (busy) return
        hideKeyboard()
        busy = true
        cover.visibility = View.VISIBLE
        executor.execute {
            val outcome = runCatching(work)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                busy = false
                cover.visibility = View.GONE
                outcome.onSuccess { value -> attempt { done(value) } }
                    .onFailure { error -> handle(error) }
            }
        }
    }

    internal fun attempt(block: () -> Unit) {
        try { block() } catch (error: Exception) { handle(error) }
    }

    private fun handle(error: Throwable) {
        if (error is ApiError && error.code == 401 && session != null) {
            repository = null
            session = null
            clearRegistration()
            loginScreen()
        }
        val text = when (error) {
            is ApiError, is IllegalArgumentException -> error.message.orEmpty()
            is JSONException -> "El servidor devolvió una respuesta inesperada. Revise su configuración."
            is IOException -> "Compruebe que el servidor está iniciado y que la dirección es correcta."
            else -> "La aplicación no pudo completar la operación."
        }
        problem(text.ifBlank { "Revise los datos e intente de nuevo." })
    }

    internal fun problem(detail: String) {
        if (shown != R.id.errorScreen) previous = shown
        hideKeyboard()
        findViewById<TextView>(R.id.errorTitle).text = "Revise la operación"
        findViewById<TextView>(R.id.errorDetail).text = detail
        reveal(R.id.errorScreen)
        findViewById<TextView>(R.id.errorDetail).announceForAccessibility(detail)
    }

    internal fun notify(detail: String) { Toast.makeText(this, detail, Toast.LENGTH_SHORT).show() }

    internal fun saveCsv(contents: String) {
        csvToSave = contents
        val create = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "ventas-cafe-aroma.csv")
        }
        attempt { startActivityForResult(create, 42) }
    }

    @Deprecated("Uses the system document picker for a user-selected CSV file")
    override fun onActivityResult(request: Int, code: Int, data: Intent?) {
        super.onActivityResult(request, code, data)
        if (request != 42) return
        val contents = csvToSave.also { csvToSave = null } ?: return
        val uri = data?.data ?: return
        if (code != RESULT_OK) return
        runTask({
            contentResolver.openOutputStream(uri)?.use { it.write(contents.toByteArray(Charsets.UTF_8)) }
                ?: throw IOException("No se puede abrir el archivo")
        }) { notify("Reporte CSV guardado.") }
    }

    private fun hideKeyboard() {
        val input = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        input.hideSoftInputFromWindow(shell.windowToken, 0)
    }

    private fun reveal(id: Int) {
        shown = id
        listOf(R.id.loginScreen, R.id.registerScreen, R.id.errorScreen, R.id.dashboardScreen, R.id.moduleScreen)
            .forEach { view -> findViewById<View>(view).visibility = if (id == view) View.VISIBLE else View.GONE }
        if (id != R.id.registerScreen || previous != R.id.registerScreen) findViewById<ScrollView>(id).scrollTo(0, 0)
    }

    private fun edit(id: Int) = findViewById<EditText>(id)
    private fun listen(id: Int, action: () -> Unit) = findViewById<View>(id).setOnClickListener {
        if (!busy) action()
    }

    @Deprecated("Supports hardware back while maintaining the application's navigation state")
    override fun onBackPressed() {
        if (busy) return
        when (shown) {
            R.id.errorScreen -> reveal(previous)
            R.id.registerScreen -> open(Module.USERS)
            R.id.moduleScreen -> moduleBack()
            R.id.dashboardScreen -> logout()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
