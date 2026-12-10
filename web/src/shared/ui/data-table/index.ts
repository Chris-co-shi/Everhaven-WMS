import { VxeUI } from 'vxe-table'
import { translate } from '@/shared/i18n'
import 'vxe-table/es/style.css'
import './table-theme.css'

const messages: Record<string, string> = {
  'vxe.table.emptyText': 'common.empty',
  'vxe.loading.text': 'common.loading',
  'vxe.table.sortAsc': 'common.sortAscending',
  'vxe.table.sortDesc': 'common.sortDescending',
}

VxeUI.setConfig({ i18n: (key) => translate(messages[key] ?? key) })

export { VxeTable, VxeColumn } from 'vxe-table'
export { default as EverHavenDataTable } from './EverHavenDataTable.vue'
