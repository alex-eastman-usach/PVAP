<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../services/api.js'
import ListadoRetiros from '../components/ListadoRetiros.vue'
import ContratoDatos from '../components/ContratoDatos.vue'
import DocumentoPanel from '../components/DocumentoPanel.vue'

const contratos = ref([])
const error = ref('')
const loading = ref(false)
const route = useRoute()
const mostrarAviso = ref(true)
const nuevo = computed(() => mostrarAviso.value && contratos.value.find(c => c.codigo === route.query.nuevo))

const solicitandoId = ref(null)
const motivoCancelacion = ref('')
const enviando = ref(false)
const errorSolicitud = ref('')

function puedeSolicitar(contrato) {
  return !['COMPLETADO', 'CANCELADO'].includes(contrato.estado) && !contrato.solicitudCancelacion
}

function abrirSolicitud(id) {
  solicitandoId.value = id
  motivoCancelacion.value = ''
  errorSolicitud.value = ''
}

function cerrarSolicitud() {
  solicitandoId.value = null
  motivoCancelacion.value = ''
  errorSolicitud.value = ''
}

async function enviarSolicitud(contrato) {
  if (enviando.value) return
  enviando.value = true
  errorSolicitud.value = ''
  try {
    const actualizado = await api(`/contratos/${contrato.id}/solicitar-cancelacion`, {
      method: 'POST',
      body: { motivo: motivoCancelacion.value }
    })
    contratos.value = contratos.value.map(c => c.id === actualizado.id ? actualizado : c)
    cerrarSolicitud()
  } catch (e) { errorSolicitud.value = e.message }
  finally { enviando.value = false }
}

async function cargar() {
  loading.value = true
  error.value = ''
  try { contratos.value = await api('/contratos/mis-contratos') }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
onMounted(cargar)
</script>

<template>
  <section class="page-heading heading-row">
    <div><p class="eyebrow">Seguimiento</p><h1>Mis contratos</h1><p>Consulta la programación y el resultado de tus retiros.</p></div>
    <button class="secondary" :disabled="loading" @click="mostrarAviso = false; cargar()">Actualizar seguimiento</button>
  </section>
  <p v-if="nuevo" class="success" role="status">Contratación registrada. Código de seguimiento: <strong>{{ nuevo.codigo }}</strong>.</p>
  <p v-if="loading" role="status">Cargando contratos…</p>
  <p v-else-if="error" class="error" role="alert">{{ error }}</p>
  <div v-else-if="!contratos.length" class="card"><p>Aún no tienes contratos.</p><RouterLink class="primary action" to="/servicios">Ver servicios</RouterLink></div>
  <ListadoRetiros v-else :contratos="contratos" v-slot="{ contrato }">
    <article :key="contrato.id" class="card">
      <ContratoDatos :contrato="contrato" />
      <div v-if="puedeSolicitar(contrato)" class="cancelacion-cliente">
        <button v-if="solicitandoId !== contrato.id" type="button" class="danger" @click="abrirSolicitud(contrato.id)">
          Solicitar cancelación
        </button>
        <form v-else @submit.prevent="enviarSolicitud(contrato)">
          <label>Motivo de la solicitud de cancelación *
            <textarea v-model.trim="motivoCancelacion" maxlength="400" rows="2" required placeholder="Explica brevemente por qué necesitas cancelar este contrato"></textarea>
          </label>
          <p v-if="errorSolicitud" class="error" role="alert">{{ errorSolicitud }}</p>
          <div class="button-row">
            <button type="submit" class="danger" :disabled="enviando">{{ enviando ? 'Enviando…' : 'Enviar solicitud' }}</button>
            <button type="button" class="secondary" :disabled="enviando" @click="cerrarSolicitud">Volver</button>
          </div>
        </form>
      </div>
      <DocumentoPanel :contrato-id="contrato.id" />
    </article>
  </ListadoRetiros>
</template>

<style scoped>
.cancelacion-cliente { margin: 14px 0; padding-top: 14px; border-top: 1px solid var(--border); }
</style>
