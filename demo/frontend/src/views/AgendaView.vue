<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../services/api.js'
import { agruparDias, estadoTurno, fechaCorta, mapa, sumarDias, recorridosCompartidos } from '../services/agenda.js'
import { estados, kg } from '../services/format.js'
import MapaRuta from '../components/MapaRuta.vue'

const semana = ref([])
const indice = ref(0)
const error = ref('')
const cargando = ref(false)
const dia = computed(() => semana.value[indice.value])
const desde = computed(() => semana.value[0]?.fecha)
const kilos = computed(() => dia.value.visitas.reduce((total, v) => total + v.kilos, 0))
const recorridos = computed(() => recorridosCompartidos(dia.value?.visitas || []))
const titulo = computed(() => new Intl.DateTimeFormat('es-CL', {
  weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC'
}).format(new Date(dia.value.fecha + 'T12:00:00Z')))

async function cargar(fecha, seleccionado = 0) {
  if (cargando.value) return
  cargando.value = true
  error.value = ''
  try {
    const datos = await api('/contratos/agenda' + (fecha ? '?desde=' + fecha : ''))
    semana.value = agruparDias(datos)
    indice.value = seleccionado
  } catch (e) { error.value = e.message }
  finally { cargando.value = false }
}

function cambiarFecha(event) {
  if (event.target.value) cargar(event.target.value)
}
onMounted(() => cargar())
</script>

<template>
  <section class="page-heading heading-row">
    <div>
      <p class="eyebrow">Planificación de retiros · En desarrollo</p>
      <h1>Agenda semanal</h1>
      <p>Selecciona un día para revisar los turnos, las comunas y los encargados.</p>
    </div>
    <button type="button" class="secondary" :disabled="cargando" @click="cargar(desde, indice)">Actualizar</button>
  </section>
  <div class="toolbar">
    <label>Semana desde<input :value="desde" type="date" :disabled="cargando" @change="cambiarFecha" /></label>
    <button class="secondary" :disabled="cargando || !desde" @click="cargar(sumarDias(desde, -7))">7 días anteriores</button>
    <button class="secondary" :disabled="cargando" @click="cargar()">Hoy</button>
    <button class="secondary" :disabled="cargando || !desde" @click="cargar(sumarDias(desde, 7))">Siguientes 7 días</button>
  </div>
  <p v-if="cargando" role="status">Cargando la agenda…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <template v-else-if="dia">
    <div class="semana" role="group" aria-label="Días de la agenda">
      <button v-for="(d, i) in semana" :key="d.fecha" class="dia" :aria-pressed="i === indice" @click="indice = i">
        <span>{{ fechaCorta(d.fecha) }}</span>
        <strong>{{ d.visitas.length }} {{ d.visitas.length === 1 ? 'retiro' : 'retiros' }}</strong>
        <small v-if="!d.turnos.some(t => t.enPlazo)">Fuera de plazo</small>
        <small v-else>{{ d.disponibles }} {{ d.disponibles === 1 ? 'cupo libre' : 'cupos libres' }}</small>
      </button>
    </div>
    <article class="card" aria-live="polite">
      <div class="contract-header">
        <h2>{{ titulo }}</h2>
        <span class="tag">{{ kilos.toLocaleString('es-CL', { maximumFractionDigits: 2 }) }} kg estimados</span>
      </div>
      <div class="turnos">
        <div class="capacidad" v-for="t in dia.turnos" :key="t.franja">
          <strong>{{ t.franja }}</strong>
          <meter :value="t.ocupados" min="0" :max="Math.max(t.capacidad, 1)" :aria-label="'Ocupación ' + t.franja"></meter>
          <span>{{ t.ocupados }} de {{ t.capacidad }} ocupados · {{ t.ocupados > t.capacidad ? 'Revisar sobrecupo' : estadoTurno(t) }}</span>
          <div class="peso-turno">
            <span>Carga estimada</span>
            <strong>{{ kg(t.reservadosKg) }} de {{ kg(t.limiteKg) }}</strong>
          </div>
          <meter :value="t.reservadosKg" min="0" :max="t.limiteKg" :aria-label="'Carga en kg de ' + t.franja"></meter>
          <strong v-if="t.reservadosKg > t.limiteKg" class="exceso">Revisar exceso de carga</strong>
        </div>
      </div>
      <p class="aviso-ruta" v-for="r in recorridos" :key="r.franja + r.encargado">
        <strong>Revisar recorrido</strong> · {{ r.encargado }} tiene {{ r.cantidad }} retiros en el turno de {{ r.franja.toLowerCase() }}
        ({{ [...r.comunas].join(', ') }}). Verifica que alcance el tiempo de traslado.
      </p>
      <MapaRuta :visitas="dia.visitas" :turnos="dia.turnos" :fecha="dia.fecha" />
      <p v-if="!dia.visitas.length" class="sin-visitas">No hay visitas para este día.</p>
      <template v-else>
        <section class="visita" v-for="v in dia.visitas" :key="v.id">
          <div>
            <span class="status" :data-state="v.estado">{{ estados[v.estado] }}</span>
            <h3>{{ v.comuna }} · {{ v.direccion }}</h3>
            <p>{{ v.cliente }} · {{ v.material }} · {{ v.kilos.toLocaleString('es-CL') }} kg</p>
            <p class="code">{{ v.codigo }}</p>
          </div>
          <div><strong>{{ v.franja }}</strong><p>{{ v.encargado || 'Encargado por asignar' }}</p></div>
          <a class="secondary action" :href="mapa(v)" target="_blank" rel="noopener noreferrer">Ver en Google Maps <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true"><path d="M4 12L12 4M5 4H12V11"/></svg></a>
        </section>
        <p class="note aviso-mapa">Al abrir el enlace, Google Maps recibe la dirección y la comuna. Verifica el punto antes de salir. La agenda no calcula tiempos de viaje.</p>
      </template>
    </article>
  </template>
</template>

<style scoped>
.semana { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 8px; margin-bottom: 20px; }
.dia { display: grid; gap: 3px; background: #fff; color: var(--deep); border: 1px solid var(--border); border-radius: 10px; text-align: left; padding: 14px; }
.dia[aria-pressed=true] { color: white; background: var(--deep); border-color: var(--deep); }
.dia:hover { border-color: var(--deep); }
.dia span, .dia small { font-size: .84rem; }
.dia span::first-letter, h2::first-letter { text-transform: uppercase; }
.dia strong { font-size: 1.13rem; }
.capacidad { display: grid; gap: 5px; font-size: .9rem; padding: 14px; border-radius: 8px; background: #f3f7f1; }
meter { width: 100%; height: 16px; accent-color: var(--green); }
.visita { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr) auto; align-items: center; gap: 14px; padding: 21px 0; margin-top: 12px; border-top: 1px solid var(--border); }
.peso-turno { display: flex; flex-wrap: wrap; gap: 4px; justify-content: space-between; margin-top: 7px; font-size: .9rem; }
.aviso-ruta { border-left: 4px solid #b47c13; background: #fff7e5; padding: 12px 16px; margin: 15px 0; }
.exceso { color: #8a2521; }
.visita svg { margin-left: 6px; }
.visita h3 { margin: 12px 0 4px; }
.visita p, .aviso-mapa { margin: 0; }
.sin-visitas { margin: 25px 0 0; color: var(--muted); }
@media (max-width: 960px) { .semana { grid-template-columns: repeat(4, 1fr); } }
@media (max-width: 740px) {
  .semana { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dia { padding: 10px; }
  .visita { grid-template-columns: minmax(0, 1fr); }
}
</style>
