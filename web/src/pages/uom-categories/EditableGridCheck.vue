<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import { useForm } from '@tanstack/vue-form'
import { z } from '@/shared/lib/validation'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenDecimalInput, submitWithFocus, validDecimal } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'

const { t } = useLocale()
const rules = { required: true, allowNegative: false, precision: 18, min: '0' }
const schema = z.object({
  lines: z.array(
    z.object({
      key: z.string(),
      quantity: z
        .union([z.string(), z.object({ raw: z.string(), locale: z.string() })])
        .transform((value, ctx) => {
          if (validDecimal(value, rules)) return value
          ctx.addIssue({ code: 'custom', message: 'system.common.invalidDecimal' })
          return z.NEVER
        }),
    }),
  ),
})
const draft = useForm({
  defaultValues: { lines: [] } as z.input<typeof schema>,
  validators: { onSubmit: schema },
  onSubmit: ({ value }) => {
    verified.value = JSON.stringify(schema.parse(value).lines.map((line) => line.quantity))
  },
})
const lines = draft.useStore((state) => state.values.lines)
const rows = computed((previous?: { key: string }[]) => {
  const current = lines.value
  if (
    previous?.length === current.length &&
    previous.every((row, index) => row.key === current[index]?.key)
  )
    return previous
  return current.map(({ key }) => ({ key }))
})
const verified = ref('')
const table = ref<HTMLElement>()
let nextKey = 0
let pendingFocus: string | undefined

function add() {
  const key = 'quantity-' + ++nextKey
  pendingFocus = key
  draft.pushFieldValue('lines', { key, quantity: '' })
  verified.value = ''
}

// Vxe 的行渲染可能晚于表单的 nextTick；等目标单元格真正挂载后再聚焦。
async function focusAddedRow(key: string, element: unknown) {
  if (pendingFocus !== key || !(element instanceof HTMLElement)) return
  await nextTick()
  if (pendingFocus !== key || !element.isConnected) return
  const input = element.querySelector<HTMLInputElement>('input[inputmode="decimal"]')
  if (!input) return
  pendingFocus = undefined
  input.focus()
}

function remove(index: number) {
  draft.removeFieldValue('lines', index)
  verified.value = ''
}

function advance(event: KeyboardEvent) {
  if (event.isComposing || event.keyCode === 229) return
  event.preventDefault()
  event.stopPropagation()
  const fields = Array.from(
    table.value?.querySelectorAll<HTMLInputElement>('input[inputmode="decimal"]') ?? [],
  )
  const index = fields.indexOf(event.target as HTMLInputElement)
  fields[index + (event.shiftKey ? -1 : 1)]?.focus()
}
</script>

<template>
  <form
    class="everhaven-data-table everhaven-form-section rounded-lg border border-border bg-surface p-4"
    novalidate
    @submit.prevent="submitWithFocus($event, draft.handleSubmit)"
  >
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h2 class="text-section-title font-semibold">{{ t('stage5.grid.title') }}</h2>
      <EverHavenButton variant="outline" @click="add">{{ t('stage5.grid.add') }}</EverHavenButton>
    </div>
    <div ref="table">
      <VxeTable :data="rows" :row-config="{ keyField: 'key', useKey: true }">
        <VxeColumn :title="t('stage5.grid.quantity')" min-width="220">
          <template #default="{ row, rowIndex }">
            <div :ref="(element) => focusAddedRow(row.key, element)">
              <draft.Field
                :key="row.key + ':' + rowIndex"
                :name="`lines[${rowIndex}].quantity`"
                v-slot="{ field }"
              >
                <EverHavenDecimalInput
                  :id="row.key"
                  :aria-label="t('stage5.grid.quantity') + ' ' + (rowIndex + 1)"
                  :model-value="field.state.value"
                  v-bind="rules"
                  :error="
                    field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined
                  "
                  @blur="field.handleBlur"
                  @keydown.enter="advance"
                  @update:model-value="
                    (value) => {
                      field.handleChange(value)
                      verified = ''
                    }
                  "
                />
              </draft.Field>
            </div>
          </template>
        </VxeColumn>
        <VxeColumn :title="t('common.actions')" width="148">
          <template #default="{ rowIndex }">
            <EverHavenButton variant="ghost" @click="remove(rowIndex)">{{
              t('common.delete')
            }}</EverHavenButton>
          </template>
        </VxeColumn>
      </VxeTable>
    </div>
    <div class="everhaven-form-actions">
      <EverHavenButton :disabled="!lines.length" type="submit">{{
        t('stage5.grid.validate')
      }}</EverHavenButton>
    </div>
    <output v-if="verified" class="break-all font-mono">{{ verified }}</output>
  </form>
</template>
