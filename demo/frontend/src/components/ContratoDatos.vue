<script setup>
import { estados, frecuencias, pesos, fechaCL, kg } from '../services/format.js'
defineProps({ contrato: { type: Object, required: true } })
</script>

<template>
  <div class="contract-header">
    <div><h2>{{ contrato.servicio }}</h2><p class="code">{{ contrato.codigo }}</p></div>
    <span class="status" :data-state="contrato.estado">{{ estados[contrato.estado] }}</span>
  </div>
  <dl class="details">
    <div><dt>Cliente</dt><dd>{{ contrato.cliente }}</dd></div>
    <div><dt>Material</dt><dd>{{ contrato.material }}</dd></div>
    <div><dt>Estimación</dt><dd>{{ kg(contrato.pesoEstimadoKg) }}</dd></div>
    <div><dt>Total</dt><dd>{{ pesos(contrato.montoTotal) }}</dd></div>
    <div><dt>Dirección</dt><dd>{{ contrato.direccionRetiro }}, {{ contrato.comuna }}</dd></div>
    <div><dt>Fecha preferida</dt><dd>{{ fechaCL(contrato.fechaPreferida) }} · {{ contrato.franjaHoraria }}</dd></div>
    <div><dt>Frecuencia</dt><dd>{{ frecuencias[contrato.frecuencia] || 'Sin registro' }}</dd></div>
    <div v-if="contrato.observaciones"><dt>Observaciones</dt><dd>{{ contrato.observaciones }}</dd></div>
    <div v-if="contrato.fechaProgramada"><dt>Fecha programada</dt><dd>{{ fechaCL(contrato.fechaProgramada) }}</dd></div>
    <div v-if="contrato.encargado"><dt>Encargado</dt><dd>{{ contrato.encargado }}</dd></div>
    <div v-if="contrato.ruta"><dt>Ruta</dt><dd>{{ contrato.ruta }}</dd></div>
    <div v-if="contrato.pesoRealKg != null"><dt>Peso real</dt><dd>{{ kg(contrato.pesoRealKg) }}</dd></div>
    <div v-if="contrato.fechaEfectiva"><dt>Retiro realizado</dt><dd>{{ fechaCL(contrato.fechaEfectiva) }}</dd></div>
    <div v-if="contrato.motivoCancelacion"><dt>Motivo de cancelación</dt><dd>{{ contrato.motivoCancelacion }}</dd></div>
  </dl>
</template>
