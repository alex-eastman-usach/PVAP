export const recepciones = {
  PENDIENTE: 'Pendiente', RECHAZADO: 'Rechazado', ACEPTADO: 'Aceptado', ANULADO: 'Anulado'
}
export const tipos = { BOLETA_SIMULADA: 'Boleta', FACTURA_SIMULADA: 'Factura' }

export function filtrarDocumentos(documentos, { estado, tipo, texto }) {
  const buscar = texto.trim().toLocaleLowerCase('es-CL')
  return documentos.filter(d => (!estado || d.estado === estado)
    && (!tipo || d.tipoDocumento === tipo)
    && [d.folio, d.codigo, d.cliente, d.receptor, d.rutReceptor].some(valor =>
      valor?.toLocaleLowerCase('es-CL').includes(buscar)))
}

export function resumen(lista) {
  const aceptados = lista.filter(d => d.estado === 'ACEPTADO')
  return {
    porResolver: lista.filter(d => ['PENDIENTE', 'RECHAZADO'].includes(d.estado)).length,
    aceptados: aceptados.length,
    total: aceptados.reduce((suma, d) => suma + Number(d.total), 0)
  }
}
