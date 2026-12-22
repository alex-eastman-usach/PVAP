<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login, session } from '../services/session.js'

const email = ref('')
const password = ref('')
const error = ref('')
const busy = ref(false)
const router = useRouter()

async function entrar() {
  busy.value = true
  error.value = ''
  try {
    await login(email.value, password.value)
    await router.push(session.user.rol === 'ADMINISTRADOR' ? '/retiros' : '/servicios')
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
    </div>
    <form class="card login-card" @submit.prevent="entrar">
      <h2>Iniciar sesión</h2>
      <label>Correo electrónico<input v-model="email" type="email" autocomplete="username" required maxlength="120" /></label>
      <label>Contraseña<input v-model="password" type="password" autocomplete="current-password" required /></label>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <button class="primary" :disabled="busy">{{ busy ? 'Ingresando…' : 'Ingresar' }}</button>
    </form>
  </section>
</template>
