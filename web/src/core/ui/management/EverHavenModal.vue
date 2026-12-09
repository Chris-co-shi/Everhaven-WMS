<script setup lang="ts">
import { X } from '@lucide/vue'
import {
  DialogContent,
  DialogDescription,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
} from 'reka-ui'
import EverHavenButton from '../EverHavenButton.vue'
import EverHavenLoading from '../EverHavenLoading.vue'
import './everhaven-modal.css'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    description: string
    closeLabel: string
    trigger?: HTMLElement
    width?: number
    busy?: boolean
    busyText?: string
  }>(),
  { width: 640, busy: false, busyText: '' },
)
const emit = defineEmits<{ close: [] }>()
let opener: HTMLElement | null = null

function requestClose() {
  if (!props.busy) emit('close')
}

function rememberOpener() {
  opener =
    props.trigger ?? (document.activeElement instanceof HTMLElement ? document.activeElement : null)
}

function restoreOpener(event: Event) {
  if (opener?.isConnected && !opener.matches(':disabled') && opener !== document.body) {
    event.preventDefault()
    opener.focus()
  }
  opener = null
}
</script>

<template>
  <DialogRoot
    :open="open"
    @update:open="
      (value) => {
        if (!value) requestClose()
      }
    "
  >
    <DialogPortal>
      <DialogOverlay class="everhaven-modal__overlay" />
      <DialogContent
        class="everhaven-modal"
        :style="{ '--everhaven-modal-width': width + 'px' }"
        :aria-busy="busy"
        @open-auto-focus="rememberOpener"
        @close-auto-focus="restoreOpener"
        @escape-key-down="
          (event) => {
            if (busy) event.preventDefault()
          }
        "
        @interact-outside.prevent
      >
        <header class="everhaven-modal__header">
          <DialogTitle class="everhaven-modal__title">{{ title }}</DialogTitle>
          <EverHavenButton
            class="everhaven-modal__close"
            variant="outline"
            size="icon"
            :aria-label="closeLabel"
            :disabled="busy"
            @click="requestClose"
          >
            <X :size="18" aria-hidden="true" />
          </EverHavenButton>
        </header>
        <div class="everhaven-modal__body">
          <div class="everhaven-modal__content" :inert="busy">
            <DialogDescription class="mb-4 text-muted-foreground">{{
              description
            }}</DialogDescription>
            <slot />
          </div>
          <EverHavenLoading :model-value="busy" :text="busyText" />
        </div>
        <footer v-if="$slots.footer" class="everhaven-modal__footer"><slot name="footer" /></footer>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
