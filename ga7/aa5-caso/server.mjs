import { createServer } from 'node:http';
import { mkdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { randomBytes, scrypt, timingSafeEqual } from 'node:crypto';
import { promisify } from 'node:util';
import { DatabaseSync } from 'node:sqlite';
import { pathToFileURL } from 'node:url';

const deriveKey = promisify(scrypt);
const minimumPassword = 12;
const maximumBody = 4096;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function readCredentials(request) {
  if (request.headers['content-type']?.split(';')[0].trim().toLowerCase() !== 'application/json') {
    throw new HttpError(415, 'Envíe las credenciales en formato JSON.');
  }
  const content = [];
  let length = 0;
  for await (const chunk of request.iterator({ destroyOnReturn: false })) {
    length += chunk.length;
    if (length > maximumBody) {
      request.resume();
      throw new HttpError(413, 'La solicitud supera el tamaño permitido.');
    }
    content.push(chunk);
  }
  let data;
  try {
    data = JSON.parse(Buffer.concat(content).toString('utf8'));
  } catch {
    throw new HttpError(400, 'El JSON de la solicitud no es válido.');
  }
  const usuario = typeof data?.usuario === 'string' ? data.usuario.trim().toLowerCase() : '';
  const contrasena = data?.contrasena;
  if (!/^[a-z0-9._-]{3,40}$/.test(usuario) || typeof contrasena !== 'string' ||
      contrasena.length < minimumPassword || contrasena.length > 128 || !contrasena.trim()) {
    throw new HttpError(400, 'Use un usuario de 3 a 40 caracteres válidos y una contraseña de 12 a 128 caracteres.');
  }
  return { usuario, contrasena };
}

function send(response, status, body) {
  response.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff'
  });
  response.end(JSON.stringify(body));
}

export function buildServer(databasePath) {
  const database = new DatabaseSync(databasePath);
  database.exec('CREATE TABLE IF NOT EXISTS cuenta (usuario TEXT PRIMARY KEY, sal BLOB NOT NULL, clave BLOB NOT NULL)');
  const find = database.prepare('SELECT sal, clave FROM cuenta WHERE usuario = ?');
  const insert = database.prepare('INSERT INTO cuenta (usuario, sal, clave) VALUES (?, ?, ?) ON CONFLICT(usuario) DO NOTHING');
  const fallbackSalt = randomBytes(16);
  const fallbackKey = randomBytes(64);
  const server = createServer(async (request, response) => {
    try {
      const route = new URL(request.url, 'http://localhost').pathname;
      if (route === '/salud' && request.method === 'GET') {
        return send(response, 200, { estado: 'disponible' });
      }
      if (!['/api/v1/registro', '/api/v1/login'].includes(route)) {
        throw new HttpError(404, 'El recurso solicitado no existe.');
      }
      if (request.method !== 'POST') {
        response.setHeader('Allow', 'POST');
        throw new HttpError(405, 'Use el método POST.');
      }
      const { usuario, contrasena } = await readCredentials(request);
      if (route.endsWith('/registro')) {
        // La sal es única y SQLite resuelve la unicidad incluso con registros simultáneos.
        const salt = randomBytes(16);
        const key = await deriveKey(contrasena, salt, 64);
        if (!insert.run(usuario, salt, key).changes) {
          throw new HttpError(409, 'El usuario ya está registrado.');
        }
        return send(response, 201, { mensaje: 'Registro satisfactorio.', usuario });
      }
      // También se deriva una clave para usuarios no registrados y se devuelve el mismo error.
      const account = find.get(usuario);
      const candidate = await deriveKey(contrasena, account?.sal ?? fallbackSalt, 64);
      const matches = timingSafeEqual(candidate, account?.clave ?? fallbackKey);
      if (!account || !matches) throw new HttpError(401, 'Error en la autenticación.');
      return send(response, 200, { mensaje: 'Autenticación satisfactoria.', usuario });
    } catch (error) {
      if (error instanceof HttpError) return send(response, error.status, { mensaje: error.message });
      console.error('No se pudo procesar la solicitud.', error.code ?? error.name);
      return send(response, 500, { mensaje: 'No se pudo completar la operación.' });
    }
  });
  server.on('close', () => database.close());
  return server;
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const dataDirectory = resolve(process.env.AUTH_DATA_DIR ?? 'datos');
  mkdirSync(dataDirectory, { recursive: true, mode: 0o700 });
  const port = Number(process.env.PORT ?? 8091);
  buildServer(resolve(dataDirectory, 'cuentas.sqlite')).listen(port, '127.0.0.1', () => {
    console.log(`API de registro e inicio de sesión disponible en http://127.0.0.1:${port}`);
  });
}
