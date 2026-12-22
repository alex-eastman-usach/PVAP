<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../services/api.js'
import { pesos, fechaHora, tiposMovimiento } from '../services/format.js'

const deuda = ref({ usuarioId: null, saldoPendiente: 0, actualizadoEn: null, movimientos: [] })
const loading = ref(false)
const cargada = ref(false)
const operando = ref(false)
const errorCarga = ref('')
const errorAccion = ref('')
const mensaje = ref('')
const mostrarAbono = ref(false)
const montoAbono = ref('')

const saldo = computed(() => Number(deuda.value.saldoPendiente ?? 0))
const puedePagarTodo = computed(() => saldo.value > 0 && !operando.value)
const puedeAbonar = computed(() => saldo.value > 1 && !operando.value)
const etiquetaSaldo = computed(() => {
  if (saldo.value > 0) return 'Deuda pendiente actual'
  if (saldo.value < 0) return 'Saldo a favor (deuda negativa)'
  return 'Sin deuda pendiente'
})

function aplicarRespuesta(data) {
  deuda.value = data
  cargada.value = true
  if (Number(data.saldoPendiente ?? 0) <= 1) {
    mostrarAbono.value = false
    montoAbono.value = ''
  }
}

async function cargar() {
  loading.value = true
  errorCarga.value = ''
  errorAccion.value = ''
  try {
    aplicarRespuesta(await api('/deudas'))
  } catch (e) {
    if (!cargada.value) errorCarga.value = e.message
    else errorAccion.value = e.message
  } finally {
    loading.value = false
  }
}

function alternarAbono() {
  errorAccion.value = ''
  mensaje.value = ''
  montoAbono.value = ''
  mostrarAbono.value = !mostrarAbono.value
}

async function enviarAbono() {
  errorAccion.value = ''
  mensaje.value = ''
  const raw = String(montoAbono.value).trim()
  if (!/^\d+$/.test(raw)) {
    errorAccion.value = 'Ingresa un monto entero mayor a 0.'
    return
  }
  const monto = Number(raw)
  if (!Number.isSafeInteger(monto) || monto <= 0) {
    errorAccion.value = 'El abono debe ser mayor a 0.'
    return
  }
  if (monto >= saldo.value) {
    errorAccion.value = `El abono debe ser menor a la deuda actual (${pesos(saldo.value)}). Para saldarla por completo usa "Pagar todo".`
    return
  }
  operando.value = true
  try {
    const actualizada = await api('/deudas/abonar', { method: 'POST', body: { monto } })
    aplicarRespuesta(actualizada)
    mostrarAbono.value = false
    montoAbono.value = ''
    mensaje.value = `Abono de ${pesos(monto)} registrado correctamente.`
  } catch (e) {
    errorAccion.value = e.campos?.monto || e.message
  } finally {
    operando.value = false
  }
}

async function pagarTodo() {
  errorAccion.value = ''
  mensaje.value = ''
  const totalAPagar = saldo.value
  if (!window.confirm(`¿Confirmas el pago total simulado de ${pesos(totalAPagar)}?`)) return
  operando.value = true
  try {
    const actualizada = await api('/deudas/pagar-todo', { method: 'POST' })
    aplicarRespuesta(actualizada)
    mostrarAbono.value = false
    montoAbono.value = ''
    mensaje.value = `Pago total de ${pesos(totalAPagar)} registrado. Tu deuda quedó en ${pesos(0)}.`
  } catch (e) {
    errorAccion.value = e.message
  } finally {
    operando.value = false
  }
}

function esCargo(tipo) {
  return tipo === 'CARGO_CONTRATO'
}

function formatoMontoMovimiento(mov) {
  return `${esCargo(mov.tipo) ? '+ ' : '− '}${pesos(mov.monto)}`
}

onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row">
    <div>
      <p class="eyebrow">Pagos</p>
      <h1>Deudas</h1>
      <p>Revisa tu saldo acumulado por servicios contratados, realiza abonos o paga el total.</p>
    </div>
    <button class="secondary" :disabled="loading || operando" @click="cargar">Actualizar saldo</button>
  </section>

  <p v-if="loading && !cargada" role="status">Cargando estado de deuda…</p>
  <p v-else-if="errorCarga" class="error" role="alert">{{ errorCarga }}</p>

  <div v-else class="stack">
    <p v-if="mensaje" class="success" role="status">{{ mensaje }}</p>
    <p v-if="errorAccion" class="error" role="alert">{{ errorAccion }}</p>

    <section class="card deuda-resumen">
      <div>
        <p class="etiqueta-saldo">{{ etiquetaSaldo }}</p>
        <p class="monto-saldo" :class="{ 'saldo-favor': saldo < 0, 'saldo-cero': saldo === 0 }">
          {{ pesos(saldo) }}
        </p>
        <p v-if="saldo < 0" class="nota-favor">
          Tienes {{ pesos(Math.abs(saldo)) }} a tu favor. Se descontarán automáticamente de tu próximo contrato.
        </p>
        <p v-if="deuda.actualizadoEn" class="meta-saldo">
          Última actualización: {{ fechaHora(deuda.actualizadoEn) }}
        </p>
      </div>

      <div class="acciones-deuda">
        <button class="primary" :disabled="!puedePagarTodo" @click="pagarTodo">
          {{ saldo > 0 ? `Pagar todo (${pesos(saldo)})` : 'Pagar todo' }}
        </button>
        <button class="secondary" :disabled="!puedeAbonar" @click="alternarAbono">
          {{ mostrarAbono ? 'Cancelar abono' : 'Abonar' }}
        </button>
      </div>

      <p v-if="saldo === 1" class="meta-saldo">
        Para una deuda de {{ pesos(1) }} no existe un abono entero menor; usa "Pagar todo".
      </p>

      <form v-if="mostrarAbono" class="form-abono" novalidate @submit.prevent="enviarAbono">
        <label for="monto-abono">
          Monto a abonar (entero en CLP, mayor a $0 y menor a {{ pesos(saldo) }})
        </label>
        <div class="fila-abono">
          <input
            id="monto-abono"
            v-model="montoAbono"
            type="number"
            inputmode="numeric"
            min="1"
            :max="saldo - 1"
            step="1"
            placeholder="Ej: 500"
            :disabled="operando"
          />
          <button class="primary" type="submit" :disabled="operando">Confirmar abono</button>
        </div>
      </form>
    </section>

    <section class="card">
      <h2>Historial de movimientos</h2>
      <p v-if="!deuda.movimientos.length" class="meta-saldo">Aún no registras cargos, abonos ni ajustes.</p>
      <div v-else class="tabla-wrap">
        <table class="tabla-movimientos">
          <thead>
            <tr>
              <th>Fecha</th>
              <th>Tipo</th>
              <th>Detalle</th>
              <th class="num">Monto</th>
              <th class="num">Saldo resultante</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="mov in deuda.movimientos" :key="mov.id">
              <td>{{ fechaHora(mov.fecha) }}</td>
              <td>{{ tiposMovimiento[mov.tipo] || mov.tipo }}</td>
              <td>{{ mov.detalle || '—' }}</td>
              <td class="num" :class="esCargo(mov.tipo) ? 'monto-cargo' : 'monto-descuento'">
                {{ formatoMontoMovimiento(mov) }}
              </td>
              <td class="num" :class="{ 'saldo-favor': Number(mov.saldoResultante) < 0 }">
                {{ pesos(mov.saldoResultante) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="card nota-negativa" aria-labelledby="titulo-deuda-negativa">
      <h2 id="titulo-deuda-negativa">¿Qué implica tener deuda negativa?</h2>
      <p>
        Una <strong>deuda negativa</strong> (por ejemplo, <strong>−$500</strong>) significa que tienes un
        <strong>saldo a favor</strong> con la plataforma: no debes dinero.
      </p>
      <ul>
        <li>
          <strong>Por qué ocurre:</strong> se genera cuando un administrador cancela un contrato por el cual ya habías
          realizado un abono o el pago total, ya que el sistema descuenta el valor completo del contrato cancelado de tu
          saldo acumulado.
        </li>
        <li>
          <strong>Cómo se usa:</strong> el saldo a favor queda guardado y se descuenta automáticamente del siguiente
          servicio que contrates. Por ejemplo, si tienes −$500 y contratas un retiro por $1.785, tu nueva deuda quedará
          en $1.285.
        </li>
        <li>
          <strong>Botones de pago:</strong> mientras tu saldo sea $0 o negativo, no corresponde abonar ni pagar el total,
          por lo que ambos botones permanecen deshabilitados.
        </li>
        <li>
          <strong>Alcance académico:</strong> los pagos, abonos y saldos a favor son simulados y no implican cobros ni
          devoluciones bancarias reales.
        </li>
      </ul>
    </section>
  </div>
</template>

<style scoped>
.deuda-resumen {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}
.etiqueta-saldo {
  margin: 0;
  font-size: 0.9rem;
  opacity: 0.8;
}
.monto-saldo {
  margin: 0.25rem 0;
  font-size: 2rem;
  font-weight: 700;
}
.saldo-favor {
  color: #067647;
}
.saldo-cero {
  opacity: 0.85;
}
.nota-favor {
  margin: 0.25rem 0 0;
  color: #067647;
  font-weight: 500;
}
.meta-saldo {
  margin: 0.25rem 0 0;
  font-size: 0.875rem;
  opacity: 0.75;
}
.acciones-deuda {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}
.form-abono {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  padding-top: 0.75rem;
  border-top: 1px solid rgba(0, 0, 0, 0.12);
}
.fila-abono {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  align-items: center;
}
.fila-abono input {
  max-width: 220px;
}
.tabla-wrap {
  overflow-x: auto;
}
.tabla-movimientos {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.92rem;
}
.tabla-movimientos th,
.tabla-movimientos td {
  padding: 0.6rem 0.75rem;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  text-align: left;
  vertical-align: top;
}
.tabla-movimientos th.num,
.tabla-movimientos td.num {
  text-align: right;
  white-space: nowrap;
}
.monto-cargo {
  color: #b42318;
  font-weight: 600;
}
.monto-descuento {
  color: #067647;
  font-weight: 600;
}
.nota-negativa ul {
  margin: 0.5rem 0 0;
  padding-left: 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
}
</style>
