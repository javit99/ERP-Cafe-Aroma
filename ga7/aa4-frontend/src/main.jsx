import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { api, mutate, signIn, signOut } from './api.js';
import { Notice, useRequest } from './shared.jsx';
import { DashboardPage, InventoryPage, ReportsPage, TradePage } from './operations.jsx';
import { AccountsPage, DirectoryPage } from './directory.jsx';
import './styles.css';

const emptyProduct = { code: '', name: '', categoryId: '', description: '', unit: 'unidad', price: '', minimumStock: '0', active: true };
const units = ['unidad', 'gramo', 'kilogramo', 'litro', 'mililitro', 'paquete'];
const money = new Intl.NumberFormat('es-CO', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const currentRoute = () => window.location.hash.slice(1) || '/inicio';

function LoginPage({ onLogin }) {
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function submit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError('');
    try {
      onLogin(await signIn(form.get('email'), form.get('password')));
    } catch (failure) {
      setError(failure.status === 401 ? 'Correo o contraseña incorrectos.' : failure.message);
    } finally {
      setBusy(false);
    }
  }
  return <main className="login"><section className="card">
    <div className="eyebrow">Bienvenido</div><h1>Ingresa a tu espacio</h1>
    <p className="muted">Gestiona el catálogo, las existencias y las operaciones de Café Aroma.</p>
    <Notice message={error} />
    <form onSubmit={submit}>
      <div className="field"><label htmlFor="email">Correo electrónico</label><input id="email" name="email" type="email" autoComplete="username" required /></div>
      <div className="field"><label htmlFor="password">Contraseña</label><input id="password" name="password" type="password" autoComplete="current-password" required /></div>
      <div className="actions"><button disabled={busy}>{busy ? 'Ingresando…' : 'Ingresar'}</button></div>
    </form>
  </section></main>;
}

function ProductTable({ products }) {
  return <section className="card">
    <div className="stats"><strong className="counter">{products.length}</strong> <span className="muted">{products.length === 1 ? 'producto encontrado' : 'productos encontrados'}</span></div>
    {products.length ? <div className="table-wrap" role="region" aria-label="Resultados del catálogo" tabIndex={0}>
      <table><thead><tr>{['Código / Producto','Categoría','Precio','Stock / Mínimo','Estado','Acciones'].map(label => <th scope="col" key={label}>{label}</th>)}</tr></thead>
        <tbody>{products.map(product => <tr key={product.id}>
          <td><strong>{product.name}</strong><span className="help">{product.code} · {product.unit}</span></td>
          <td>{product.categoryName}</td><td>$ {money.format(product.price)}</td>
          <td>{product.currentStock} / {product.minimumStock}</td>
          <td><span className={product.active ? 'badge' : 'badge off'}>{product.active ? 'Activo' : 'Inactivo'}</span></td>
          <td><div className="row-links"><a href={'#/productos/' + product.id + '/editar'}>Editar</a><a href={'#/productos/' + product.id + '/eliminar'}>Eliminar</a></div></td>
        </tr>)}</tbody>
      </table>
    </div> : <p className="empty">No se encontraron productos.</p>}
  </section>;
}

function ProductsPage({ status }) {
  const [filters, setFilters] = useState('');
  const { data, error, loading } = useRequest('/productos' + filters);
  function search(event) {
    event.preventDefault();
    setFilters('?' + new URLSearchParams(new FormData(event.currentTarget)).toString());
  }
  return <main>
    <div className="titlebar"><div><div className="eyebrow">Catálogo comercial</div><h1>Productos</h1>
      <p className="muted">Organiza tus referencias, precios y niveles mínimos.</p></div>
      <a className="button" href="#/productos/nuevo">+ Nuevo producto</a></div>
    <Notice message={status} success />
    <form className="card filters" onSubmit={search}>
      <div className="field"><label htmlFor="q">Buscar producto</label><input id="q" name="q" maxLength={100} placeholder="Código o nombre" /></div>
      <div className="field"><label htmlFor="from">Actualizado desde</label><input id="from" name="from" type="date" /></div>
      <div className="field"><label htmlFor="to">Hasta</label><input id="to" name="to" type="date" /></div>
      <button>Buscar</button>
    </form>
    <Notice message={error} />
    {loading && <p role="status">Consultando productos…</p>}
    {data && <ProductTable products={data} />}
  </main>;
}

function ProductForm({ product, categories, onSave }) {
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const fields = product ?? emptyProduct;
  async function submit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setError('');
    setBusy(true);
    try {
      await onSave({ ...Object.fromEntries(form), active: form.has('active') });
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }
  return <form className="card" onSubmit={submit}>
    <Notice message={error} />
    <div className="grid">
      <div className="field"><label htmlFor="code">Código *</label><input id="code" name="code" pattern="[A-Za-z0-9\\-]{1,30}" maxLength={30} defaultValue={fields.code} required /><span className="help">Letras, números y guiones. Máximo 30 caracteres.</span></div>
      <div className="field"><label htmlFor="name">Nombre *</label><input id="name" name="name" maxLength={100} defaultValue={fields.name} required /></div>
      <div className="field"><label htmlFor="categoryId">Categoría *</label><select id="categoryId" name="categoryId" defaultValue={fields.categoryId} required><option value="">Seleccionar</option>{categories.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
      <div className="field"><label htmlFor="unit">Unidad de medida *</label><select id="unit" name="unit" defaultValue={fields.unit}>{units.map(unit => <option key={unit}>{unit}</option>)}</select></div>
      <div className="field"><label htmlFor="price">Precio de venta *</label><input id="price" name="price" type="number" min="0" max="9999999999.99" step="0.01" defaultValue={fields.price} required /></div>
      <div className="field"><label htmlFor="minimumStock">Stock mínimo *</label><input id="minimumStock" name="minimumStock" type="number" min="0" max="9999999999.99" step="0.01" defaultValue={fields.minimumStock} required /></div>
      <div className="field full"><label htmlFor="description">Descripción</label><textarea id="description" name="description" maxLength={255} defaultValue={fields.description} /></div>
      <label className="full"><input type="checkbox" name="active" defaultChecked={fields.active} /> Producto activo</label>
    </div>
    <div className="actions"><button disabled={busy}>Guardar producto</button><a className="button secondary" href="#/productos">Cancelar</a></div>
  </form>;
}

function EditPage({ route, onDone }) {
  const match = route.match(/^\/productos\/(\d+)\/(editar|eliminar)$/);
  const id = match?.[1];
  const action = match?.[2];
  const product = useRequest(id ? '/productos/' + id : '/categorias');
  const categories = useRequest('/categorias');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function remove() {
    setBusy(true);
    setError('');
    try {
      await mutate('/productos/' + id, 'DELETE');
      onDone('Producto eliminado correctamente.');
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }
  return <main><div className="eyebrow">Catálogo comercial</div>
    <h1>{action === 'eliminar' ? 'Eliminar producto' : id ? 'Editar producto' : 'Nuevo producto'}</h1>
    <Notice message={error || product.error || categories.error} />
    {(product.loading || categories.loading) && <p role="status">Cargando…</p>}
    {product.data && categories.data && (action === 'eliminar' ? <section className="card">
      <p>¿Deseas eliminar <strong>{product.data.name}</strong> ({product.data.code})?</p>
      <p className="muted">Solo se pueden eliminar productos sin existencias ni movimientos relacionados.</p>
      <div className="actions"><button className="danger" disabled={busy} onClick={remove}>Confirmar eliminación</button><a className="button secondary" href="#/productos">Cancelar</a></div>
    </section> : <ProductForm product={id ? product.data : null} categories={categories.data} onSave={async values => {
      await mutate(id ? '/productos/' + id : '/productos', id ? 'PUT' : 'POST', values);
      onDone(id ? 'Producto actualizado correctamente.' : 'Producto creado correctamente.');
    }} />)}
  </main>;
}

const navigation = [
  ['/inicio', 'Inicio'],
  ['/ventas', 'Ventas'],
  ['/inventario', 'Inventario'],
  ['/productos', 'Productos', true],
  ['/compras', 'Compras', true],
  ['/clientes', 'Clientes', true],
  ['/proveedores', 'Proveedores', true],
  ['/usuarios', 'Usuarios', true],
  ['/reportes', 'Reportes', true],
];

function CurrentPage({ route, admin, status, onProductDone }) {
  if (route === '/ventas') return <TradePage />;
  if (route === '/inventario') return <InventoryPage admin={admin} />;
  if (admin) {
    if (route === '/compras') return <TradePage purchase key="compras" />;
    if (route === '/clientes') return <DirectoryPage key="clientes" />;
    if (route === '/proveedores') return <DirectoryPage supplier key="proveedores" />;
    if (route === '/usuarios') return <AccountsPage />;
    if (route === '/reportes') return <ReportsPage />;
    if (route === '/productos/nuevo' || /^\/productos\/\d+\/(editar|eliminar)$/.test(route)) {
      return <EditPage key={route} route={route} onDone={onProductDone} />;
    }
    if (route === '/productos') return <ProductsPage status={status} />;
  }
  return <DashboardPage admin={admin} />;
}

function App() {
  const [route, setRoute] = useState(currentRoute);
  const [session, setSession] = useState(null);
  const [loading, setLoading] = useState(true);
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  // La ruta por fragmento permite volver atrás y abrir un formulario desde un enlace.
  useEffect(() => {
    const updateRoute = () => setRoute(currentRoute());
    window.addEventListener('hashchange', updateRoute);
    api('/sesion').then(setSession).catch(() => {}).finally(() => setLoading(false));
    return () => window.removeEventListener('hashchange', updateRoute);
  }, []);
  const admin = session?.rol === 'ADMINISTRADOR';
  return <>
    <header><div><a className="brand" href="#/inicio">Café Aroma</a><div className="sub">Gestión comercial</div></div>
      {session && <nav aria-label="Módulos">
        {navigation.filter(([, , adminOnly]) => admin || !adminOnly).map(([path, name]) =>
          <a key={path} href={'#' + path} aria-current={route === path || route.startsWith(path + '/') ? 'page' : undefined}>{name}</a>)}
        <button className="secondary" onClick={async () => {
          try {
            await signOut();
            window.history.replaceState(null, '', '#/inicio');
            setRoute('/inicio');
            setSession(null);
            setStatus('');
            setError('');
          }
          catch (failure) { setError(failure.message); }
        }}>Cerrar sesión</button></nav>}
    </header>
    {error && <main><Notice message={error} /></main>}
    {loading ? <main><p role="status">Comprobando sesión…</p></main> : !session ? <LoginPage onLogin={setSession} />
      : <CurrentPage route={route} admin={admin} status={status}
          onProductDone={message => { setStatus(message); window.location.hash = '/productos'; }} />}
    <footer>ERP Café Aroma</footer>
  </>;

}

createRoot(document.getElementById('root')).render(<App />);
