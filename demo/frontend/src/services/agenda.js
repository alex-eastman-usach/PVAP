export function sumarDias(iso, cantidad) {
  const fecha = new Date(iso + 'T12:00:00Z')
  fecha.setUTCDate(fecha.getUTCDate() + cantidad)
  return fecha.toISOString().slice(0, 10)
}

export function fechaCorta(iso) {
  return new Intl.DateTimeFormat('es-CL', {
    weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC'
  }).format(new Date(iso + 'T12:00:00Z'))
}

export function estadoTurno(turno) {
  if (!turno.enPlazo) return 'Fuera de plazo'
  if (!turno.disponibles) return 'Sin cupos'
  return turno.disponibles === 1 ? '1 cupo libre' : turno.disponibles + ' cupos libres'
}

export function mapa(visita) {
  const query = [visita.direccion, visita.comuna, 'Chile'].join(', ')
  return 'https://www.google.com/maps/search/?' + new URLSearchParams({ api: '1', query })
}

export function agruparDias({ disponibilidad, visitas }) {
  const dias = new Map()
  for (const turno of disponibilidad.turnos) {
    if (!dias.has(turno.fecha)) {
      dias.set(turno.fecha, { fecha: turno.fecha, turnos: [], visitas: [], disponibles: 0 })
    }
    const dia = dias.get(turno.fecha)
    dia.turnos.push(turno)
    dia.disponibles += turno.disponibles
  }
  for (const visita of visitas) dias.get(visita.fecha)?.visitas.push(visita)
  return [...dias.values()]
}
