<script setup>
defineProps({ pagina: { type: Object, required: true } })
const emit = defineEmits(['cambiar'])
</script>

<template>
  <nav v-if="pagina.total > 1" class="paginacion" aria-label="Paginación del listado">
    <button type="button" class="secondary" :disabled="pagina.actual === 1" @click="emit('cambiar', pagina.actual - 1)">Anterior</button>
    <span aria-live="polite">Página {{ pagina.actual }} de {{ pagina.total }}</span>
    <button type="button" class="secondary" :disabled="pagina.actual === pagina.total" @click="emit('cambiar', pagina.actual + 1)">Siguiente</button>
  </nav>
</template>

<style scoped>
.paginacion { align-items: center; justify-content: center; margin: 20px auto; gap: 10px; }
@media (max-width: 480px) {
  .paginacion { font-size: .9rem; }
  .paginacion button { padding: 8px; }
}
</style>
