<script setup>
import { ref, watch } from 'vue'
import { api } from '../services/api.js'
import { pesos, fechaCL } from '../services/format.js'
import { recepciones, tipos } from '../services/facturacion.js'

const props = defineProps({
  contratoId: { type: Number, required: true },
  inicial: { type: Object, default: null }
})
const emit = defineEmits(['updated'])
const documento = ref(props.inicial)
const expandido = ref(!props.inicial)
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
      <div class="resumen-doc">
        <span>Contratado el {{ fechaCL(documento.fechaContratacion) }}</span>
        <strong>{{ pesos(documento.total) }}</strong>
        <button class="enlace" type="button" :aria-expanded="expandido" @click="expandido = !expandido">
          {{ expandido ? 'Ocultar detalle' : 'Ver detalle e historial' }}
        </button>
        <a v-if="documento.estado === 'ACEPTADO'" class="secondary action" :href="'/api/contratos/' + contratoId + '/documento/pdf'">Descargar PDF</a>
        <button v-else-if="['PENDIENTE', 'RECHAZADO'].includes(documento.estado)" class="primary" type="button" :disabled="busy" @click="cargar(true)">{{ busy ? 'Enviando…' : 'Reintentar recepción' }}</button>
      </div>
      <p v-if="documento.estado !== 'ACEPTADO'" class="mensaje">{{ documento.detalleRecepcion || 'Pendiente de recepción simulada.' }}</p>
      <div v-if="expandido" class="detalle">
        <dl class="details doc-data">
          <div><dt>Receptor</dt><dd>{{ documento.receptor }}<small>{{ documento.rutReceptor }}</small></dd></div>
          <div v-if="documento.giro"><dt>Giro</dt><dd>{{ documento.giro }}</dd></div>
          <div><dt>Neto</dt><dd>{{ pesos(documento.neto) }}</dd></div>
          <div><dt>IVA (19 %)</dt><dd>{{ pesos(documento.iva) }}</dd></div>
          <div><dt>Emisión</dt><dd>{{ documento.fechaEmision ? fechaCL(documento.fechaEmision) : 'Sin emitir' }}</dd></div>
        </dl>
        <h4>Historial de recepción · {{ documento.intentos }} {{ documento.intentos === 1 ? 'intento' : 'intentos' }}</h4>
        <p class="note" v-if="documento.intentos > documento.historial.length">Solo se conservó la última respuesta anterior a la actualización.</p>
        <ul v-if="documento.historial.length">
          <li v-for="h in documento.historial" :key="h.numero">
            <strong>Intento {{ h.numero }} · {{ recepciones[h.estado] }}</strong>
            · {{ h.fecha ? fechaCL(h.fecha) : 'Fecha sin registro' }}
            <div v-if="h.detalle">{{ h.detalle }}</div>
          </li>
        </ul>
      </div>
    </template>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
  </div>
</template>


<style scoped>
.resumen-doc { display: flex; flex-wrap: wrap; gap: 10px 22px; align-items: center; }
.resumen-doc span, .mensaje, li { color: var(--muted); font-size: .9rem; }
.resumen-doc strong { font-size: 1.2rem; margin-right: auto; color: var(--deep); }
.mensaje { margin: 10px 0 0; }
.detalle { border-top: 1px solid var(--border); margin-top: 16px; padding-top: 16px; }
h4 { margin: 0 0 8px; }
ul { margin: 0; padding-left: 20px; }
li { margin: 8px 0; }
</style>
