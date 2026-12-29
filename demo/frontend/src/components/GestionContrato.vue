<script setup>
import { reactive, ref, computed } from 'vue'
import { api } from '../services/api.js'
import { manana } from '../services/format.js'
import ContratoDatos from './ContratoDatos.vue'
import DocumentoPanel from './DocumentoPanel.vue'

const props = defineProps({ contrato: { type: Object, required: true } })
const emit = defineEmits(['updated'])
const contrato = computed(() => props.contrato)
const programacion = reactive({
  fechaProgramada: props.contrato.fechaProgramada || (props.contrato.fechaPreferida >= manana() ? props.contrato.fechaPreferida : manana()),
  encargado: props.contrato.encargado || '',
  ruta: props.contrato.ruta || ''
})
const kilos = ref(null)
const motivo = ref('')
const cancelar = ref(false)
const busy = ref(false)
const error = ref('')
const terminal = computed(() => ['COMPLETADO', 'CANCELADO'].includes(contrato.value.estado))
const programable = computed(() => ['PENDIENTE_RECOLECCION', 'PROGRAMADO'].includes(contrato.value.estado))
async function modificar(endpoint, method, body) {
  busy.value = true
  error.value = ''
  try {
    const actualizado = await api('/contratos/' + contrato.value.id + endpoint, { method, body })
    cancelar.value = false
    emit('updated', actualizado)
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
</script>

<template>
  <article class="card">
    <ContratoDatos :contrato="contrato" />
    <div v-if="!terminal" class="management">
      <form v-if="programable" @submit.prevent="modificar('/programacion', 'PATCH', programacion)">
        <h3>{{ contrato.estado === 'PROGRAMADO' ? 'Modificar programación' : 'Programar retiro' }}</h3>
        <div class="form-grid">
          <label>Fecha de retiro *<input v-model="programacion.fechaProgramada" type="date" :min="manana()" required /></label>
          <label>Encargado *<input v-model.trim="programacion.encargado" maxlength="100" required /></label>
          <label class="wide">Ruta<input v-model.trim="programacion.ruta" maxlength="200" /></label>
        </div>
        <button class="primary" :disabled="busy">Guardar programación</button>
      </form>
      <button v-if="contrato.estado === 'PROGRAMADO'" class="secondary" type="button" :disabled="busy" @click="modificar('/estado', 'PATCH', { estado: 'EN_PROCESO' })">Iniciar retiro</button>
      <form v-if="contrato.estado === 'EN_PROCESO'" @submit.prevent="modificar('/cierre', 'POST', { pesoRealKg: kilos })">
        <h3>Registrar retiro realizado</h3>
        <label>Peso real de {{ contrato.material }} (kg) *<input v-model.number="kilos" type="number" required min="0.01" max="100000" step="0.01" /></label>
        <button class="primary" :disabled="busy">Completar retiro</button>
      </form>
      <button v-if="!cancelar" class="danger" type="button" :disabled="busy" @click="cancelar = true">Cancelar retiro</button>
      <form v-else @submit.prevent="modificar('/estado', 'PATCH', { estado: 'CANCELADO', motivo })">
        <label>Motivo de cancelación *<textarea v-model.trim="motivo" maxlength="400" required rows="2"></textarea></label>
        <div class="button-row"><button class="danger" :disabled="busy">Confirmar cancelación</button><button type="button" class="secondary" @click="cancelar = false">Volver</button></div>
      </form>
    </div>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <DocumentoPanel :contrato-id="contrato.id" />
  </article>
</template>
