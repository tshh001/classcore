<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: [String, Number], default: '' },
  options: { type: Array, default: () => [] },
  labelKey: { type: String, default: 'name' },
  valueKey: { type: String, default: 'id' },
  placeholder: { type: String, default: '请选择' },
  testId: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  filterable: { type: Boolean, default: false },
  clearable: { type: Boolean, default: true }
})

const emit = defineEmits(['update:modelValue', 'change'])

const selectedIndex = computed(() => props.options.findIndex(item =>
  String(item[props.valueKey]) === String(props.modelValue)
))
const selectedLabel = computed(() => {
  const selected = props.options[selectedIndex.value]
  return selected ? String(selected[props.labelKey]) : ''
})

function updateValue(value) {
  const normalized = value ?? ''
  emit('update:modelValue', normalized)
  emit('change', normalized)
}

function selectNativeOption(event) {
  const option = props.options[Number(event.detail.value)]
  updateValue(option ? option[props.valueKey] : '')
}
</script>

<template>
  <!-- #ifdef H5 -->
  <el-select
    class="select-field"
    :data-testid="testId"
    :model-value="modelValue"
    :placeholder="placeholder"
    :disabled="disabled"
    :filterable="filterable"
    :clearable="clearable"
    popper-class="classcore-select-popper"
    @update:model-value="updateValue"
  >
    <el-option
      v-for="option in options"
      :key="String(option[valueKey])"
      :label="String(option[labelKey])"
      :value="option[valueKey]"
    />
  </el-select>
  <!-- #endif -->
  <!-- #ifndef H5 -->
  <picker
    class="select-field"
    :data-testid="testId"
    :range="options"
    :range-key="labelKey"
    :value="Math.max(0, selectedIndex)"
    :disabled="disabled"
    @change="selectNativeOption"
  >
    <view class="form-input picker-value select-field-native">
      <text>{{ selectedLabel || placeholder }}</text>
      <text class="select-chevron">⌄</text>
    </view>
  </picker>
  <!-- #endif -->
</template>

<style lang="scss" scoped>
.select-field {
  display: block;
  width: 100%;
  min-width: 0;
  margin: 12rpx 0 20rpx;
  --el-color-primary: var(--brand);
}

:deep(.select-field-native) {
  margin: 0;
}
</style>
