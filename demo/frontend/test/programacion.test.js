import test from 'node:test'
import assert from 'node:assert/strict'
import { borradorProgramacion, puedeGuardarProgramacion } from '../src/services/programacion.js'

const minimo = '2026-12-30'
const pendiente = { estado: 'PENDIENTE_RECOLECCION', fechaPreferida: '2026-12-31' }
const programado = { ...pendiente, estado: 'PROGRAMADO', fechaProgramada: '2026-12-31',
  encargado: 'Carlos Muñoz', ruta: 'Ruta Poniente 01' }

test('la primera programación exige un encargado y admite conservar la fecha reservada', () => {
  const datos = borradorProgramacion(pendiente, minimo)
  assert.equal(datos.fechaProgramada, pendiente.fechaPreferida)
  assert.equal(puedeGuardarProgramacion(pendiente, datos, minimo), false)
  datos.encargado = 'Carlos Muñoz'
  assert.equal(puedeGuardarProgramacion(pendiente, datos, minimo), true)
})

test('un retiro programado requiere un cambio real de fecha, encargado o ruta', () => {
  const original = borradorProgramacion(programado, minimo)
  const permite = cambios => puedeGuardarProgramacion(programado, { ...original, ...cambios }, minimo)
  assert.equal(permite({}), false)
  assert.equal(permite({ ruta: '  Ruta Poniente 01  ' }), false)
  assert.equal(permite({ encargado: '   ' }), false)
  assert.equal(permite({ encargado: 'Andrea' }), true)
  assert.equal(permite({ fechaProgramada: '2027-01-04' }), true)
  assert.equal(permite({ ruta: '' }), true)
  assert.equal(permite({ fechaProgramada: '2026-12-29' }), false)
})

test('descartar un borrador conserva la información guardada y no inventa fechas', () => {
  const copia = borradorProgramacion(programado, minimo)
  copia.ruta = 'Ruta nueva'
  assert.equal(borradorProgramacion(programado, minimo).ruta, 'Ruta Poniente 01')
  const vencido = borradorProgramacion(programado, '2027-01-01')
  assert.equal(vencido.fechaProgramada, '')
  assert.equal(puedeGuardarProgramacion(programado, vencido, '2027-01-01'), false)
})

test('los retiros en curso, completados o cancelados no se pueden reprogramar', () => {
  const datos = { ...borradorProgramacion(programado, minimo), ruta: 'Otra' }
  for (const estado of ['EN_PROCESO', 'COMPLETADO', 'CANCELADO']) {
    assert.equal(puedeGuardarProgramacion({ ...programado, estado }, datos, minimo), false)
  }
})
