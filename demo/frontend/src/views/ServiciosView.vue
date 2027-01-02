<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api.js'
import { session } from '../services/session.js'
import { pesos, frecuencias, kg } from '../services/format.js'

const lista = ref([])
const error = ref('')
const loading = ref(true)
onMounted(async () => {
  try { lista.value = await api('/servicios') }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
})
</script>

<template>
  <section class="page-heading heading-row">
    <div>
      <p class="eyebrow">{{ session.user ? 'Contratación' : 'Catálogo público · Visitante' }}</p>
      <h1>Servicios de reciclaje</h1>
      <p v-if="session.user">Selecciona el material que necesitas retirar. Revisa la tarifa y la cobertura antes de contratar.</p>
      <p v-else>Explora los contratos y planes de reciclaje disponibles, tarifas por material, cobertura y frecuencias. Inicia sesión como cliente para contratar.</p>
    </div>
    <RouterLink v-if="!session.user" class="primary action" to="/login">Iniciar sesión para contratar</RouterLink>
  </section>
  <p v-if="loading" role="status">Cargando servicios…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <p v-else-if="!lista.length" class="card">No hay servicios disponibles.</p>
  <div v-else class="grid">
    <article v-for="servicio in lista" :key="servicio.id" class="card service-card">
      <span class="tag">{{ servicio.material }}</span>
      <h2>{{ servicio.nombre }}</h2>
      <p>{{ servicio.detalleMaterial || servicio.descripcion }}</p>
      <p class="price">{{ pesos(servicio.tarifa) }} <small>/ {{ servicio.unidad }} + IVA</small></p>
      <dl>
        <dt>Máximo por retiro</dt><dd>{{ kg(servicio.maxKg) }}</dd>
        <dt>Cobertura</dt><dd>{{ servicio.comunas.join(', ') }}</dd>
        <dt>Frecuencia</dt><dd>{{ servicio.frecuencias.map(f => frecuencias[f]).join(', ') }}</dd>
      </dl>
      <RouterLink v-if="session.user" class="primary action" :to="'/contratar/' + servicio.id">Contratar servicio</RouterLink>
      <RouterLink v-else class="secondary action" :to="{ path: '/login', query: { next: '/contratar/' + servicio.id } }">Inicia sesión para contratar</RouterLink>
    </article>
  </div>
</template>
