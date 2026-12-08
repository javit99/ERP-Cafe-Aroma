import React, { cloneElement, useEffect, useId, useState } from 'react';
import { api } from './api.js';

const money = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2 });
export const cop = value => money.format(value);
export const dateLabel = value => value?.replace('T', ' ').slice(0, 16) ?? '';

export function Notice({ message, success = false }) {
  return message && <p role={success ? 'status' : 'alert'} className={success ? 'alert success' : 'alert'}>{message}</p>;
}

export function useRequest(url, revision = 0) {
  const [state, setState] = useState({ data: null, error: '', loading: true });
  useEffect(() => {
    const controller = new AbortController();
    setState({ data: null, error: '', loading: true });
    api(url, { signal: controller.signal })
      .then(data => setState({ data, error: '', loading: false }))
      .catch(error => {
        if (error.name !== 'AbortError') setState({ data: null, error: error.message, loading: false });
      });
    return () => controller.abort();
  }, [url, revision]);
  return state;
}

export function useSubmission() {
  const [revision, setRevision] = useState(0);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  async function submit(event, save) {
    event.preventDefault();
    const form = event.currentTarget;
    setError('');
    setMessage('');
    setBusy(true);
    try {
      setMessage(await save(new FormData(form)));
      form.reset();
      setRevision(value => value + 1);
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }
  return { revision, message, error, busy, submit };
}

export function Field({ title, children }) {
  const id = useId();
  return <div className="field"><label htmlFor={id}>{title}</label>{cloneElement(children, { id })}</div>;
}

export function Page({ title, description, children }) {
  return <main><h1>{title}</h1><p className="muted">{description}</p>{children}</main>;
}

export function RequestStatus({ request }) {
  return <><Notice message={request.error} />{request.loading && <p role="status">Consultando datos…</p>}</>;
}

export function DataTable({ label, headings, rows, empty = 'No hay registros para mostrar.' }) {
  return rows.length ? <div className="table-wrap" role="region" aria-label={label} tabIndex={0}>
    <table><thead><tr>{headings.map(title => <th scope="col" key={title}>{title}</th>)}</tr></thead>
      <tbody>{rows.map(({ id, cells }) => <tr key={id}>{cells.map((cell, index) => <td key={index}>{cell}</td>)}</tr>)}</tbody>
    </table>
  </div> : <p className="empty">{empty}</p>;
}

export function SubmissionStatus({ action }) {
  return <><Notice message={action.error} /><Notice message={action.message} success /></>;
}
