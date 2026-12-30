<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api.js'
import { estados } from '../services/format.js'
import GestionContrato from '../components/GestionContrato.vue'
import ListadoRetiros from '../components/ListadoRetiros.vue'

const contratos = ref([])
const error = ref('')
const loading = ref(false)
const aviso = ref('')
async function cargar() {
  if (loading.value) return
  loading.value = true
  error.value = ''
  aviso.value = ''
  try { contratos.value = await api('/contratos') }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
function actualizar(contrato) {
  aviso.value = 'Retiro actualizado: ' + estados[contrato.estado]
  contratos.value = contratos.value.map(c => c.id === contrato.id ? contrato : c)
}
onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row">
    <div><p class="eyebrow">Administración operacional</p><h1>Gestión de retiros</h1><p>Programa, inicia y registra el resultado de las recolecciones.</p></div>
    <button class="secondary" :disabled="loading" @click="cargar">Actualizar</button>
  </section>
  <p v-if="aviso" class="success" role="status">{{ aviso }}</p>
  <p v-if="loading" role="status">Cargando retiros…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <p v-else-if="!contratos.length" class="card">No hay contratos registrados.</p>
  <ListadoRetiros v-else :contratos="contratos" v-slot="{ contrato }">
    <GestionContrato :key="contrato.id" :contrato="contrato" @updated="actualizar" />
  </ListadoRetiros>
</template>
