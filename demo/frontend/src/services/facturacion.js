import { normalizar } from './listados.js'

export const recepciones = {
  PENDIENTE: 'Pendiente', RECHAZADO: 'Rechazado', ACEPTADO: 'Aceptado', ANULADO: 'Anulado'
}
export const tipos = { BOLETA_SIMULADA: 'Boleta', FACTURA_SIMULADA: 'Factura' }

export function filtrarDocumentos(documentos, { estado, tipo, texto, desde, hasta }) {
  const buscar = normalizar(texto)
  return documentos.filter(d => {
    const fecha = d.fechaContratacion?.slice(0, 10)
    return (!estado || d.estado === estado)
      && (!tipo || d.tipoDocumento === tipo)
      && (!desde || fecha >= desde) && (!hasta || fecha <= hasta)
      && [d.folio, d.codigo, d.cliente, d.receptor, d.rutReceptor].some(valor =>
        normalizar(valor).includes(buscar))
  })
}

export function resumen(lista) {
  const aceptados = lista.filter(d => d.estado === 'ACEPTADO')
  return {
    porResolver: lista.filter(d => ['PENDIENTE', 'RECHAZADO'].includes(d.estado)).length,
    aceptados: aceptados.length,
    anulados: lista.filter(d => d.estado === 'ANULADO').length,
    total: aceptados.reduce((suma, d) => suma + Number(d.total), 0)
  }
}
