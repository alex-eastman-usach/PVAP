<script setup>
import { ref, watch } from 'vue'
import { api } from '../services/api.js'
import { pesos } from '../services/format.js'
import { recepciones, tipos } from '../services/facturacion.js'

const props = defineProps({
  contratoId: { type: Number, required: true },
  inicial: { type: Object, default: null }
})
const emit = defineEmits(['updated'])
const documento = ref(props.inicial)
const error = ref('')
const busy = ref(false)
watch(() => props.inicial, d => { documento.value = d })

async function cargar(reintento = false) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    documento.value = await api('/contratos/' + props.contratoId + '/documento' + (reintento ? '/reintento' : ''),
      reintento ? { method: 'POST' } : {})
    if (reintento) emit('updated', documento.value)
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
</script>

<template>
  <div :class="{ 'document-panel': !inicial }">
    <button v-if="!documento" type="button" class="secondary" :disabled="busy" @click="cargar()">Ver documento simulado</button>
    <template v-else>
      <div class="contract-header">
        <div>
          <h3>{{ tipos[documento.tipoDocumento] }} simulada · {{ documento.folio }}</h3>
          <p v-if="inicial" class="code">{{ documento.cliente }} · {{ documento.codigo }}</p>
        </div>
        <span class="status" :data-state="documento.estado">{{ recepciones[documento.estado] }}</span>
      </div>
      <dl class="details doc-data">
        <div><dt>Receptor</dt><dd>{{ documento.receptor }}<small>{{ documento.rutReceptor }}</small></dd></div>
        <div v-if="documento.giro"><dt>Giro</dt><dd>{{ documento.giro }}</dd></div>
        <div><dt>Neto</dt><dd>{{ pesos(documento.neto) }}</dd></div>
        <div><dt>IVA (19 %)</dt><dd>{{ pesos(documento.iva) }}</dd></div>
        <div><dt>Total</dt><dd><strong>{{ pesos(documento.total) }}</strong></dd></div>
      </dl>
      <div class="acciones-doc">
        <div class="note">
          <p>{{ documento.detalleRecepcion || 'Pendiente de recepción simulada.' }}</p>
          <span>Intentos · {{ documento.intentos }}</span>
          <span v-if="documento.fechaEmision"> · Emisión {{ documento.fechaEmision.replace('T', ' ').slice(0, 16) }}</span>
        </div>
        <a v-if="documento.estado === 'ACEPTADO'" class="secondary action" :href="'/api/contratos/' + contratoId + '/documento/pdf'">Descargar PDF</a>
        <button v-else-if="['PENDIENTE', 'RECHAZADO'].includes(documento.estado)" class="primary" type="button" :disabled="busy" @click="cargar(true)">{{ busy ? 'Enviando…' : 'Reintentar recepción' }}</button>
      </div>
    </template>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
  </div>
</template>
