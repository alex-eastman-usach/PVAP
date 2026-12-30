export const normalizar = texto => String(texto ?? '').normalize('NFD')
  .replace(/[\u0300-\u036f]/g, '').trim().toLocaleLowerCase('es-CL')

export function filtrarRetiros(contratos, { texto, fecha, comuna, estado }) {
  const term = normalizar(texto)
  return contratos.filter(c =>
    (!estado || c.estado === estado) &&
    (!fecha || (c.fechaProgramada || c.fechaPreferida) === fecha) &&
    (!comuna || c.comuna === comuna) &&
    [c.codigo, c.cliente, c.direccionRetiro, c.encargado, c.servicio, c.ruta]
      .some(dato => normalizar(dato).includes(term)))
}

export function paginaDe(lista, pagina, tamano = 5) {
  const total = Math.max(1, Math.ceil(lista.length / tamano))
  const actual = Math.min(total, Math.max(1, pagina))
  const inicio = (actual - 1) * tamano
  return { items: lista.slice(inicio, inicio + tamano), actual, total }
}
