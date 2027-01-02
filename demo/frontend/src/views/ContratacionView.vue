<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../services/api.js'
import { pesos, frecuencias, estimarMontos, kg, fechaCL, calcularFechaTermino, rangoContrato } from '../services/format.js'

import SelectorTurno from '../components/SelectorTurno.vue'


const selector = ref(null)
const revision = ref(null)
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
const exceso = computed(() => servicio.value && form.pesoEstimadoKg > servicio.value.maxKg)
const montos = computed(() => servicio.value && !exceso.value ? estimarMontos(servicio.value.tarifa, servicio.value.unidad, form.pesoEstimadoKg) : null)
const fechaTermino = computed(() => calcularFechaTermino(form.fechaPreferida, form.frecuencia))
onMounted(async () => {
  try {
    servicio.value = await api('/servicios/' + route.params.id)
    form.servicioId = servicio.value.id
    form.material = servicio.value.material
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
})
function revisar() {
  if (busy.value || !form.franjaHoraria || !montos.value) return
  error.value = ''
  revision.value.showModal()
}
async function contratar() {
  if (busy.value || !form.franjaHoraria || !montos.value || !revision.value.open) return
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
    revision.value.close()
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
      <form class="card" @submit.prevent="revisar">
        <h2>Datos de recolección</h2>
        <div class="form-grid">
          <label>Material<input :value="form.material" readonly /></label>
          <label>Peso estimado (kg) *
            <input v-model.number="form.pesoEstimadoKg" type="number" placeholder="Ej. 12,5" min="0.01"
                   :max="servicio.maxKg" step="0.01" :aria-invalid="!!exceso" aria-describedby="peso-ayuda" required />
            <small id="peso-ayuda" :class="{ alerta: exceso }" aria-live="polite">
              {{ exceso ? 'Superas el máximo de ' : 'Hasta ' }}{{ kg(servicio.maxKg) }} por retiro
            </small>
          </label>
          <label class="wide">Dirección *<input v-model.trim="form.direccionRetiro" minlength="5" maxlength="200" placeholder="Calle y número o referencia" required /></label>
          <label>Comuna *<select v-model="form.comuna" required><option value="" disabled>Seleccionar</option><option v-for="c in servicio.comunas" :key="c">{{ c }}</option></select></label>
          <label>Frecuencia *<select v-model="form.frecuencia" required><option value="" disabled>Seleccionar</option><option v-for="f in servicio.frecuencias" :key="f" :value="f">{{ frecuencias[f] }}</option></select></label>
          <p v-if="form.fechaPreferida && form.frecuencia" class="note wide vigencia-nota">
            <strong>Vigencia del contrato ({{ frecuencias[form.frecuencia] }}):</strong>
            {{ rangoContrato(form.fechaPreferida, fechaTermino) }}
          </p>
          <p v-else-if="form.frecuencia && form.frecuencia !== 'UNICA'" class="note wide">Selecciona la fecha de inicio para calcular el rango de vigencia del contrato.</p>
          <SelectorTurno ref="selector" :peso="form.pesoEstimadoKg" :exceso="exceso"
                         v-model:fecha="form.fechaPreferida" v-model:franja="form.franjaHoraria" />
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
        <button class="primary" :disabled="busy || !form.franjaHoraria || !montos">Revisar contratación</button>
      </form>
      <aside class="card summary">
        <h2>Resumen de contratación</h2>
        <p class="tag">{{ servicio.material }}</p>
        <p v-if="form.fechaPreferida">{{ fechaCL(form.fechaPreferida) }} · {{ form.franjaHoraria || 'Elige una franja' }}</p>
        <p v-if="form.fechaPreferida && form.frecuencia" class="note">Vigencia: {{ rangoContrato(form.fechaPreferida, fechaTermino) }}</p>
        <p v-if="form.comuna">{{ form.direccionRetiro }} · {{ form.comuna }}</p>
        <dl class="montos">
          <dt>Peso estimado</dt><dd>{{ form.pesoEstimadoKg > 0 ? kg(form.pesoEstimadoKg) : '—' }}</dd>
          <dt>Tarifa neta</dt><dd>{{ pesos(servicio.tarifa) }} / {{ servicio.unidad }}</dd>
          <dt>Neto</dt><dd>{{ montos ? pesos(montos.neto) : '—' }}</dd>
          <dt>IVA (19 %)</dt><dd>{{ montos ? pesos(montos.iva) : '—' }}</dd>
        </dl>
        <hr><p>Total estimado</p><p class="price">{{ montos ? pesos(montos.total) : '—' }}</p>
        <p class="note">Al contratar se reserva un cupo. El administrador confirma la programación. El documento simulado se calcula con el peso estimado o la tarifa fija.</p>
      </aside>
    </div>
    <dialog ref="revision" aria-labelledby="titulo-revision" @cancel="busy && $event.preventDefault()">
      <p class="eyebrow">Último paso</p>
      <h2 id="titulo-revision">Confirma los datos del retiro</h2>
      <p>{{ servicio.nombre }} · {{ kg(form.pesoEstimadoKg) }}</p>
      <p>{{ form.direccionRetiro }}, {{ form.comuna }}<br>{{ fechaCL(form.fechaPreferida) }} · {{ form.franjaHoraria }}</p>
      <p v-if="form.frecuencia"><strong>Vigencia ({{ frecuencias[form.frecuencia] }}):</strong> {{ rangoContrato(form.fechaPreferida, fechaTermino) }}</p>
      <p>{{ form.tipoDocumento === 'FACTURA_SIMULADA' ? 'Factura simulada · ' + form.razonSocialReceptor : 'Boleta simulada' }}</p>
      <p class="price">Total {{ pesos(montos?.total) }}</p>
      <p class="note">Al confirmar se reserva un cupo y se genera un documento simulado para este retiro.</p>
      <div class="button-row">
        <button type="button" class="secondary" :disabled="busy" @click="revision.close()">Volver a editar</button>
        <button type="button" class="primary" :disabled="busy" @click="contratar">{{ busy ? 'Guardando…' : 'Confirmar contratación' }}</button>
      </div>
    </dialog>
  </template>
</template>

<style scoped>
dialog { width: min(480px, 94vw); color: inherit; border: 1px solid var(--border); border-radius: 16px; padding: 26px; overflow-wrap: anywhere; }
dialog::backdrop { background: #0b2e2499; }
.alerta { color: #9c2922; }
input[aria-invalid=true] { border-color: #9c2922; }
</style>
