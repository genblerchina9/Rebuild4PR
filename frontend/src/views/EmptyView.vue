<template>
  <router-view v-slot="{ Component, route }">
    <keep-alive :include="settingsStore.cachedViews">
      <component :is="patchComponentName(Component, route)" :key="route.path" />
    </keep-alive>
  </router-view>
</template>

<script setup>
import { useSettingsStore } from '@/stores/settings'

const settingsStore = useSettingsStore()

function patchComponentName(comp, route) {
  if (comp?.type && route.name) {
    comp.type.name = route.name
  }
  return comp
}
</script>
