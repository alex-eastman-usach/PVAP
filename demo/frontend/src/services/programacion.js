import { manana } from './format.js'

export function borradorProgramacion(contrato, minimo = manana()) {
  const fecha = contrato.fechaProgramada || contrato.fechaPreferida
  return {
    // Una fecha vencida requiere elección explícita. No se traslada a mañana al editar.
    fechaProgramada: fecha >= minimo ? fecha : '',
    encargado: contrato.encargado?.trim() || '',
    ruta: contrato.ruta?.trim() || ''
  }
}

export function puedeGuardarProgramacion(contrato, datos, minimo = manana()) {
  if (!datos?.fechaProgramada || datos.fechaProgramada < minimo || !datos.encargado.trim()) return false
  if (contrato.estado === 'PENDIENTE_RECOLECCION') return true
  if (contrato.estado !== 'PROGRAMADO') return false
  const guardado = borradorProgramacion(contrato, minimo)
  return datos.fechaProgramada !== guardado.fechaProgramada ||
    datos.encargado.trim() !== guardado.encargado || datos.ruta.trim() !== guardado.ruta
}
