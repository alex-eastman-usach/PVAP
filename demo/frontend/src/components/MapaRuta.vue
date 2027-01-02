<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import { mapa as enlaceGoogleMaps } from '../services/agenda.js'
import { estados, kg } from '../services/format.js'
import {
  COMUNAS_COBERTURA,
  PLANTA,
  ZONA_COBERTURA,
  escaparHtml,
  ordenarRuta,
  rutaGoogleMaps
} from '../services/mapa.js'

const props = defineProps({
  visitas: { type: Array, required: true },
  turnos: { type: Array, required: true },
  fecha: { type: String, required: true }
})

const contenedor = ref(null)
const filtroTurno = ref('TODOS') // 'TODOS' | 'Mañana' | 'Tarde'

let instanciaMapa = null
let capaDinamica = null

const visitasFiltradas = computed(() => {
  if (filtroTurno.value === 'TODOS') return props.visitas
  return props.visitas.filter(v => v.franja === filtroTurno.value)
})

const paradasOrdenadas = computed(() => ordenarRuta(visitasFiltradas.value))

const turnosFiltrados = computed(() => {
  if (filtroTurno.value === 'TODOS') return props.turnos
  return props.turnos.filter(t => t.franja === filtroTurno.value)
})

const cuposLibresTotales = computed(() =>
  turnosFiltrados.value.reduce((acc, t) => acc + (t.enPlazo ? t.disponibles : 0), 0)
)

const kilosLibresTotales = computed(() =>
  turnosFiltrados.value.reduce((acc, t) => acc + (t.enPlazo ? Number(t.restantesKg || 0) : 0), 0)
)

const urlRutaCompleta = computed(() => rutaGoogleMaps(paradasOrdenadas.value))

function colorPorFranja(franja) {
  return franja === 'Mañana' ? '#1d5fa7' : '#c76812'
}

function dibujarCapas() {
  if (!instanciaMapa || !capaDinamica) return
  capaDinamica.clearLayers()

  // 1. Recuadro de zona de cobertura RM
  L.rectangle(ZONA_COBERTURA, {
    color: '#1c5a40',
    weight: 2,
    dashArray: '8 6',
    fillColor: '#4caf75',
    fillOpacity: 0.08
  })
    .bindTooltip('Zona de cobertura PVAP (Región Metropolitana)', { sticky: true })
    .addTo(capaDinamica)

  // 2. Puntos de cupos disponibles dentro del recuadro (por comuna habilitada)
  if (cuposLibresTotales.value > 0) {
    for (const comuna of COMUNAS_COBERTURA) {
      const visitasEnComuna = visitasFiltradas.value.filter(
        v => v.comuna.toLowerCase() === comuna.nombre.toLowerCase()
      ).length

      L.circleMarker(comuna.coords, {
        radius: 10,
        color: '#1c5a40',
        weight: 2,
        fillColor: '#7be098',
        fillOpacity: 0.55
      })
        .bindPopup(
          `<strong>${escaparHtml(comuna.nombre)}</strong><br>` +
          `Zona habilitada para nuevos retiros<br>` +
          `Cupos disponibles (${escaparHtml(filtroTurno.value === 'TODOS' ? 'día' : filtroTurno.value)}): ` +
          `<strong>${cuposLibresTotales.value}</strong><br>` +
          `Capacidad libre camión: <strong>${escaparHtml(kg(kilosLibresTotales.value))}</strong><br>` +
          `<small>Retiros ya agendados en esta comuna: ${visitasEnComuna}</small>`
        )
        .addTo(capaDinamica)
    }
  }

  // 3. Punto de salida del camión (Planta)
  const iconoPlanta = L.divIcon({
    className: '',
    html: '<div class="pin-planta" title="Planta de salida">P</div>',
    iconSize: [30, 30],
    iconAnchor: [15, 15]
  })
  L.marker(PLANTA.coords, { icon: iconoPlanta })
    .bindPopup(`<strong>${escaparHtml(PLANTA.nombre)}</strong><br>${escaparHtml(PLANTA.direccion)}`)
    .addTo(capaDinamica)

  // 4. Línea de recorrido sugerido para el camión + paradas numeradas
  if (paradasOrdenadas.value.length > 0) {
    const puntosRuta = [PLANTA.coords, ...paradasOrdenadas.value.map(p => p.coords)]
    L.polyline(puntosRuta, {
      color: '#164837',
      weight: 3.5,
      opacity: 0.8,
      dashArray: '6 6'
    }).addTo(capaDinamica)

    paradasOrdenadas.value.forEach((parada, idx) => {
      const v = parada.visita
      const color = colorPorFranja(v.franja)
      const iconoParada = L.divIcon({
        className: '',
        html: `<div class="pin-parada" style="background:${color}">${idx + 1}</div>`,
        iconSize: [28, 28],
        iconAnchor: [14, 14]
      })

      const estadoTexto = estados[v.estado] || v.estado
      const linkMaps = enlaceGoogleMaps(v)

      L.marker(parada.coords, { icon: iconoParada })
        .bindPopup(
          `<strong>Parada #${idx + 1} · ${escaparHtml(v.comuna)}</strong><br>` +
          `${escaparHtml(v.direccion)}<br>` +
          `Cliente: ${escaparHtml(v.cliente)}<br>` +
          `Carga: <strong>${escaparHtml(v.material)} (${v.kilos} kg)</strong><br>` +
          `Turno: ${escaparHtml(v.franja)} · ${escaparHtml(v.encargado || 'Sin asignar')}<br>` +
          `Estado: ${escaparHtml(estadoTexto)}<br>` +
          `<a href="${linkMaps}" target="_blank" rel="noopener noreferrer">Abrir parada en Google Maps ↗</a>`
        )
        .addTo(capaDinamica)
    })
  }
}

onMounted(() => {
  instanciaMapa = L.map(contenedor.value, { scrollWheelZoom: true })
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap'
  }).addTo(instanciaMapa)

  capaDinamica = L.layerGroup().addTo(instanciaMapa)
  instanciaMapa.fitBounds(ZONA_COBERTURA, { padding: [18, 18] })
  dibujarCapas()
})

watch([() => props.visitas, () => props.turnos, () => props.fecha, filtroTurno], dibujarCapas, {
  deep: true
})

onBeforeUnmount(() => {
  if (instanciaMapa) {
    instanciaMapa.remove()
    instanciaMapa = null
  }
})
</script>

<template>
  <section class="mapa-bloque" aria-label="Mapa de zona y recorrido del camión">
    <div class="mapa-header">
      <div>
        <h3>Mapa de cobertura y ruta del camión</h3>
        <p class="mapa-sub">
          <template v-if="cuposLibresTotales > 0">
            <strong>{{ cuposLibresTotales }}</strong>
            {{ cuposLibresTotales === 1 ? 'cupo disponible' : 'cupos disponibles' }}
            ({{ kg(kilosLibresTotales) }} libres)
          </template>
          <template v-else>Sin cupos disponibles en este filtro</template>
          · <strong>{{ paradasOrdenadas.length }}</strong>
          {{ paradasOrdenadas.length === 1 ? 'parada asignada' : 'paradas asignadas' }}
        </p>
      </div>
      <div class="mapa-controles">
        <div class="filtro-turnos" role="group" aria-label="Filtrar ruta por turno">
          <button type="button" :aria-pressed="filtroTurno === 'TODOS'" @click="filtroTurno = 'TODOS'">Todo el día</button>
          <button type="button" :aria-pressed="filtroTurno === 'Mañana'" @click="filtroTurno = 'Mañana'">Mañana</button>
          <button type="button" :aria-pressed="filtroTurno === 'Tarde'" @click="filtroTurno = 'Tarde'">Tarde</button>
        </div>
        <a
          v-if="urlRutaCompleta"
          class="secondary action"
          :href="urlRutaCompleta"
          target="_blank"
          rel="noopener noreferrer"
        >
          Abrir ruta en Google Maps ↗
        </a>
      </div>
    </div>

    <div ref="contenedor" class="mapa-contenedor"></div>

    <div class="leyenda">
      <span><i class="muestra planta"></i> Planta (salida)</span>
      <span><i class="muestra manana"></i> Parada turno Mañana</span>
      <span><i class="muestra tarde"></i> Parada turno Tarde</span>
      <span><i class="muestra cupo"></i> Comuna con cupos disponibles</span>
      <span><i class="muestra zona"></i> Zona de cobertura RM</span>
    </div>
  </section>
</template>

<style scoped>
.mapa-bloque {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--border);
}
.mapa-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.mapa-header h3 { margin: 0 0 4px; }
.mapa-sub { margin: 0; font-size: .9rem; color: var(--muted); }
.mapa-controles { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.filtro-turnos { display: inline-flex; border: 1px solid var(--border); border-radius: 8px; overflow: hidden; }
.filtro-turnos button {
  border: 0;
  background: #fff;
  color: var(--deep);
  padding: 8px 12px;
  font-size: .86rem;
  font-weight: 600;
}
.filtro-turnos button + button { border-left: 1px solid var(--border); }
.filtro-turnos button[aria-pressed="true"] { background: var(--deep); color: #fff; }
.mapa-contenedor {
  width: 100%;
  height: 410px;
  border-radius: 12px;
  border: 1px solid var(--border);
  z-index: 1;
}
.leyenda {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 10px;
  font-size: .84rem;
  color: var(--muted);
}
.leyenda span { display: inline-flex; align-items: center; gap: 6px; }
.muestra { display: inline-block; width: 13px; height: 13px; border-radius: 50%; }
.muestra.planta { background: #164837; border: 2px solid #bce3a4; }
.muestra.manana { background: #1d5fa7; }
.muestra.tarde { background: #c76812; }
.muestra.cupo { background: #7be098; border: 2px solid #1c5a40; }
.muestra.zona { border-radius: 2px; border: 2px dashed #1c5a40; background: #4caf7522; }

:deep(.pin-planta) {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: #164837;
  color: #bce3a4;
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, .35);
  display: grid;
  place-items: center;
  font-weight: 800;
  font-size: 13px;
}
:deep(.pin-parada) {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  color: #fff;
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, .35);
  display: grid;
  place-items: center;
  font-weight: 800;
  font-size: 13px;
}
</style>
