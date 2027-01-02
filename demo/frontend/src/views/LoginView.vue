<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login, session } from '../services/session.js'

const email = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)
const mostrar = ref(false)
const route = useRoute()
const router = useRouter()

async function entrar() {
  busy.value = true
  error.value = ''
  try {
    await login(email.value, password.value)
    const next = typeof route.query.next === 'string' && route.query.next.startsWith('/') ? route.query.next : null
    if (session.user.rol === 'ADMINISTRADOR') {
      await router.push('/retiros')
    } else {
      await router.push(next || '/servicios')
    }
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
</script>

<template>
  <section class="login-layout">
    <div class="login-intro">
      <span class="eyebrow">Reciclaje responsable</span>
      <h1>Dale una nueva vida a tus materiales.</h1>
      <p>Contrata un retiro y consulta su avance desde tu cuenta de Vuelta y Letra.</p>
      <RouterLink class="secondary action" to="/servicios">Ver planes y servicios sin iniciar sesión</RouterLink>
    </div>
    <form class="card login-card" @submit.prevent="entrar">
      <h2>Iniciar sesión</h2>
      <label>Correo electrónico<input v-model="email" type="email" autocomplete="username" required maxlength="120" /></label>
      <label for="clave">Contraseña</label>
      <div class="clave">
        <input id="clave" v-model="password" :type="mostrar ? 'text' : 'password'" autocomplete="current-password" required />
        <button type="button" class="enlace" :aria-pressed="mostrar" @click="mostrar = !mostrar">
          {{ mostrar ? 'Ocultar' : 'Mostrar' }}
        </button>
      </div>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button class="primary" :disabled="busy">{{ busy ? 'Ingresando…' : 'Ingresar' }}</button>
    </form>
  </section>
</template>

<style scoped>
label[for="clave"] { margin-bottom: 5px; }
.clave { position: relative; margin-bottom: 16px; }
.clave input { padding-right: 6rem; }
.clave button { position: absolute; inset: 0 10px 0 auto; width: auto; font-size: .85rem; }
</style>
