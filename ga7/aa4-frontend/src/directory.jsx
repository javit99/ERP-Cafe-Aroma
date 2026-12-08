import React, { useState } from 'react';
import { mutate } from './api.js';
import { DataTable, Field, Page, RequestStatus, SubmissionStatus, useRequest, useSubmission } from './shared.jsx';

const documentTypes = ['CC', 'CE', 'NIT', 'PASAPORTE'];

export function DirectoryPage({ supplier = false }) {
  const endpoint = supplier ? '/proveedores' : '/clientes';
  const title = supplier ? 'Proveedores' : 'Clientes';
  const action = useSubmission();
  const request = useRequest(endpoint, action.revision);
  const [editing, setEditing] = useState(null);
  const [query, setQuery] = useState('');
  const term = query.trim().toLocaleLowerCase('es-CO');
  const matching = (request.data ?? []).filter(item => [item.document, item.name, item.contact, item.email]
    .some(value => value?.toLocaleLowerCase('es-CO').includes(term)));
  return <Page title={title} description={supplier ? 'Gestiona los contactos para registrar compras.' : 'Gestiona los contactos que puedes asociar a una venta.'}>
    <SubmissionStatus action={action} />
    <form key={editing?.id ?? 'new'} className="card" onSubmit={event => action.submit(event, async form => {
      const data = { ...Object.fromEntries(form), active: form.has('active') };
      await mutate(editing ? endpoint + '/' + editing.id : endpoint, editing ? 'PUT' : 'POST', data);
      const message = editing ? 'Contacto actualizado.' : 'Contacto registrado.';
      setEditing(null);
      return message;
    })}>
      <h2>{editing ? 'Editar contacto' : supplier ? 'Nuevo proveedor' : 'Nuevo cliente'}</h2>
      <div className="grid">
        <Field title="Tipo de documento"><select name="documentType" defaultValue={editing?.documentType ?? (supplier ? 'NIT' : 'CC')}>
          {documentTypes.map(type => <option key={type}>{type}</option>)}</select></Field>
        <Field title="Número de documento"><input name="document" defaultValue={editing?.document} maxLength={25} required /></Field>
        <Field title={supplier ? 'Razón social' : 'Nombre completo'}><input name="name" defaultValue={editing?.name} maxLength={supplier ? 140 : 120} required /></Field>
        {supplier && <Field title="Nombre del contacto"><input name="contact" defaultValue={editing?.contact ?? ''} maxLength={120} /></Field>}
        <Field title="Teléfono"><input name="phone" type="tel" defaultValue={editing?.phone ?? ''} maxLength={25} /></Field>
        <Field title="Correo"><input name="email" type="email" defaultValue={editing?.email ?? ''} maxLength={120} /></Field>
        <Field title="Dirección"><input name="address" defaultValue={editing?.address ?? ''} maxLength={180} /></Field>
        <label><input name="active" type="checkbox" defaultChecked={editing?.active ?? true} /> Contacto activo</label>
      </div>
      <div className="actions"><button disabled={action.busy}>Guardar contacto</button>
        {editing && <button type="button" className="secondary" onClick={() => setEditing(null)}>Cancelar edición</button>}</div>
    </form>
    <RequestStatus request={request} />
    {request.data && <section className="card"><h2>{title} registrados</h2>
      <Field title="Buscar contacto"><input type="search" value={query} onChange={event => setQuery(event.target.value)} /></Field>
      <DataTable label={title}
        headings={['Documento', supplier ? 'Razón social' : 'Nombre', ...(supplier ? ['Contacto'] : []), 'Teléfono', 'Correo', 'Estado', 'Acciones']}
        rows={matching.map(item => ({ id: item.id, cells: [item.document, item.name,
          ...(supplier ? [item.contact ?? '—'] : []), item.phone ?? '—', item.email ?? '—',
          item.active ? 'Activo' : 'Inactivo',
          <button type="button" className="secondary" onClick={() => { setEditing(item); window.scrollTo(0, 0); }}>Editar</button>] }))} />
    </section>}
  </Page>;
}

export function AccountsPage() {
  const action = useSubmission();
  const request = useRequest('/usuarios', action.revision);
  return <Page title="Usuarios" description="Registra cuentas internas y consulta sus perfiles de acceso.">
    <SubmissionStatus action={action} />
    <form className="card" onSubmit={event => action.submit(event, async form => {
      await mutate('/usuarios', 'POST', Object.fromEntries(form));
      return 'Cuenta registrada.';
    })}>
      <h2>Nuevo usuario</h2>
      <div className="grid">
        <Field title="Nombres"><input name="firstName" maxLength={80} required /></Field>
        <Field title="Apellidos"><input name="lastName" maxLength={80} required /></Field>
        <Field title="Número de documento"><input name="document" maxLength={25} required /></Field>
        <Field title="Fecha de nacimiento"><input name="birthDate" type="date" required /></Field>
        <Field title="Correo electrónico"><input name="email" type="email" maxLength={120} required /></Field>
        <Field title="Contraseña inicial"><input name="password" type="password" minLength={8} maxLength={72} autoComplete="new-password" required /></Field>
        <Field title="Rol"><select name="role"><option value="EMPLEADO">Empleado</option><option value="ADMINISTRADOR">Administrador</option></select></Field>
      </div>
      <div className="actions"><button disabled={action.busy}>Registrar usuario</button></div>
    </form>
    <RequestStatus request={request} />
    {request.data && <section className="card"><h2>Usuarios registrados</h2>
      <DataTable label="Usuarios" headings={['Nombre', 'Correo', 'Rol', 'Estado']}
        rows={request.data.map(item => ({ id: item.id, cells: [`${item.firstName} ${item.lastName}`,
          item.email, item.role === 'ADMINISTRADOR' ? 'Administrador' : 'Empleado', item.active ? 'Activo' : 'Inactivo'] }))} />
    </section>}
  </Page>;
}
