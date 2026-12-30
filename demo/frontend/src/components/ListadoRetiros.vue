<script setup>
import { computed, ref, reactive, watch } from 'vue'
import Paginacion from './Paginacion.vue'
import { estados } from '../services/format.js'
import { filtrarRetiros, paginaDe } from '../services/listados.js'

const props = defineProps({ contratos: { type: Array, required: true } })
const inicial = { texto: '', fecha: '', comuna: '', estado: '' }
const filtros = reactive({ ...inicial })
const comunas = computed(() => [...new Set(props.contratos.map(c => c.comuna))].sort((a,b) => a.localeCompare(b, 'es')))
const lista = computed(() => filtrarRetiros(props.contratos, filtros))
const pagina = ref(1)
const bloque = computed(() => paginaDe(lista.value, pagina.value))
const inicio = ref(null)
watch(filtros, () => { pagina.value = 1 })
function cambiar(n) {
  pagina.value = n
  inicio.value.scrollIntoView({ block: 'start' })
}
</script>

<template>
  <div ref="inicio" class="toolbar filtros">
    <label>Buscar retiro<input v-model="filtros.texto" type="search" placeholder="Código, cliente, dirección o encargado" /></label>
    <label>Filtrar por estado<select v-model="filtros.estado"><option value="">Todos los estados</option><option v-for="(nombre, estado) in estados" :key="estado" :value="estado">{{ nombre }}</option></select></label>
    <label>Comuna<select v-model="filtros.comuna"><option value="">Todas</option><option v-for="comuna in comunas" :key="comuna">{{ comuna }}</option></select></label>
    <label>Fecha del retiro<input v-model="filtros.fecha" type="date" /></label>
    <button class="secondary" type="button" @click="Object.assign(filtros, inicial)">Limpiar filtros</button>
  </div>
  <p class="note" role="status">{{ lista.length }} de {{ contratos.length }} retiros · Se usa la fecha programada o, si aún falta, la preferida.</p>
  <p v-if="!lista.length" class="card">No hay coincidencias. Prueba con otros filtros.</p>
  <div v-else class="stack">
    <slot v-for="item in bloque.items" :key="item.id" :contrato="item" />
  </div>
  <Paginacion :pagina="bloque" @cambiar="cambiar" />
</template>
