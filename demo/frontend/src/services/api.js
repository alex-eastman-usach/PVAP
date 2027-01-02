let csrf = null

export function clearCsrf() {
  csrf = null
}

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.mensaje || 'No fue posible completar la solicitud.')
    this.status = status
    this.campos = body?.campos || {}
  }
}

async function token() {
  if (!csrf) {
    const response = await fetch('/api/auth/csrf', { cache: 'no-store' })
    if (!response.ok) throw new ApiError(response.status)
    csrf = await response.json()
  }
  return csrf
}

export async function api(path, { method = 'GET', body, form = false } = {}) {
  const headers = { Accept: 'application/json' }
  if (!['GET', 'HEAD'].includes(method)) {
    const security = await token()
    headers[security.headerName] = security.token
    if (body !== undefined) {
      headers['Content-Type'] = form ? 'application/x-www-form-urlencoded' : 'application/json'
    }
  }
  let response
  try {
    response = await fetch('/api' + path, {
      method, headers, cache: 'no-store',
      body: body === undefined ? undefined : form ? new URLSearchParams(body) : JSON.stringify(body)
    })
  } catch {
    throw new Error('No se pudo conectar con el servidor. Comprueba que está iniciado.')
  }
  if (response.status === 204) return null
  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if ([401, 403].includes(response.status)) clearCsrf()
    if (response.status === 401 && path !== '/auth/login' && path !== '/auth/me') {
      window.dispatchEvent(new Event('pvap:sesion-expirada'))
    }
    throw new ApiError(response.status, data)
  }
  return data
}
