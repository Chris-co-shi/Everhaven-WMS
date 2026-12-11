<script setup lang="ts">
defineProps<{
  id: string
  label: string
  description?: string
  error?: string
  required?: boolean
}>()
</script>

<template>
  <div class="everhaven-form-field">
    <label :for="id">
      {{ label
      }}<span v-if="required" class="everhaven-form-field__required" aria-hidden="true"> *</span>
    </label>
    <slot
      :id="id"
      :invalid="error ? true : undefined"
      :described-by="
        [description ? id + '-description' : '', error ? id + '-error' : '']
          .filter(Boolean)
          .join(' ') || undefined
      "
    />
    <p v-if="description" :id="id + '-description'" class="text-sm text-muted-foreground">
      {{ description }}
    </p>
    <p v-if="error" :id="id + '-error'" class="text-sm text-destructive" role="alert">
      {{ error }}
    </p>
  </div>
</template>
