import React, { useState } from 'react';
import { mutate } from './api.js';
import { cop, DataTable, dateLabel, Field, Page, RequestStatus, SubmissionStatus, useRequest, useSubmission } from './shared.jsx';

const movementColumns = ['Fecha', 'Producto', 'Tipo', 'Referencia', 'Cantidad', 'Saldo'];
const movementRows = rows => rows.map(item => ({ id: item.id, cells: [
  dateLabel(item.date), `${item.code} · ${item.product}`, item.origin, item.reference,
  item.quantity > 0 ? '+' + item.quantity : item.quantity, item.stock
]}));

function ProductPicker({ products, onChange }) {
  return <Field title="Producto"><select name="productId" onChange={onChange} required>
    <option value="">Seleccionar</option>
    {products.map(item => <option key={item.id} value={item.id}>{item.code} · {item.name} ({item.stock} disp.)</option>)}
  </select></Field>;
}

export function TradePage({ purchase = false }) {
  const endpoint = purchase ? '/compras' : '/ventas';
  const title = purchase ? 'Compras' : 'Ventas';
  const action = useSubmission();
  const options = useRequest(endpoint + '/opciones', action.revision);
  const history = useRequest(endpoint, action.revision);
  const [query, setQuery] = useState('');
  const [status, setStatus] = useState('');
  const [productId, setProductId] = useState('');
  const [quantity, setQuantity] = useState('');
  const [cost, setCost] = useState('');
  const selected = options.data?.products.find(product => String(product.id) === productId);
  const rows = (history.data ?? []).filter(item => {
    const term = query.trim().toLocaleLowerCase('es-CO');
    return (!status || item.status === status) && [item.invoice, item.partner, item.product]
      .some(value => value.toLocaleLowerCase('es-CO').includes(term));
  });
  return <Page title={title} description={purchase
    ? 'Registra compras recibidas y actualiza la entrada al inventario.'
    : 'Registra ventas pagadas y consulta las salidas de inventario asociadas.'}>
    <SubmissionStatus action={action} />
    <RequestStatus request={options} />
    {options.data && <form className="card" onSubmit={event => action.submit(event, async form => {
      const values = Object.fromEntries(form);
      const payload = {
        invoice: values.invoice,
        productId: Number(values.productId),
        quantity: values.quantity,
        ...(purchase ? { supplierId: Number(values.partnerId), cost: values.cost }
          : { customerId: values.partnerId ? Number(values.partnerId) : null, payment: values.payment }),
      };
      const result = await mutate(endpoint, 'POST', payload);
      setProductId('');
      setQuantity('');
      setCost('');
      return `${purchase ? 'Compra recibida' : 'Venta pagada'}. Total ${cop(result.total)}. Saldo ${result.stock}.`;
    })}>
      <h2>{purchase ? 'Nueva compra' : 'Nueva venta'}</h2>
      <div className="grid">
        <Field title="Factura"><input name="invoice" maxLength={purchase ? 40 : 30} required placeholder={purchase ? 'Ej. C-101' : 'Ej. V-101'} /></Field>
        <Field title={purchase ? 'Proveedor' : 'Cliente'}><select name="partnerId" required={purchase}>
          <option value="">{purchase ? 'Seleccionar' : 'Consumidor final'}</option>
          {options.data.partners.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select></Field>
        <ProductPicker products={options.data.products} onChange={event => setProductId(event.target.value)} />
        <Field title="Cantidad"><input name="quantity" type="number" min="0.01" max={purchase ? '9999999999.99' : selected?.stock} step="0.01"
          value={quantity} onChange={event => setQuantity(event.target.value)} required /></Field>
        {purchase ? <Field title="Costo unitario"><input name="cost" type="number" min="0" max="9999999999.99" step="0.01"
          value={cost} onChange={event => setCost(event.target.value)} required /></Field>
          : <Field title="Medio de pago"><select name="payment"><option value="EFECTIVO">Efectivo</option>
            <option value="TARJETA">Tarjeta</option><option value="TRANSFERENCIA">Transferencia</option></select></Field>}
        <div><span className="muted">Total estimado</span><strong className="total">{cop((Number(quantity) || 0) * (purchase ? Number(cost) : Number(selected?.price ?? 0)))}</strong></div>
      </div>
      {purchase && !options.data.partners.length && <p><a href="#/proveedores">Registra un proveedor para continuar</a>.</p>}
      <div className="actions"><button disabled={action.busy || !options.data.products.length || (purchase && !options.data.partners.length)}>
        {purchase ? 'Registrar compra' : 'Registrar venta'}</button></div>
    </form>}
    <RequestStatus request={history} />
    {history.data && <section className="card"><h2>{purchase ? 'Compras recientes' : 'Ventas recientes'}</h2>
      <div className="grid">
        <Field title="Buscar factura, contacto o producto"><input value={query} onChange={event => setQuery(event.target.value)} /></Field>
        <Field title="Estado"><select value={status} onChange={event => setStatus(event.target.value)}><option value="">Todos</option>
          <option value={purchase ? 'RECIBIDA' : 'PAGADA'}>{purchase ? 'Recibida' : 'Pagada'}</option>
          <option value="REGISTRADA">Registrada</option><option value="ANULADA">Anulada</option></select></Field>
      </div>
      <DataTable label={title} headings={['Factura', 'Fecha', purchase ? 'Proveedor' : 'Cliente', 'Producto', 'Cantidad', 'Total', 'Estado']}
        rows={rows.map(item => ({ id: item.id + ':' + item.product, cells: [
          item.invoice, dateLabel(item.date), item.partner, item.product, item.quantity, cop(item.total), item.status
        ] }))} />
    </section>}
  </Page>;
}

export function InventoryPage({ admin }) {
  const action = useSubmission();
  const stock = useRequest('/inventario', action.revision);
  const movements = useRequest('/inventario/movimientos', action.revision);
  const products = useRequest('/ventas/opciones', action.revision);
  const [status, setStatus] = useState('');
  const items = stock.data ?? [];
  const available = items.filter(item => status === 'agotado' ? Number(item.currentStock) === 0
    : status === 'bajo' ? item.belowMinimum && Number(item.currentStock) > 0 : true);
  return <Page title="Inventario" description="Consulta las existencias, los mínimos y los movimientos de cada producto.">
    <SubmissionStatus action={action} />
    <RequestStatus request={stock} />
    {stock.data && <section className="card"><h2>Existencias</h2><Field title="Disponibilidad"><select value={status} onChange={event => setStatus(event.target.value)}>
      <option value="">Todos los productos</option><option value="bajo">Bajo mínimo</option><option value="agotado">Agotados</option>
    </select></Field>
      <DataTable label="Existencias" headings={['Código', 'Producto', 'Stock actual', 'Mínimo', 'Estado']}
        rows={available.map(item => ({ id: item.id, cells: [item.code, item.name, item.currentStock, item.minimumStock,
          Number(item.currentStock) === 0 ? 'Agotado' : item.belowMinimum ? 'Bajo mínimo' : 'Disponible'] }))} />
    </section>}
    {admin && <RequestStatus request={products} />}
    {admin && products.data && <form className="card" onSubmit={event => action.submit(event, async form => {
      const result = await mutate('/inventario/ajustes', 'POST', { productId: Number(form.get('productId')),
        quantity: form.get('quantity'), note: form.get('note') });
      return `Ajuste registrado. Saldo ${result.stock}.`;
    })}>
      <h2>Ajuste de inventario</h2><div className="grid"><ProductPicker products={products.data.products} />
        <Field title="Cantidad de ajuste (+ entrada, - salida)"><input type="number" name="quantity" step="0.01" required /></Field>
        <div className="full"><Field title="Motivo"><input name="note" maxLength={180} required /></Field></div>
      </div><div className="actions"><button disabled={action.busy || !products.data.products.length}>Guardar ajuste</button></div>
    </form>}
    <RequestStatus request={movements} />
    {movements.data && <section className="card"><h2>Movimientos recientes</h2>
      <DataTable label="Movimientos de inventario" headings={[...movementColumns, 'Motivo']}
        rows={movementRows(movements.data).map((row, i) => ({ ...row, cells: [...row.cells, movements.data[i].note ?? '—'] }))} />
    </section>}
  </Page>;
}

function AlertTable({ rows }) {
  return <DataTable label="Alertas de reposición" headings={['Código', 'Producto', 'Disponible', 'Mínimo']}
    rows={rows.map(item => ({ id: item.code, cells: [item.code, item.name, item.stock, item.minimum] }))} empty="No hay alertas de reposición." />;
}

export function DashboardPage({ admin }) {
  const request = useRequest('/inicio');
  const data = request.data;
  const peak = Math.max(1, ...(data?.daily.map(row => row.total) ?? []));
  return <Page title="Inicio" description="Consulta las ventas de hoy, las alertas de reposición y los últimos movimientos.">
    <RequestStatus request={request} />
    {data && <>
      <div className="summary-grid">
        <section className="card"><h2>Ventas de hoy</h2><strong className="total">{cop(data.salesToday)}</strong></section>
        <section className="card"><h2>Productos activos</h2><strong className="total">{data.activeProducts}</strong></section>
        <section className="card"><h2>Alertas de reposición</h2><strong className="total">{data.alerts.length}</strong></section>
      </div>
      <section className="card"><h2>Ventas de los últimos siete días</h2>
        {data.daily.length ? <ul className="chart">{data.daily.map(row => <li key={row.date}>
          <time>{row.date}</time><meter aria-label={`Ventas ${row.date}: ${cop(row.total)}`} min="0" max={peak} value={row.total} /><strong>{cop(row.total)}</strong>
        </li>)}</ul> : <p className="empty">Todavía no hay ventas pagadas en el período.</p>}
        {admin && <a href="#/reportes">Consultar reportes</a>}
      </section>
      <section className="card"><h2>Alertas</h2><AlertTable rows={data.alerts} /><a href="#/inventario">Revisar inventario</a></section>
      <section className="card"><h2>Actividad reciente</h2><DataTable label="Actividad reciente" headings={movementColumns}
        rows={movementRows(data.recent)} /></section>
    </>}
  </Page>;
}

function localDate(date) {
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0')].join('-');
}

function csvCell(value) {
  let text = String(value);
  if (typeof value === 'string' && /^[=+@-]/.test(text)) text = "'" + text;
  return '"' + text.replaceAll('"', '""') + '"';
}

function downloadReport(data) {
  const rows = [['Código', 'Producto', 'Cantidad', 'Importe COP'],
    ...data.sales.map(item => [item.code, item.product, item.quantity, item.total])];
  const file = new Blob(['\uFEFF' + rows.map(row => row.map(csvCell).join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(file);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'ventas-por-producto.csv';
  link.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function ReportsPage() {
  const today = new Date();
  const monthStart = new Date(today.getFullYear(), today.getMonth(), 1);
  const [period, setPeriod] = useState(() => new URLSearchParams({ desde: localDate(monthStart), hasta: localDate(today) }).toString());
  const request = useRequest('/reportes?' + period);
  const data = request.data;
  return <Page title="Reportes" description="Consulta ventas pagadas y compras recibidas por período, y revisa el inventario actual.">
    <form className="card report-query" onSubmit={event => { event.preventDefault(); setPeriod(new URLSearchParams(new FormData(event.currentTarget)).toString()); }}>
      <div className="grid">
        <Field title="Desde"><input name="desde" type="date" defaultValue={localDate(monthStart)} required /></Field>
        <Field title="Hasta"><input name="hasta" type="date" defaultValue={localDate(today)} required /></Field>
      </div>
      <div className="actions"><button>Consultar</button></div>
    </form>
    <RequestStatus request={request} />
    {data && <>
      <div className="summary-grid">
        <section className="card"><h2>Ventas pagadas</h2><strong className="total">{cop(data.salesTotal)}</strong></section>
        <section className="card"><h2>Compras recibidas</h2><strong className="total">{cop(data.purchasesTotal)}</strong></section>
      </div>
      <section className="card"><h2>Ventas por producto</h2>
        <DataTable label="Ventas por producto" headings={['Código', 'Producto', 'Cantidad', 'Total']} rows={data.sales.map(item =>
          ({ id: item.code, cells: [item.code, item.product, item.quantity, cop(item.total)] }))} />
        <div className="actions report-actions"><button onClick={() => downloadReport(data)}>Descargar CSV de ventas</button>
          <button className="secondary" onClick={() => window.print()}>Imprimir</button></div>
      </section>
      <section className="card"><h2>Reposición actual</h2><AlertTable rows={data.alerts} /></section>
    </>}
  </Page>;
}
