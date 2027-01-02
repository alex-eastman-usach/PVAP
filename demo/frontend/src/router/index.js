import { createRouter, createWebHistory } from 'vue-router'
import { session, loadSession } from '../services/session.js'
import AgendaView from '../views/AgendaView.vue'
import FacturacionView from '../views/FacturacionView.vue'
import LoginView from '../views/LoginView.vue'
import ServiciosView from '../views/ServiciosView.vue'
import ContratacionView from '../views/ContratacionView.vue'
import MisContratosView from '../views/MisContratosView.vue'
import GestionRetirosView from '../views/GestionRetirosView.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', redirect: '/servicios' },
    { path: '/login', name: 'login', component: LoginView, meta: { public: true } },
    { path: '/servicios', component: ServiciosView, meta: { public: true } },
    { path: '/contratar/:id', component: ContratacionView, meta: { role: 'CLIENTE' } },
    { path: '/mis-contratos', component: MisContratosView, meta: { role: 'CLIENTE' } },
    { path: '/facturacion', component: FacturacionView },
    { path: '/agenda', component: AgendaView, meta: { role: 'ADMINISTRADOR' } },
    { path: '/retiros', component: GestionRetirosView, meta: { role: 'ADMINISTRADOR' } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(async to => {
  if (!session.checked) {
    try { await loadSession() } catch { return to.meta.public ? true : '/login' }
  }
  if (!session.user) {
    if (to.meta.public) return true
    return { path: '/login', query: to.fullPath !== '/' ? { next: to.fullPath } : undefined }
  }
  const home = session.user.rol === 'ADMINISTRADOR' ? '/retiros' : '/servicios'
  if (to.name === 'login' || (to.meta.role && session.user.rol !== to.meta.role)) return home
  if (session.user.rol === 'ADMINISTRADOR' && to.path === '/servicios') return home
  return true
})

export default router
