<script setup>
import { ref, computed } from 'vue'
import { api } from '../services/api.js'
import { manana } from '../services/format.js'
import { borradorProgramacion, puedeGuardarProgramacion } from '../services/programacion.js'
import ContratoDatos from './ContratoDatos.vue'
import DocumentoPanel from './DocumentoPanel.vue'

const props = defineProps({ contrato: { type: Object, required: true } })
const emit = defineEmits(['updated'])
const contrato = computed(() => props.contrato)
const programacion = ref(null)
const programado = computed(() => contrato.value.estado === 'PROGRAMADO')
const guardarHabilitado = computed(() => puedeGuardarProgramacion(contrato.value, programacion.value))
const kilos = ref(null)
const motivo = ref('')
const respuestaSolicitud = ref('')
const cancelar = ref(false)
const busy = ref(false)
const error = ref('')
const terminal = computed(() => ['COMPLETADO', 'CANCELADO'].includes(contrato.value.estado))
const programable = computed(() => ['PENDIENTE_RECOLECCION', 'PROGRAMADO'].includes(contrato.value.estado))

function editar() {
  error.value = ''
  programacion.value = borradorProgramacion(contrato.value)
}

function descartar() {
  error.value = ''
  programacion.value = null
}

function guardar() {
  if (guardarHabilitado.value) modificar('/programacion', 'PATCH', programacion.value)
}

async function modificar(endpoint, method, body) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    const actualizado = await api('/contratos/' + contrato.value.id + endpoint, { method, body })
    programacion.value = null
    cancelar.value = false
    respuestaSolicitud.value = ''
    emit('updated', actualizado)
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}

function resolverSolicitud(aprobar) {
  if (!aprobar && !respuestaSolicitud.value.trim()) {
    error.value = 'Indica el motivo por el cual rechazas la solicitud de cancelación.'
    return
  }
  modificar('/resolver-cancelacion', 'POST', { aprobar, respuesta: respuestaSolicitud.value.trim() })
}
</script>

<template>
  <article class="card">
    <ContratoDatos :contrato="contrato" />
    <section v-if="!terminal && contrato.solicitudCancelacion" class="panel-solicitud" aria-label="Revisión de solicitud de cancelación">
      <h3>Revisar solicitud de cancelación del cliente</h3>
      <p><strong>Motivo enviado por el cliente:</strong> {{ contrato.motivoSolicitudCancelacion }}</p>
      <label>Respuesta del administrador (obligatoria si rechazas)
        <textarea v-model.trim="respuestaSolicitud" maxlength="400" rows="2" placeholder="Ej. Cancelación aprobada por solicitud del cliente / Rechazada porque el camión ya salió a ruta"></textarea>
      </label>
      <div class="button-row">
        <button type="button" class="primary" :disabled="busy" @click="resolverSolicitud(true)">Aprobar cancelación</button>
        <button type="button" class="danger" :disabled="busy" @click="resolverSolicitud(false)">Rechazar solicitud</button>
      </div>
    </section>
    <div v-if="!terminal" class="management">
      <button v-if="programable && !programacion && !cancelar" type="button" :disabled="busy"
              :class="programado ? 'secondary' : 'primary'" @click="editar">
        {{ programado ? 'Modificar programación' : 'Programar retiro' }}
      </button>
      <form v-if="programable && programacion" @submit.prevent="guardar" @keydown.esc.prevent="!busy && descartar()">
        <h3>{{ programado ? 'Modificar programación' : 'Programar retiro' }}</h3>
        <p class="note">Se conserva la franja del cliente. Al cambiar la fecha se comprueban el plazo, los cupos y la carga disponible del nuevo día.</p>
        <fieldset class="form-grid" :disabled="busy">
          <label>Fecha de retiro *<input v-model="programacion.fechaProgramada" type="date" :min="manana()" required /></label>
          <label>Encargado *<input v-model.trim="programacion.encargado" maxlength="100" required /></label>
          <label class="wide">Ruta<input v-model.trim="programacion.ruta" maxlength="200" /></label>
        </fieldset>
        <div class="button-row">
          <button class="primary" type="submit" :disabled="busy || !guardarHabilitado">
            {{ busy ? 'Guardando…' : programado ? 'Guardar cambios' : 'Guardar programación' }}
          </button>
          <button type="button" class="secondary" :disabled="busy" @click="descartar">Volver sin guardar</button>
        </div>
      </form>
      <button v-if="contrato.puedeIniciar && !programacion && !cancelar" class="secondary" type="button" :disabled="busy" @click="modificar('/estado', 'PATCH', { estado: 'EN_PROCESO' })">Iniciar retiro</button>
      <p v-else-if="programado && !contrato.puedeIniciar && !programacion && !cancelar" class="note">El inicio se habilita durante la franja programada. Actualiza la lista al comenzar el turno o reprograma si ya pasó.</p>
      <form v-if="contrato.estado === 'EN_PROCESO' && !cancelar" @submit.prevent="modificar('/cierre', 'POST', { pesoRealKg: kilos })">
        <h3>Registrar retiro realizado</h3>
        <label>Peso real de {{ contrato.material }} (kg) *<input v-model.number="kilos" type="number" required min="0.01" max="100000" step="0.01" /></label>
        <button class="primary" :disabled="busy">Completar retiro</button>
      </form>
      <button v-if="!cancelar && !programacion && !contrato.solicitudCancelacion" class="danger" type="button" :disabled="busy" @click="cancelar = true">Cancelar retiro</button>
      <form v-if="cancelar" @submit.prevent="modificar('/estado', 'PATCH', { estado: 'CANCELADO', motivo })">
        <p>Al cancelar se libera el cupo y el documento simulado queda sin efecto.</p>
        <label>Motivo de cancelación *<textarea v-model.trim="motivo" maxlength="400" required rows="2"></textarea></label>
        <div class="button-row"><button class="danger" :disabled="busy">Confirmar cancelación</button><button type="button" class="secondary" @click="cancelar = false">Volver</button></div>
      </form>
    </div>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <DocumentoPanel :key="contrato.estado" :contrato-id="contrato.id" />
  </article>
</template>

<style scoped>
fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
.panel-solicitud {
  background: #fff7e5;
  border: 1px solid #e3c178;
  border-radius: 10px;
  padding: 16px;
  margin-bottom: 16px;
}
.panel-solicitud h3 { margin: 0 0 8px; }
</style>
