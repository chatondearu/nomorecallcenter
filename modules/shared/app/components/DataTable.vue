<script setup lang="ts" generic="Row extends Record<string, unknown>">
defineProps<{
  columns: {
    key: string
    label: string
    align?: 'start' | 'end'
    /** Header read by assistive tech only: an actions column. */
    hideLabel?: boolean
    /** Its value names the row: no column label before it in the stacked layout. */
    rowHeading?: boolean
  }[]
  /** Accessible name of the table, not shown. */
  caption?: string
  rows: Row[]
  /** Property that identifies a row. */
  rowKey: keyof Row & string
}>()
</script>

<template>
  <div class="overflow-x-auto border border-system-outline-variant rounded-card bg-system-surface text-system-on-surface">
    <!-- Explicit roles: the stacked layout changes `display`, which drops table semantics in some screen readers. -->
    <table role="table" class="w-full border-collapse text-body-md">
      <caption v-if="caption" class="sr-only">
        {{ caption }}
      </caption>
      <thead role="rowgroup" class="max-md:hidden">
        <tr role="row">
          <th
            v-for="column in columns"
            :key="column.key"
            role="columnheader"
            scope="col"
            class="h-11 whitespace-nowrap px-md py-xs text-label-md text-system-on-surface-variant"
            :class="column.align === 'end' ? 'text-right' : 'text-left'"
          >
            <span :class="column.hideLabel ? 'sr-only' : ''">{{ column.label }}</span>
          </th>
        </tr>
      </thead>
      <tbody role="rowgroup">
        <!-- Below `md` a row stacks: each cell shows its column label before the value. -->
        <tr
          v-for="row in rows"
          :key="String(row[rowKey])"
          role="row"
          class="border-t border-system-outline-variant hover:bg-row-hover max-md:grid max-md:gap-xs max-md:px-md max-md:py-3"
        >
          <td
            v-for="column in columns"
            :key="column.key"
            role="cell"
            :data-label="column.hideLabel || column.rowHeading ? undefined : column.label"
            class="h-11 px-md py-xs align-middle max-md:h-auto max-md:flex max-md:gap-md max-md:p-0 max-md:text-right max-md:before:text-label-md max-md:before:text-system-on-surface-variant max-md:before:content-[attr(data-label)]"
            :class="[
              column.align === 'end' ? 'text-right' : 'text-left',
              column.rowHeading ? 'max-md:justify-start max-md:before:hidden' : 'max-md:justify-between',
            ]"
          >
            <!-- `cell-<key>` slot: a pill, a mono prefix, a row action. -->
            <slot :name="`cell-${column.key}`" :row="row">
              {{ row[column.key] }}
            </slot>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
