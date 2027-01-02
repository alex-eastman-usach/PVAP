import test from 'node:test'
import assert from 'node:assert/strict'
import { estimarTotal, hoy, manana, estados, calcularFechaTermino, rangoContrato } from '../src/services/format.js'
import { ordenarRuta, rutaGoogleMaps } from '../src/services/mapa.js'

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
test('calcula fecha de término y rango de vigencia según frecuencia', () => {
  assert.equal(calcularFechaTermino('2027-01-03', 'UNICA'), '2027-01-03')
  assert.equal(calcularFechaTermino('2027-01-03', 'SEMANAL'), '2027-01-09')
  assert.equal(calcularFechaTermino('2027-01-31', 'MENSUAL'), '2027-02-28')
  assert.equal(rangoContrato('2027-01-03', '2027-01-09'), 'Del 03/01/2027 al 09/01/2027')
  assert.equal(rangoContrato('2027-01-03', '2027-01-03'), '03/01/2027')
})
test('ordena paradas del camión y construye enlace de ruta', () => {
  const visitas = [
    { id: 1, direccion: 'Av. Providencia 1820', comuna: 'Providencia' },
    { id: 2, direccion: 'Moneda 1140', comuna: 'Santiago' }
  ]
  const ordenadas = ordenarRuta(visitas)
  assert.equal(ordenadas.length, 2)
  assert.equal(ordenadas[0].visita.comuna, 'Santiago')
  assert.equal(ordenadas[1].visita.comuna, 'Providencia')
  const url = rutaGoogleMaps(ordenadas)
  assert.ok(url.startsWith('https://www.google.com/maps/dir/?'))
  assert.ok(url.includes('waypoints='))
})
