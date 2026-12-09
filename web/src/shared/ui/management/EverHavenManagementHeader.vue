<script setup lang="ts">
import './everhaven-management.css'

defineProps<{ titleId: string; title: string }>()
</script>

<template>
  <header class="everhaven-management-header">
    <h1 :id="titleId">{{ title }}</h1>
    <div class="everhaven-management-header__actions"><slot name="actions" /></div>
  </header>
</template>
