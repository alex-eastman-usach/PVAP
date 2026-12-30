<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { api } from '../services/api.js'
import { sumarDias, estadoTurno, fechaCorta, cabeEnTurno } from '../services/agenda.js'
import { kg } from '../services/format.js'

const props = defineProps({ peso: [Number, String], exceso: Boolean })
const fecha = defineModel('fecha', { required: true })
const franja = defineModel('franja', { required: true })
const agenda = ref(null)
const error = ref('')
const cargando = ref(false)
const turnos = computed(() => agenda.value?.turnos.filter(t => t.fecha === fecha.value) || [])
const disponible = t => !props.exceso && cabeEnTurno(t, props.peso)
const siguiente = computed(() => agenda.value?.turnos.find(t => t.fecha > fecha.value && disponible(t)))
watch(() => props.peso, () => {
  const elegido = turnos.value.find(t => t.franja === franja.value)
  if (elegido && !disponible(elegido)) franja.value = ''
})
let peticion = 0

async function cargar(inicial = false, dia = fecha.value) {
  const id = ++peticion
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
  // El padre propaga v-model en el próximo render. Consultar la fecha recién elegida.
  cargar(false, dia)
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
    <p v-else-if="exceso" class="note" role="status">Corrige el peso estimado para elegir un turno. El máximo por retiro es el mismo para todas las fechas.</p>
    <template v-else-if="fecha">
      <div class="turnos" aria-live="polite">
        <label v-for="t in turnos" :key="t.franja" class="turno" :class="{ marcado: franja === t.franja, agotado: !disponible(t) }">
          <input type="radio" v-model="franja" name="turno" :value="t.franja" :disabled="!disponible(t)" required />
          <span>{{ t.franja }}
            <small v-if="t.disponibles && !disponible(t)">El peso supera los {{ kg(t.restantesKg) }} disponibles</small>
            <small v-else>{{ estadoTurno(t) }}<template v-if="t.disponibles"> · {{ kg(t.restantesKg) }} disponibles</template></small>
          </span>
        </label>
      </div>
      <p v-if="!turnos.some(disponible)" class="note" role="status">
        Elige otro día.
        <button v-if="siguiente" class="enlace" type="button" @click="elegirFecha(siguiente.fecha)">Ver {{ fechaCorta(siguiente.fecha) }}</button>
      </p>
    </template>
  </fieldset>
</template>
