<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../services/api.js'
import { pesos, frecuencias, estimarMontos } from '../services/format.js'

import SelectorTurno from '../components/SelectorTurno.vue'
import { fechaCorta } from '../services/agenda.js'

const selector = ref(null)
const route = useRoute()
const router = useRouter()
const servicio = ref(null)
const error = ref('')
const campos = ref({})
const loading = ref(true)
const busy = ref(false)
const form = reactive({
  servicioId: null, material: '', pesoEstimadoKg: null, direccionRetiro: '', comuna: '',
  fechaPreferida: '', franjaHoraria: '', frecuencia: '', observaciones: '',
  tipoDocumento: 'BOLETA_SIMULADA', rutReceptor: '', razonSocialReceptor: '', giro: '', aceptaPolitica: false
})
const montos = computed(() => servicio.value ? estimarMontos(servicio.value.tarifa, servicio.value.unidad, form.pesoEstimadoKg) : null)
onMounted(async () => {
  try {
    servicio.value = await api('/servicios/' + route.params.id)
    form.servicioId = servicio.value.id
    form.material = servicio.value.material
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
})
async function contratar() {
  if (busy.value || !form.franjaHoraria) return
  busy.value = true
  error.value = ''
  campos.value = {}
  try {
    const datos = { ...form }
    if (datos.tipoDocumento === 'BOLETA_SIMULADA') {
      delete datos.rutReceptor
      delete datos.razonSocialReceptor
      delete datos.giro
    }
    const creado = await api('/contratos', { method: 'POST', body: datos })
    await router.push({ path: '/mis-contratos', query: { nuevo: creado.codigo } })
  } catch (e) {
    error.value = e.message
    campos.value = e.campos || {}
    if (e.status === 409 || /anticipación|posterior a hoy/.test(e.message)) selector.value.actualizar()
  } finally { busy.value = false }
}
</script>

<template>
  <RouterLink to="/servicios" class="back">← Volver a servicios</RouterLink>
  <p v-if="loading" role="status">Cargando servicio…</p>
  <p v-else-if="!servicio" class="error" role="alert">{{ error }}</p>
  <template v-else>
    <section class="page-heading">
      <p class="eyebrow">Solicitud de retiro</p><h1>{{ servicio.nombre }}</h1>
      <p>Los campos marcados con * son obligatorios.</p>
    </section>
    <div class="form-layout">
      <form class="card" @submit.prevent="contratar">
        <h2>Datos de recolección</h2>
        <div class="form-grid">
          <label>Material<input :value="form.material" readonly /></label>
          <label>Peso estimado (kg) *<input v-model.number="form.pesoEstimadoKg" type="number" placeholder="Ej. 12,5" min="0.01" max="100000" step="0.01" required /></label>
          <label class="wide">Dirección *<input v-model.trim="form.direccionRetiro" maxlength="200" placeholder="Calle y número" required /></label>
          <label>Comuna *<select v-model="form.comuna" required><option value="" disabled>Seleccionar</option><option v-for="c in servicio.comunas" :key="c">{{ c }}</option></select></label>
          <label>Frecuencia *<select v-model="form.frecuencia" required><option value="" disabled>Seleccionar</option><option v-for="f in servicio.frecuencias" :key="f" :value="f">{{ frecuencias[f] }}</option></select></label>
          <p v-if="form.frecuencia && form.frecuencia !== 'UNICA'" class="note wide">El prototipo registra la frecuencia solicitada y programa un único retiro.</p>
          <SelectorTurno ref="selector" v-model:fecha="form.fechaPreferida" v-model:franja="form.franjaHoraria" />
          <label class="wide">Observaciones<textarea v-model="form.observaciones" maxlength="400" rows="3"></textarea></label>
        </div>
        <h2>Documento simulado</h2>
        <label>Tipo de documento *<select v-model="form.tipoDocumento"><option value="BOLETA_SIMULADA">Boleta (persona natural)</option><option value="FACTURA_SIMULADA">Factura (persona jurídica)</option></select></label>
        <div v-if="form.tipoDocumento === 'FACTURA_SIMULADA'" class="form-grid">
          <label>RUT receptor *<input v-model.trim="form.rutReceptor" placeholder="12.345.678-5" maxlength="15" required /></label>
          <label>Razón social *<input v-model.trim="form.razonSocialReceptor" maxlength="120" required /></label>
          <label class="wide">Giro *<input v-model.trim="form.giro" maxlength="120" required /></label>
        </div>
        <p class="note">El documento simulado carece de valor tributario. Utiliza datos ficticios.</p>
        <label class="check"><input v-model="form.aceptaPolitica" type="checkbox" required /> Acepto que se registren los datos ingresados para gestionar el retiro y la documentación simulada de este proyecto académico.</label>
        <div v-if="error" class="error" role="alert">
          {{ error }}<ul v-if="Object.keys(campos).length"><li v-for="(mensaje, campo) in campos" :key="campo">{{ campo }} — {{ mensaje }}</li></ul>
        </div>
        <button class="primary" :disabled="busy || !form.franjaHoraria">{{ busy ? 'Guardando…' : 'Confirmar contratación' }}</button>
      </form>
      <aside class="card summary">
        <h2>Resumen de contratación</h2>
        <p class="tag">{{ servicio.material }}</p>
        <p v-if="form.fechaPreferida">{{ fechaCorta(form.fechaPreferida) }} · {{ form.franjaHoraria || 'Elige una franja' }}</p>
        <dl class="montos">
          <dt>Tarifa neta</dt><dd>{{ pesos(servicio.tarifa) }} / {{ servicio.unidad }}</dd>
          <dt>Neto</dt><dd>{{ montos ? pesos(montos.neto) : '—' }}</dd>
          <dt>IVA (19 %)</dt><dd>{{ montos ? pesos(montos.iva) : '—' }}</dd>
        </dl>
        <hr><p>Total estimado</p><p class="price">{{ montos ? pesos(montos.total) : '—' }}</p>
        <p class="note">Al contratar se reserva un cupo. El administrador confirma la programación. El documento simulado se calcula con el peso estimado o la tarifa fija.</p>
      </aside>
    </div>
  </template>
</template>
