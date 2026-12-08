const prefix = '/api/v1';

export async function api(path, options) {
  const response = await fetch(prefix + path, {
    ...options,
    headers: { Accept: 'application/json', ...options?.headers }
  });
  if (response.status === 204) return null;
  const data = response.headers.get('content-type')?.includes('application/json')
    ? await response.json() : null;
  if (!response.ok) {
    const message = data?.mensaje || (response.status === 401 ? 'Inicie sesión para continuar.'
      : response.status === 403 ? 'Su cuenta no tiene acceso a esa operación.'
      : 'No fue posible completar la solicitud.');
    throw Object.assign(new Error(message), { status: response.status });
  }
  return data;
}

export async function mutate(path, method, product) {
  // Spring Security entrega un token CSRF vinculado a la sesión del navegador.
  const csrf = await api('/csrf');
  return api(path, {
    method,
    headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
    body: product ? JSON.stringify(product) : undefined
  });
}

export async function signIn(email, password) {
  const { parameterName, token } = await api('/csrf');
  await fetch('/login', {
    method: 'POST',
    body: new URLSearchParams({ email, password, [parameterName]: token })
  });
  return api('/sesion');
}

export async function signOut() {
  const { parameterName, token } = await api('/csrf');
  const response = await fetch('/logout', { method: 'POST', body: new URLSearchParams({ [parameterName]: token }) });
  if (!response.ok) throw new Error('No fue posible cerrar la sesión.');
}
