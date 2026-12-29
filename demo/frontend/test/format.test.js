import test from 'node:test'
import assert from 'node:assert/strict'
import { estimarTotal, hoy, manana, estados } from '../src/services/format.js'

test('calcula tarifa por kg con IVA del 19% redondeado', () => {
  assert.equal(estimarTotal(120, 'kg', 12.5), 1785)
  assert.equal(estimarTotal(100.5, 'kg', 1.0), 120)
})
test('tarifa fija independiente de kilos', () => {
  assert.equal(estimarTotal(9000, 'retiro', 1), 10710)
  assert.equal(estimarTotal(9000, 'retiro', 50), 10710)
})
test('datos inválidos no generan un monto', () => {
  for (const peso of [0, -1, NaN, Infinity, null]) assert.equal(estimarTotal(120, 'kg', peso), null)
  assert.equal(estimarTotal(120, 'otra', 2), null)
})
test('estados y fecha local están disponibles', () => {
  assert.equal(Object.keys(estados).length, 5)
  assert.match(hoy(), /^\d{4}-\d{2}-\d{2}$/)
  assert.match(manana(), /^\d{4}-\d{2}-\d{2}$/)
  assert.ok(manana() > hoy())
})
