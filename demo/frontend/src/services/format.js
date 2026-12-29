export const estados = {
  PENDIENTE_RECOLECCION: 'Pendiente de programación',
  PROGRAMADO: 'Programado',
  EN_PROCESO: 'En proceso',
  COMPLETADO: 'Completado',
  CANCELADO: 'Cancelado'
}

export const frecuencias = {
  UNICA: 'Una vez',
  SEMANAL: 'Semanal',
  MENSUAL: 'Mensual'
}

export function pesos(value) {
  return Number(value).toLocaleString('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 })
}

function fechaLocal(dias = 0) {
  const fecha = new Date()
  fecha.setDate(fecha.getDate() + dias)
  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')
  return `${fecha.getFullYear()}-${mes}-${dia}`
}

export function hoy() {
  return fechaLocal(0)
}

export function manana() {
  return fechaLocal(1)
}

export function estimarTotal(tarifa, unidad, kilos) {
  const precio = Number(tarifa)
  const peso = Number(kilos)
  if (!Number.isFinite(precio) || precio < 0 || !Number.isFinite(peso) || peso <= 0) return null
  if (!['kg', 'retiro'].includes(unidad)) return null
  // Tarifas en centavos y kilos en centésimas para aplicar HALF_UP sin errores de coma flotante.
  const centavos = Math.round(precio * 100)
  const neto = unidad === 'kg'
    ? Math.floor((centavos * Math.round(peso * 100) + 5000) / 10000)
    : Math.floor((centavos + 50) / 100)
  return neto + Math.floor((neto * 19 + 50) / 100)
}
