<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api.js'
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
  <section class="page-heading">
    <p class="eyebrow">Contratación</p>
    <h1>Servicios de reciclaje</h1>
    <p>Selecciona el material que necesitas retirar. Revisa la tarifa y la cobertura antes de contratar.</p>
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
      <RouterLink class="primary action" :to="'/contratar/' + servicio.id">Contratar servicio</RouterLink>
    </article>
  </div>
</template>
