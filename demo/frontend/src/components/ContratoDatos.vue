<script setup>
import { estados, frecuencias, pesos, fechaCL, kg, rangoContrato } from '../services/format.js'
defineProps({ contrato: { type: Object, required: true } })
</script>

<template>
  <div class="contract-header">
    <div><h2>{{ contrato.servicio }}</h2><p class="code">{{ contrato.codigo }}</p></div>
    <span class="status" :data-state="contrato.estado">{{ estados[contrato.estado] }}</span>
  </div>
  <p v-if="contrato.solicitudCancelacion" class="alerta-cancelacion" role="status">
    <strong>Solicitud de cancelación pendiente de revisión:</strong> {{ contrato.motivoSolicitudCancelacion }}
  </p>
  <p v-else-if="contrato.respuestaCancelacion && contrato.estado === 'CANCELADO'" class="respuesta-aprobada" role="status">
    <strong>Solicitud de cancelación aprobada por el administrador:</strong> {{ contrato.respuestaCancelacion }}
  </p>
  <p v-else-if="contrato.respuestaCancelacion && contrato.estado !== 'CANCELADO'" class="respuesta-rechazo" role="status">
    <strong>Solicitud de cancelación rechazada por el administrador:</strong> {{ contrato.respuestaCancelacion }}
  </p>
  <dl class="details">
    <div><dt>Cliente</dt><dd>{{ contrato.cliente }}</dd></div>
    <div><dt>Material</dt><dd>{{ contrato.material }}</dd></div>
    <div><dt>Estimación</dt><dd>{{ kg(contrato.pesoEstimadoKg) }}</dd></div>
    <div><dt>Total</dt><dd>{{ pesos(contrato.montoTotal) }}</dd></div>
    <div><dt>Dirección</dt><dd>{{ contrato.direccionRetiro }}, {{ contrato.comuna }}</dd></div>
    <div><dt>Fecha preferida</dt><dd>{{ fechaCL(contrato.fechaPreferida) }} · {{ contrato.franjaHoraria }}</dd></div>
    <div><dt>Frecuencia</dt><dd>{{ frecuencias[contrato.frecuencia] || 'Sin registro' }}</dd></div>
    <div v-if="contrato.fechaTermino">
      <dt>Vigencia del contrato</dt>
      <dd>{{ rangoContrato(contrato.fechaProgramada || contrato.fechaPreferida, contrato.fechaTermino) }}</dd>
    </div>
    <div v-if="contrato.observaciones"><dt>Observaciones</dt><dd>{{ contrato.observaciones }}</dd></div>
    <div v-if="contrato.fechaProgramada"><dt>Fecha programada</dt><dd>{{ fechaCL(contrato.fechaProgramada) }}</dd></div>
    <div v-if="contrato.encargado"><dt>Encargado</dt><dd>{{ contrato.encargado }}</dd></div>
    <div v-if="contrato.ruta"><dt>Ruta</dt><dd>{{ contrato.ruta }}</dd></div>
    <div v-if="contrato.pesoRealKg != null"><dt>Peso real</dt><dd>{{ kg(contrato.pesoRealKg) }}</dd></div>
    <div v-if="contrato.fechaEfectiva"><dt>Retiro realizado</dt><dd>{{ fechaCL(contrato.fechaEfectiva) }}</dd></div>
    <div v-if="contrato.motivoCancelacion"><dt>Motivo de cancelación</dt><dd>{{ contrato.motivoCancelacion }}</dd></div>
  </dl>
</template>

<style scoped>
.alerta-cancelacion {
  border-left: 4px solid #b47c13;
  background: #fff7e5;
  color: #5c3d05;
  padding: 10px 14px;
  border-radius: 6px;
  margin: 0 0 14px;
  font-size: .92rem;
}
.respuesta-aprobada {
  border-left: 4px solid var(--green);
  background: #edf7f0;
  color: #164837;
  padding: 10px 14px;
  border-radius: 6px;
  margin: 0 0 14px;
  font-size: .92rem;
}
.respuesta-rechazo {
  border-left: 4px solid #9c2922;
  background: #fff4f1;
  color: #6b1d18;
  padding: 10px 14px;
  border-radius: 6px;
  margin: 0 0 14px;
  font-size: .92rem;
}
</style>
