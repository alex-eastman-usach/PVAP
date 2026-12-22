import { reactive } from 'vue'
import { api, clearCsrf } from './api.js'

export const session = reactive({ user: null, checked: false })

export async function loadSession() {
  try {
    session.user = await api('/auth/me')
  } catch (error) {
    session.user = null
    if (error.status !== 401 && error.status !== 403) throw error
  } finally {
    session.checked = true
  }
}

export async function login(email, password) {
  clearCsrf()
  await api('/auth/login', { method: 'POST', body: { email, password }, form: true })
  clearCsrf()
  await loadSession()
}

export async function logout() {
  await api('/auth/logout', { method: 'POST' })
  clearCsrf()
  session.user = null
}
