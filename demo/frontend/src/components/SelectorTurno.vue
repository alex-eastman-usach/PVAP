<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../services/api.js'
import { sumarDias, estadoTurno, fechaCorta } from '../services/agenda.js'

const fecha = defineModel('fecha', { required: true })
const franja = defineModel('franja', { required: true })
const agenda = ref(null)
const error = ref('')
const cargando = ref(false)
const turnos = computed(() => agenda.value?.turnos.filter(t => t.fecha === fecha.value) || [])
const siguiente = computed(() => agenda.value?.turnos.find(t => t.fecha > fecha.value && t.disponibles))
let peticion = 0

async function cargar(inicial = false) {
  const id = ++peticion
  const dia = fecha.value
  franja.value = ''
  error.value = ''
  cargando.value = true
  try {
    const datos = await api('/contratos/disponibilidad' + (dia ? '?desde=' + dia : ''))
    if (id !== peticion) return
    agenda.value = datos
    if (inicial) fecha.value = datos.turnos.find(t => t.disponibles)?.fecha || sumarDias(datos.hoy, 1)
  } catch (e) {
    if (id === peticion) error.value = e.message
  } finally {
    if (id === peticion) cargando.value = false
  }
}

function elegirFecha(dia) {
  fecha.value = dia
  cargar()
}

onMounted(() => cargar(true))
defineExpose({ actualizar: cargar })
</script>

<template>
  <fieldset class="wide selector">
    <legend>Horario de retiro *</legend>
    <p v-if="agenda" class="note">Reserva con al menos {{ agenda.anticipacionHoras }} horas de anticipación. Horarios de Santiago, desde mañana.</p>
    <label>Fecha preferida *
      <input :value="fecha" type="date" :min="agenda && sumarDias(agenda.hoy, 1)" required
             @change="elegirFecha($event.target.value)" />
    </label>
    <p v-if="cargando" role="status">Consultando cupos…</p>
    <div v-else-if="error" role="alert" class="error">{{ error }} <button type="button" class="secondary" @click="cargar(!fecha)">Reintentar</button></div>
    <template v-else-if="fecha">
      <div class="turnos" aria-live="polite">
        <label v-for="t in turnos" :key="t.franja" class="turno" :class="{ marcado: franja === t.franja, agotado: !t.disponibles }">
          <input type="radio" v-model="franja" name="turno" :value="t.franja" :disabled="!t.disponibles" required />
          <span>{{ t.franja }}<small>{{ estadoTurno(t) }}</small></span>
        </label>
      </div>
      <p v-if="!turnos.some(t => t.disponibles)" class="note" role="status">
        Elige otro día.
        <button v-if="siguiente" class="enlace" type="button" @click="elegirFecha(siguiente.fecha)">Ver {{ fechaCorta(siguiente.fecha) }}</button>
      </p>
    </template>
  </fieldset>
</template>
