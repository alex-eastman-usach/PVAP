<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api.js'
import { estados } from '../services/format.js'
import GestionContrato from '../components/GestionContrato.vue'

const contratos = ref([])
const filtro = ref('')
const error = ref('')
const loading = ref(false)
const aviso = ref('')
let requestId = 0

async function cargar() {
  const current = ++requestId
  loading.value = true
  error.value = ''
  try {
    const lista = await api('/contratos' + (filtro.value ? '?estado=' + filtro.value : ''))
    if (current === requestId) contratos.value = lista
  } catch (e) {
    if (current === requestId) error.value = e.message
  } finally {
    if (current === requestId) loading.value = false
  }
}
function actualizar(contrato) {
  aviso.value = 'Retiro actualizado: ' + estados[contrato.estado]
  if (filtro.value && filtro.value !== contrato.estado) {
    contratos.value = contratos.value.filter(c => c.id !== contrato.id)
  } else {
    contratos.value = contratos.value.map(c => c.id === contrato.id ? contrato : c)
  }
}
onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row"><div><p class="eyebrow">Administración operacional</p><h1>Gestión de retiros</h1><p>Programa, inicia y registra el resultado de las recolecciones.</p></div></section>
  <div class="toolbar">
    <label>Filtrar por estado<select v-model="filtro" @change="cargar"><option value="">Todos los estados</option><option v-for="(nombre, estado) in estados" :key="estado" :value="estado">{{ nombre }}</option></select></label>
    <button class="secondary" :disabled="loading" @click="cargar">Actualizar</button>
  </div>
  <p v-if="aviso" class="success" role="status">{{ aviso }}</p>
  <p v-if="loading" role="status">Cargando retiros…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <p v-else-if="!contratos.length" class="card">No hay contratos para el estado seleccionado.</p>
  <div v-else class="stack">
    <GestionContrato v-for="contrato in contratos" :key="contrato.id" :contrato="contrato" @updated="actualizar" />
  </div>
</template>
