<script setup lang="ts">
import { ref, watch } from 'vue'

const props = defineProps<{ message: string }>()
const visible = ref('')
watch(
  () => props.message,
  (message, _, onCleanup) => {
    visible.value = message
    if (!message) return
    const timer = setTimeout(() => (visible.value = ''), 5000)
    onCleanup(() => clearTimeout(timer))
  },
)
</script>

<template>
  <Teleport to="body">
    <div class="everhaven-success-toast" role="status" aria-atomic="true">
      <p v-if="visible">{{ visible }}</p>
    </div>
  </Teleport>
</template>

<style scoped>
.everhaven-success-toast {
  position: fixed;
  z-index: 100;
  inset-block-start: var(--everhaven-space-4);
  inset-inline-end: var(--everhaven-space-4);
  max-inline-size: min(24rem, calc(100vw - 2rem));
  pointer-events: none;
}

.everhaven-success-toast p {
  padding: var(--everhaven-space-3) var(--everhaven-space-4);
  border: 1px solid var(--everhaven-color-border);
  border-inline-start: 3px solid var(--everhaven-color-brand);
  border-radius: var(--everhaven-radius-control);
  background: var(--everhaven-color-bg-surface);
  color: var(--everhaven-color-text-primary);
}
</style>
