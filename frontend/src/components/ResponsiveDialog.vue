<template>
  <el-dialog
    v-if="!isMobile"
    :model-value="modelValue"
    :title="title"
    :width="width"
    :close-on-click-modal="closeOnClickModal"
    v-bind="$attrs"
    @update:model-value="handleUpdate"
  >
    <slot />
    <template v-if="$slots.footer" #footer>
      <slot name="footer" />
    </template>
  </el-dialog>
  <el-drawer
    v-else
    :model-value="modelValue"
    :title="title"
    direction="rtl"
    size="85%"
    :close-on-click-modal="closeOnClickModal"
    v-bind="$attrs"
    @update:model-value="handleUpdate"
  >
    <slot />
    <template v-if="$slots.footer" #footer>
      <slot name="footer" />
    </template>
  </el-drawer>
</template>

<script setup>
import { useIsMobile } from '@/composables/useIsMobile.js'

defineOptions({ inheritAttrs: false })

defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  width: { type: String, default: '500px' },
  closeOnClickModal: { type: Boolean, default: true }
})

const emit = defineEmits(['update:modelValue'])

const isMobile = useIsMobile()
const handleUpdate = (value) => emit('update:modelValue', value)
</script>
