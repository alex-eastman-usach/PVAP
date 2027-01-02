<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { session, logout } from './services/session.js'
import { clearCsrf } from './services/api.js'

const router = useRouter()
const error = ref('')
async function salir() {
  error.value = ''
  try {
    await logout()
    await router.push('/login')
  } catch (e) { error.value = e.message }
}
function expirada() {
  session.user = null
  clearCsrf()
  router.push('/login')
}
onMounted(() => window.addEventListener('pvap:sesion-expirada', expirada))
onUnmounted(() => window.removeEventListener('pvap:sesion-expirada', expirada))
</script>

<template>
  <header class="topbar">
    <div class="nav-wrap">
      <RouterLink class="brand" to="/" aria-label="Vuelta y Letra, inicio"><span class="brand-icon" aria-hidden="true">↻</span> Vuelta <span>y Letra</span></RouterLink>
      <nav aria-label="Navegación principal">
        <template v-if="!session.user">
          <RouterLink to="/servicios">Catálogo de servicios</RouterLink>
        </template>
        <template v-else-if="session.user.rol === 'CLIENTE'">
          <RouterLink to="/servicios">Servicios</RouterLink>
          <RouterLink to="/mis-contratos">Mis contratos</RouterLink>
        </template>
        <RouterLink v-else to="/retiros">Gestión de retiros</RouterLink>
        <RouterLink v-if="session.user?.rol === 'ADMINISTRADOR'" to="/agenda">Agenda</RouterLink>
        <RouterLink v-if="session.user" to="/facturacion">{{ session.user.rol === 'CLIENTE' ? 'Mis documentos' : 'Facturación' }}</RouterLink>
      </nav>
      <div v-if="session.user" class="account">
        <span>{{ session.user.nombre }}</span>
        <button class="ghost" @click="salir">Cerrar sesión</button>
      </div>
      <div v-else class="account">
        <span>Modo visitante</span>
        <RouterLink class="ghost action" to="/login">Iniciar sesión</RouterLink>
      </div>
    </div>
  </header>
  <main class="container">
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <RouterView />
  </main>
  <footer>Vuelta y Letra · Plataforma académica de reciclaje PVAP</footer>
</template>
