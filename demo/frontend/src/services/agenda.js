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
