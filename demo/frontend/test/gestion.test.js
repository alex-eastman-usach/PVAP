import test from 'node:test'
import assert from 'node:assert/strict'
import { hoy, estimarMontos } from '../src/services/format.js'
import { sumarDias, estadoTurno } from '../src/services/agenda.js'
import { resumen, filtrarDocumentos } from '../src/services/facturacion.js'

test('fecha de Santiago independiente de la zona del navegador', () => {
  assert.equal(hoy(new Date('2027-01-01T02:30:00Z')), '2026-12-31')
  assert.equal(hoy(new Date('2027-01-01T03:00:00Z')), '2027-01-01')
  assert.equal(sumarDias('2026-12-31', 1), '2027-01-01')
  assert.equal(sumarDias('2028-03-01', -1), '2028-02-29')
})

test('la interfaz distingue entre fuera de plazo y agenda completa', () => {
  assert.equal(estadoTurno({ enPlazo: false, disponibles: 0 }), 'Fuera de plazo')
  assert.equal(estadoTurno({ enPlazo: true, disponibles: 0 }), 'Sin cupos')
  assert.equal(estadoTurno({ enPlazo: true, disponibles: 1 }), '1 cupo libre')
})

test('el desglose coincide con el contrato de papel de ejemplo', () => {
  assert.deepEqual(estimarMontos(120, 'kg', 12.5), { neto: 1500, iva: 285, total: 1785 })
})

const lista = [
  { folio: 'PVAP-D-1', tipoDocumento: 'FACTURA_SIMULADA', cliente: 'Empresa', estado: 'ACEPTADO', total: 1785 },
  { folio: 'PVAP-D-2', tipoDocumento: 'BOLETA_SIMULADA', cliente: 'Empresa', estado: 'ANULADO', total: 9000 },
  { folio: 'PVAP-D-3', tipoDocumento: 'FACTURA_SIMULADA', estado: 'RECHAZADO', total: 1500 },
  { folio: 'PVAP-D-4', tipoDocumento: 'BOLETA_SIMULADA', estado: 'PENDIENTE', total: 4000 }
]

test('el total incluye solo documentos aceptados y vigentes', () => {
  assert.deepEqual(resumen(lista), { aceptados: 1, porResolver: 2, anulados: 1, total: 1785 })
  assert.equal(resumen([]).total, 0)
})
test('las búsquedas se combinan con tipo y estado', () => {
  assert.deepEqual(filtrarDocumentos(lista, { texto: ' empresa ', tipo: 'BOLETA_SIMULADA' }), [lista[1]])
  assert.deepEqual(filtrarDocumentos(lista, { texto: 'pvap-d-3', estado: 'ACEPTADO' }), [])
  assert.deepEqual(filtrarDocumentos(lista, { texto: 'pVaP-d-3' }), [lista[2]])
})

test('la agenda agrupa ambas franjas y conserva el día sin visitas', async () => {
  const { agruparDias } = await import('../src/services/agenda.js')
  const datos = {
    disponibilidad: { turnos: [
      { fecha: '2027-01-05', disponibles: 1 }, { fecha: '2027-01-05', disponibles: 2 },
      { fecha: '2027-01-06', disponibles: 0 }
    ] },
    visitas: [{ fecha: '2027-01-05', cliente: 'Demo' }]
  }
  const [primero, segundo] = agruparDias(datos)
  assert.equal(primero.disponibles, 3)
  assert.equal(primero.visitas[0].cliente, 'Demo')
  assert.equal(segundo.visitas.length, 0)
})

test('el enlace de Maps envía solo dirección, comuna y país', async () => {
  const { mapa } = await import('../src/services/agenda.js')
  const url = new URL(mapa({ direccion: 'Calle A & B #25', comuna: 'Ñuñoa', cliente: 'Privado' }))
  assert.equal(url.origin, 'https://www.google.com')
  assert.equal(url.searchParams.get('query'), 'Calle A & B #25, Ñuñoa, Chile')
  assert.equal(url.href.includes('Privado'), false)
})
