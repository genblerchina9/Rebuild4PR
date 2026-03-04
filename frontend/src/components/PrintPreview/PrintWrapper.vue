<template>
  <div class="print-page" :class="{ landscape }">
    <slot />
  </div>
</template>

<script setup>
defineProps({
  landscape: { type: Boolean, default: false }
})
</script>
