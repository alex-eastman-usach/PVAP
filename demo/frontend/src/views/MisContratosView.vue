<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../services/api.js'
import ListadoRetiros from '../components/ListadoRetiros.vue'
import ContratoDatos from '../components/ContratoDatos.vue'
import DocumentoPanel from '../components/DocumentoPanel.vue'

const contratos = ref([])
const error = ref('')
const loading = ref(false)
const route = useRoute()
const mostrarAviso = ref(true)
const nuevo = computed(() => mostrarAviso.value && contratos.value.find(c => c.codigo === route.query.nuevo))

async function cargar() {
  loading.value = true
  error.value = ''
  try { contratos.value = await api('/contratos/mis-contratos') }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row">
    <div><p class="eyebrow">Seguimiento</p><h1>Mis contratos</h1><p>Consulta la programación y el resultado de tus retiros.</p></div>
    <button class="secondary" :disabled="loading" @click="mostrarAviso = false; cargar()">Actualizar seguimiento</button>
  </section>
  <p v-if="nuevo" class="success" role="status">Contratación registrada. Código de seguimiento: <strong>{{ nuevo.codigo }}</strong>.</p>
  <p v-if="loading" role="status">Cargando contratos…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <div v-else-if="!contratos.length" class="card"><p>Aún no tienes contratos.</p><RouterLink class="primary action" to="/servicios">Ver servicios</RouterLink></div>
  <ListadoRetiros v-else :contratos="contratos" v-slot="{ contrato }">
    <article :key="contrato.id" class="card">
      <ContratoDatos :contrato="contrato" />
      <DocumentoPanel :contrato-id="contrato.id" />
    </article>
  </ListadoRetiros>
</template>
