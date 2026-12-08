const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright');

const base = process.env.GA8_TEST_URL ?? 'http://127.0.0.1:8080';
const password = process.env.GA8_TEST_PASSWORD;
const captures = process.env.GA8_TEST_CAPTURES;
const employeePassword = 'employee-local-test-2026';
const tag = Date.now().toString(36).toUpperCase();
const code = 'QA-' + tag;
const productName = 'Café de integración';
const employeeEmail = 'empleado-' + tag.toLowerCase() + '@example.com';

async function run() {
  if (!password) throw new Error('Defina GA8_TEST_PASSWORD para la cuenta de prueba.');
  const browser = await chromium.launch({
    ...(process.env.GA8_TEST_CHROMIUM ? { executablePath: process.env.GA8_TEST_CHROMIUM } : {}),
    headless: true
  });
  const context = await browser.newContext({ viewport: { width: 1390, height: 940 },
    timezoneId: 'America/Bogota', locale: 'es-CO', acceptDownloads: true });
  const page = await context.newPage();
  page.setDefaultTimeout(12000);
  const pageErrors = [];
  page.on('pageerror', error => pageErrors.push(error.message));

  async function capture(name) {
    if (!captures) return;
    await fs.mkdir(captures, { recursive: true });
    await page.screenshot({ path: path.join(captures, name + '.png'), animations: 'disabled' });
  }

  async function clickModule(name) {
    await page.getByRole('link', { name, exact: true }).click();
    await page.getByRole('heading', { name, exact: true }).waitFor();
  }

  async function signIn(email, secret) {
    await page.getByLabel('Correo electrónico', { exact: true }).fill(email);
    await page.getByLabel('Contraseña', { exact: true }).fill(secret);
    await page.getByRole('button', { name: 'Ingresar', exact: true }).click();
    await page.getByRole('heading', { name: 'Inicio', exact: true }).waitFor();
  }

  try {
    await page.goto(base + '/catalogo/index.html');
    await signIn('admin@cafearoma.co', password);

    await clickModule('Productos');
    await page.getByRole('link', { name: '+ Nuevo producto', exact: true }).click();
    await page.getByLabel('Código *', { exact: true }).fill(code);
    await page.getByLabel('Nombre *', { exact: true }).fill(productName);
    const categories = page.getByLabel('Categoría *', { exact: true });
    const category = await categories.locator('option').nth(1).getAttribute('value');
    await categories.selectOption(category);
    await page.getByLabel('Precio de venta *', { exact: true }).fill('12500');
    await page.getByLabel('Stock mínimo *', { exact: true }).fill('8');
    await page.getByRole('button', { name: 'Guardar producto' }).click();
    await page.getByText('Producto creado correctamente.').waitFor();
    const catalog = await context.request.get(base + '/api/v1/productos?q=' + code);
    const [product] = await catalog.json();
    assert.equal(Number(product.currentStock), 0);
    console.log('PASS: catálogo crea producto con saldo 0.');

    await clickModule('Proveedores');
    await page.getByLabel('Número de documento').fill('NIT-' + tag);
    await page.getByLabel('Razón social').fill('Proveedor de integración');
    await page.getByRole('button', { name: 'Guardar contacto' }).click();
    await page.getByText('Contacto registrado.').waitFor();
    await clickModule('Clientes');
    await page.getByLabel('Número de documento').fill('CC-' + tag);
    await page.getByLabel('Nombre completo').fill('Cliente de integración');
    await page.getByRole('button', { name: 'Guardar contacto' }).click();
    await page.getByText('Contacto registrado.').waitFor();
    console.log('PASS: altas de cliente y proveedor en la interfaz.');

    await clickModule('Compras');
    await page.getByLabel('Factura', { exact: true }).fill('C-' + tag);
    await page.getByLabel('Proveedor', { exact: true }).selectOption({ label: 'Proveedor de integración' });
    await page.getByLabel('Producto', { exact: true }).selectOption(String(product.id));
    await page.getByLabel('Cantidad', { exact: true }).fill('10');
    await page.getByLabel('Costo unitario', { exact: true }).fill('6000');
    await page.getByText('Total estimado').waitFor();
    await page.getByRole('button', { name: 'Registrar compra' }).click();
    await page.getByText(/Compra recibida.*Saldo 10\./).waitFor();
    await page.getByRole('row').filter({ hasText: 'C-' + tag }).waitFor();
    await capture('01_compra_stock_10');
    console.log('PASS: compra recibida aumenta el saldo de 0 a 10.');

    await clickModule('Ventas');
    await page.getByLabel('Factura', { exact: true }).fill('V-' + tag);
    await page.getByLabel('Cliente', { exact: true }).selectOption({ label: 'Cliente de integración' });
    await page.getByLabel('Producto', { exact: true }).selectOption(String(product.id));
    await page.getByLabel('Cantidad', { exact: true }).fill('3');
    await page.getByRole('button', { name: 'Registrar venta' }).click();
    await page.getByText(/Venta pagada.*Saldo 7\./).waitFor();
    await page.getByRole('row').filter({ hasText: 'V-' + tag }).waitFor();
    await capture('02_venta_stock_7');
    console.log('PASS: venta pagada descuenta 3 y conserva el precio del catálogo.');

    await clickModule('Inventario');
    await page.getByLabel('Producto', { exact: true }).selectOption(String(product.id));
    await page.getByLabel('Cantidad de ajuste', { exact: false }).fill('-1');
    await page.getByLabel('Motivo', { exact: true }).fill('Conteo de prueba');
    await page.getByRole('button', { name: 'Guardar ajuste' }).click();
    await page.getByText('Ajuste registrado. Saldo 6.').waitFor();
    const movement = page.getByRole('region', { name: 'Movimientos de inventario' });
    await movement.getByText('Conteo de prueba').waitFor();
    await movement.scrollIntoViewIfNeeded();
    await capture('03_inventario_movimientos');
    const stock = await context.request.get(base + '/api/v1/productos/' + product.id);
    assert.equal(Number((await stock.json()).currentStock), 6);
    console.log('PASS: ajuste deja saldo de 6 y la bitácora conserva las tres operaciones.');

    await clickModule('Reportes');
    await page.getByRole('region', { name: 'Ventas por producto' }).getByText(code, { exact: true }).waitFor();
    const pending = page.waitForEvent('download');
    await page.getByRole('button', { name: 'Descargar CSV de ventas' }).click();
    const download = await pending;
    assert.equal(download.suggestedFilename(), 'ventas-por-producto.csv');
    const csv = await fs.readFile(await download.path(), 'utf8');
    assert(csv.includes(code) && csv.includes('37500'));
    await capture('04_reportes');
    console.log('PASS: reportes reflejan la venta por COP 37.500 y exportan CSV.');

    await clickModule('Usuarios');
    await page.getByLabel('Nombres', { exact: true }).fill('Usuario');
    await page.getByLabel('Apellidos', { exact: true }).fill('de prueba');
    await page.getByLabel('Número de documento', { exact: true }).fill('EMP-' + tag);
    await page.getByLabel('Fecha de nacimiento', { exact: true }).fill('1998-01-12');
    await page.getByLabel('Correo electrónico', { exact: true }).fill(employeeEmail);
    await page.getByLabel('Contraseña inicial', { exact: true }).fill(employeePassword);
    await page.getByRole('button', { name: 'Registrar usuario', exact: true }).click();
    await page.getByText('Cuenta registrada.').waitFor();
    await page.getByRole('button', { name: 'Cerrar sesión' }).click();
    await page.waitForURL(url => url.hash === '#/inicio');
    await page.getByRole('heading', { name: 'Ingresa a tu espacio', exact: true }).waitFor();
    await signIn(employeeEmail, employeePassword);
    assert.equal(await page.getByRole('link', { name: 'Compras', exact: true }).count(), 0);
    assert.equal((await context.request.get(base + '/api/v1/compras')).status(), 403);
    await clickModule('Ventas');
    await clickModule('Inventario');
    assert.equal(await page.getByRole('button', { name: 'Guardar ajuste' }).count(), 0);
    await capture('05_empleado');
    assert.deepEqual(pageErrors, []);
    console.log('PASS: Empleado accede a ventas e inventario. Compras devuelve HTTP 403.');
  } catch (error) {
    await capture('diagnostico');
    throw error;
  } finally {
    await browser.close();
  }
}
run().catch(error => { console.error(error); process.exitCode = 1; });
