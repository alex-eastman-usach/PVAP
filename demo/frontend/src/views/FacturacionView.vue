<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { api } from '../services/api.js'
import { session } from '../services/session.js'
import { pesos } from '../services/format.js'
import { recepciones, tipos, filtrarDocumentos, resumen } from '../services/facturacion.js'
import DocumentoPanel from '../components/DocumentoPanel.vue'

const lista = ref([])
const cargando = ref(true)
const error = ref('')
const aviso = ref('')
const filtros = reactive({ texto: '', estado: '', tipo: '' })
const visibles = computed(() => filtrarDocumentos(lista.value, filtros))
const cifras = computed(() => resumen(visibles.value))

async function cargar() {
  cargando.value = true
  error.value = ''
  aviso.value = ''
  try { lista.value = await api('/contratos/documentos') }
  catch (e) { error.value = e.message }
  finally { cargando.value = false }
}

function actualizar(doc) {
  lista.value = lista.value.map(d => d.id === doc.id ? doc : d)
  aviso.value = doc.folio + ' · ' + recepciones[doc.estado] + '. Se conservó el folio.'
}
onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row">
    <div>
      <p class="eyebrow">Boletas y facturas</p>
      <h1>{{ session.user?.rol === 'ADMINISTRADOR' ? 'Gestionar facturación' : 'Mis documentos' }}</h1>
      <p>Consulta los documentos de los retiros. La recepción del SII es simulada y los PDF carecen de valor tributario.</p>
    </div>
    <button class="secondary" @click="cargar" :disabled="cargando">Actualizar</button>
  </section>
  <div class="toolbar filtros">
    <label>Buscar<input v-model="filtros.texto" type="search" placeholder="Folio, contrato, cliente o RUT" /></label>
    <label>Documento<select v-model="filtros.tipo"><option value="">Todos</option><option v-for="(tipo, clave) in tipos" :key="clave" :value="clave">{{ tipo }}</option></select></label>
    <label>Estado<select v-model="filtros.estado"><option value="">Todos</option><option v-for="(estado, clave) in recepciones" :key="clave" :value="clave">{{ estado }}</option></select></label>
  </div>
  <p v-if="cargando" role="status">Cargando documentos…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <template v-else>
    <dl class="metricas" aria-label="Resumen según los filtros">
      <div><dt>Resultados</dt><dd>{{ visibles.length }}</dd></div>
      <div><dt>Por resolver</dt><dd>{{ cifras.porResolver }}</dd></div>
      <div><dt>Aceptados</dt><dd>{{ cifras.aceptados }}</dd></div>
      <div><dt>Total aceptado</dt><dd>{{ pesos(cifras.total) }}</dd></div>
    </dl>
    <p v-if="aviso" class="success" role="status">{{ aviso }}</p>
    <p v-if="!visibles.length" class="card">{{ lista.length ? 'No hay coincidencias. Prueba con otros filtros.' : 'Todavía no hay documentos asociados.' }}</p>
    <div v-else class="stack">
      <article class="card" v-for="d in visibles" :key="d.id">
        <DocumentoPanel :contrato-id="d.contratoId" :inicial="d" @updated="actualizar" />
      </article>
    </div>
  </template>
</template>
