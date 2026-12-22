<script setup>
import { ref } from 'vue'
import { api } from '../services/api.js'
import { pesos } from '../services/format.js'

const props = defineProps({ contratoId: { type: Number, required: true } })
const documento = ref(null)
const error = ref('')
const busy = ref(false)
const estados = { PENDIENTE: 'Pendiente de recepción', RECHAZADO: 'Rechazado', ACEPTADO: 'Aceptado' }

async function cargar(reintento = false) {
  busy.value = true
  error.value = ''
  try {
    documento.value = await api('/contratos/' + props.contratoId + '/documento' + (reintento ? '/reintento' : ''),
      reintento ? { method: 'POST' } : {})
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
</script>

<template>
  <div class="document-panel">
    <button v-if="!documento" type="button" class="secondary" :disabled="busy" @click="cargar()">Ver documento simulado</button>
    <div v-else>
      <h3>{{ documento.tipoDocumento === 'FACTURA_SIMULADA' ? 'Factura simulada' : 'Boleta simulada' }}</h3>
      <p>{{ documento.folio }} · {{ estados[documento.estado] || documento.estado }}</p>
      <p>{{ documento.detalleRecepcion }}</p>
      <p>Neto {{ pesos(documento.neto) }} · IVA {{ pesos(documento.iva) }} · Total {{ pesos(documento.total) }}</p>
      <a v-if="documento.estado === 'ACEPTADO'" class="secondary action" :href="'/api/contratos/' + contratoId + '/documento/pdf'">Descargar PDF</a>
      <button v-else class="secondary" type="button" :disabled="busy" @click="cargar(true)">Reintentar recepción</button>
    </div>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
  </div>
</template>
