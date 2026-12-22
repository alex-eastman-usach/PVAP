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

export const tiposMovimiento = {
  CARGO_CONTRATO: 'Cargo por contrato',
  ABONO: 'Abono',
  PAGO_TOTAL: 'Pago total',
  AJUSTE_CANCELACION: 'Ajuste por cancelación'
}

export function pesos(value) {
  return Number(value).toLocaleString('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 })
}

export function fechaHora(value) {
  if (!value) return '—'
  const fecha = new Date(value)
  if (Number.isNaN(fecha.getTime())) return String(value)
  return fecha.toLocaleString('es-CL', { dateStyle: 'short', timeStyle: 'short' })
}

export function hoy() {
  const fecha = new Date()
  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')
  return `${fecha.getFullYear()}-${mes}-${dia}`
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
