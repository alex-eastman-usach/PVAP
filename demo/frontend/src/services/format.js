import { sumarDias } from './agenda.js'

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

export function hoy(instante = new Date()) {
  return new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Santiago' }).format(instante)
}

export function manana() {
  return sumarDias(hoy(), 1)
}

export function estimarTotal(tarifa, unidad, kilos) {
  return estimarMontos(tarifa, unidad, kilos)?.total ?? null
}

export function estimarMontos(tarifa, unidad, kilos) {
  const precio = Number(tarifa)
  const peso = Number(kilos)
  if (!Number.isFinite(precio) || precio < 0 || !Number.isFinite(peso) || peso <= 0) return null
  if (!['kg', 'retiro'].includes(unidad)) return null
  // Tarifas en centavos y kilos en centésimas para aplicar HALF_UP sin errores de coma flotante.
  const centavos = Math.round(precio * 100)
  const neto = unidad === 'kg'
    ? Math.floor((centavos * Math.round(peso * 100) + 5000) / 10000)
    : Math.floor((centavos + 50) / 100)
  const iva = Math.floor((neto * 19 + 50) / 100)
  return { neto, iva, total: neto + iva }
}

export function fechaCL(valor) {
  if (!valor) return 'Sin registro'
  const [fecha, hora] = valor.split('T')
  return fecha.split('-').reverse().join('/') + (hora ? ' ' + hora.slice(0, 5) : '')
}

export function kg(valor) {
  return Number(valor).toLocaleString('es-CL', { maximumFractionDigits: 2 }) + ' kg'
}

function sumarMes(iso) {
  const [anio, mes, dia] = iso.split('-').map(Number)
  const fecha = new Date(Date.UTC(anio, mes, 1))
  const ultimoDia = new Date(Date.UTC(fecha.getUTCFullYear(), fecha.getUTCMonth() + 1, 0)).getUTCDate()
  fecha.setUTCDate(Math.min(dia, ultimoDia))
  return fecha.toISOString().slice(0, 10)
}

export function calcularFechaTermino(fechaIso, frecuencia) {
  if (!fechaIso || !frecuencia) return ''
  if (frecuencia === 'SEMANAL') return sumarDias(fechaIso, 6)
  if (frecuencia === 'MENSUAL') return sumarMes(fechaIso)
  return fechaIso
}

export function rangoContrato(inicio, termino) {
  if (!inicio) return 'Sin registro'
  if (!termino || termino === inicio) return fechaCL(inicio)
  return `Del ${fechaCL(inicio)} al ${fechaCL(termino)}`
}
