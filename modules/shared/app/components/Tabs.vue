<script setup lang="ts">
import { TabsContent, TabsList, TabsRoot, TabsTrigger } from 'reka-ui'

defineProps<{
  tabs: { value: string, label: string }[]
  /** Accessible name of the tab list. */
  label: string
}>()

const model = defineModel<string>({ required: true })
</script>

<template>
  <TabsRoot v-model="model">
    <TabsList
      :aria-label="label"
      class="flex gap-xs overflow-x-auto border-b border-system-outline-variant"
    >
      <!-- The focus ring sits inside the tab: the scrolling list would clip an outer one. -->
      <TabsTrigger
        v-for="tab in tabs"
        :key="tab.value"
        :value="tab.value"
        class="relative min-h-12 inline-flex cursor-pointer items-center gap-sm whitespace-nowrap px-md text-title-sm text-system-on-surface-variant state-layer data-[state=active]:text-system-primary data-[state=active]:after:absolute data-[state=active]:after:inset-x-md data-[state=active]:after:bottom-0 data-[state=active]:after:h-[3px] data-[state=active]:after:rounded-t-[3px] data-[state=active]:after:bg-system-primary data-[state=active]:after:content-[''] focus-visible:outline-offset-[-2px]"
      >
        <!-- `tab` slot: the label with a count pill. -->
        <slot name="tab" :tab="tab">
          {{ tab.label }}
        </slot>
      </TabsTrigger>
    </TabsList>
    <!-- One slot per tab: `panel-<value>`. -->
    <TabsContent v-for="tab in tabs" :key="tab.value" :value="tab.value" class="pt-md">
      <slot :name="`panel-${tab.value}`" />
    </TabsContent>
  </TabsRoot>
</template>
