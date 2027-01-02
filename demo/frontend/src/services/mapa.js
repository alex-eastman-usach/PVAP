// Punto base desde donde sale el camión (Planta / Acopio Estación Central)
export const PLANTA = {
  nombre: 'Planta Vuelta y Letra (Salida camión)',
  direccion: "Av. Libertador Bernardo O'Higgins 3363, Estación Central",
  coords: [-33.4493, -70.6828]
}

// Recuadro que encierra la zona de cobertura RM (Maipú, Estación Central, Santiago, Providencia, Ñuñoa)
export const ZONA_COBERTURA = [
  [-33.545, -70.795], // Suroeste (Maipú)
  [-33.405, -70.565]  // Noreste (Providencia / Ñuñoa)
]

// Puntos de referencia por comuna para mostrar cupos disponibles dentro del recuadro
export const COMUNAS_COBERTURA = [
  { nombre: 'Estación Central', coords: [-33.4575, -70.6990] },
  { nombre: 'Santiago',         coords: [-33.4489, -70.6693] },
  { nombre: 'Providencia',      coords: [-33.4314, -70.6093] },
  { nombre: 'Ñuñoa',            coords: [-33.4569, -70.5978] },
  { nombre: 'Maipú',            coords: [-33.5106, -70.7573] }
]

// Coordenadas conocidas para las direcciones de ejemplo del seed
const DIRECCIONES_CONOCIDAS = [
  { texto: '3363',        coords: [-33.4493, -70.6828] }, // Alameda 3363, Estación Central
  { texto: '1820',        coords: [-33.4264, -70.6147] }, // Av. Providencia 1820
  { texto: 'melipilla',   coords: [-33.4945, -70.7138] }, // Camino a Melipilla 7420, Maipú
  { texto: 'irarrázaval', coords: [-33.4543, -70.6033] }, // Av. Irarrázaval 2950, Ñuñoa
  { texto: 'moneda',      coords: [-33.4422, -70.6538] }, // Moneda 1140, Santiago
  { texto: '2120',        coords: [-33.4470, -70.6648] }  // Alameda 2120, Santiago
]

function normalizar(texto) {
  return (texto || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '')
}

export function coordenadasVisita(visita) {
  const dir = normalizar(visita.direccion)
  for (const item of DIRECCIONES_CONOCIDAS) {
    if (dir.includes(normalizar(item.texto))) return item.coords
  }

  const comuna = COMUNAS_COBERTURA.find(c => normalizar(c.nombre) === normalizar(visita.comuna))
  const [lat, lng] = comuna ? comuna.coords : PLANTA.coords

  // Desplazamiento determinista pequeño según el ID para que dos retiros en la misma comuna no se tapen
  const semilla = Number(visita.id || 1)
  const offsetLat = (((semilla * 17) % 11) - 5) * 0.0022
  const offsetLng = (((semilla * 31) % 11) - 5) * 0.0025
  return [lat + offsetLat, lng + offsetLng]
}

function distancia(a, b) {
  const dLat = a[0] - b[0]
  const dLng = a[1] - b[1]
  return Math.hypot(dLat, dLng)
}

// Ordena las visitas del turno por cercanía empezando desde la Planta (algoritmo vecino más cercano)
export function ordenarRuta(visitas) {
  const pendientes = visitas.map(v => ({ visita: v, coords: coordenadasVisita(v) }))
  const ordenadas = []
  let actual = PLANTA.coords

  while (pendientes.length) {
    let mejorIdx = 0
    let mejorDist = distancia(actual, pendientes[0].coords)
    for (let i = 1; i < pendientes.length; i++) {
      const d = distancia(actual, pendientes[i].coords)
      if (d < mejorDist) {
        mejorDist = d
        mejorIdx = i
      }
    }
    const [elegido] = pendientes.splice(mejorIdx, 1)
    ordenadas.push(elegido)
    actual = elegido.coords
  }
  return ordenadas
}

// Construye un enlace directo con todas las paradas para abrir la navegación del camión en Google Maps
export function rutaGoogleMaps(paradas) {
  if (!paradas.length) return ''
  const destino = paradas[paradas.length - 1].visita
  const intermedias = paradas.slice(0, -1).map(p => `${p.visita.direccion}, ${p.visita.comuna}, Chile`)
  const params = new URLSearchParams({
    api: '1',
    origin: PLANTA.direccion + ', Chile',
    destination: `${destino.direccion}, ${destino.comuna}, Chile`,
    travelmode: 'driving'
  })
  if (intermedias.length) params.set('waypoints', intermedias.join('|'))
  return 'https://www.google.com/maps/dir/?' + params
}

export function escaparHtml(texto) {
  return String(texto ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
}
