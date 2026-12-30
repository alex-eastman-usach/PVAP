import test from 'node:test'
import assert from 'node:assert/strict'
import { estadoTurno, cabeEnTurno, recorridosCompartidos } from '../src/services/agenda.js'
import { fechaCL, kg } from '../src/services/format.js'
import { filtrarDocumentos, resumen } from '../src/services/facturacion.js'
import { filtrarRetiros, paginaDe } from '../src/services/listados.js'

test('la reserva exige plazo, cupo y peso suficiente, con el límite incluido', () => {
  const t = { capacidad: 2, enPlazo: true, disponibles: 1, restantesKg: 300, ocupados: 1 }
  assert.ok(cabeEnTurno(t, 300))
  assert.equal(cabeEnTurno(t, 300.01), false)
  assert.equal(cabeEnTurno({ ...t, disponibles: 0 }, 20), false)
  assert.equal(cabeEnTurno({ ...t, enPlazo: false }, 20), false)
  assert.equal(estadoTurno({ ...t, restantesKg: 0, disponibles: 0 }), 'Carga completa')
})

test('el aviso de recorrido considera encargado, franja y estado', () => {
  const v = { estado: 'PROGRAMADO', encargado: 'Carlos Muñoz', franja: 'Tarde', comuna: 'Ñuñoa' }
  const otros = [{ ...v, franja: 'Mañana' }, { ...v, estado: 'COMPLETADO' }, { ...v, encargado: null }]
  assert.equal(recorridosCompartidos([v, ...otros]).length, 0)
  const [r] = recorridosCompartidos([v, ...otros, { ...v, encargado: '  Carlos Muñoz ', comuna: 'Estación Central' }])
  assert.equal(r.cantidad, 2)
  assert.equal(r.comunas.size, 2)
})

test('se filtra por la fecha programada si existe y se puede buscar sin tildes', () => {
  const c = { codigo: 'PVAP-X', comuna: 'Ñuñoa', encargado: 'Muñoz', fechaPreferida: '2026-12-31', fechaProgramada: '2027-01-05' }
  assert.deepEqual(filtrarRetiros([c], { texto: 'munoz', comuna: c.comuna, fecha: '2027-01-05' }), [c])
  assert.deepEqual(filtrarRetiros([c], { fecha: c.fechaPreferida }), [])
})

test('facturación filtra por contratación incluso sin emisión y cuenta todas las páginas', () => {
  const docs = Array.from({ length: 8 }, (_, id) => ({ id, estado: 'ACEPTADO', fechaContratacion: '2026-12-31T13:00:00', total: 1000 }))
  docs[1].estado = 'ANULADO'
  docs[2].estado = 'RECHAZADO'
  docs[7].fechaContratacion = '2027-01-01T00:00:00'
  const filtrados = filtrarDocumentos(docs, { desde: '2026-12-31', hasta: '2026-12-31' })
  assert.deepEqual(resumen(filtrados), { porResolver: 1, aceptados: 5, anulados: 1, total: 5000 })
  assert.deepEqual(paginaDe(filtrados, 3).items, docs.slice(5,7))
  assert.equal(paginaDe([], 2).actual, 1)
})

test('los kilos y los textos de fecha se leen en formato chileno', () => {
  assert.equal(kg(47.5), '47,5 kg')
  assert.equal(fechaCL('2026-12-31T17:38:11'), '31/12/2026 17:38')
  assert.equal(fechaCL('2026-12-31'), '31/12/2026')
})
