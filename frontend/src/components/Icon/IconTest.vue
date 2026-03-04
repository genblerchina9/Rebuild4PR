<template>
  <div class="icon-test-container">
    <h2>Lucide Icons 图标测试</h2>

    <div class="test-section">
      <h3>基础用法</h3>
      <div class="icon-row">
        <Icon name="User" />
        <Icon name="Settings" />
        <Icon name="Home" />
        <Icon name="Menu" />
        <Icon name="Search" />
        <Icon name="Bell" />
      </div>
    </div>

    <div class="test-section">
      <h3>自定义大小</h3>
      <div class="icon-row">
        <Icon name="Star" :size="16" />
        <Icon name="Star" :size="20" />
        <Icon name="Star" :size="24" />
        <Icon name="Star" :size="32" />
      </div>
    </div>

    <div class="test-section">
      <h3>自定义颜色</h3>
      <div class="icon-row">
        <Icon name="Circle" color="#409EFF" />
        <Icon name="Circle" color="#67C23A" />
        <Icon name="Circle" color="#E6A23C" />
        <Icon name="Circle" color="#F56C6C" />
      </div>
    </div>

    <div class="test-section">
      <h3>线条粗细</h3>
      <div class="icon-row">
        <Icon name="Smile" :stroke-width="1" />
        <Icon name="Smile" :stroke-width="2" />
        <Icon name="Smile" :stroke-width="3" />
      </div>
    </div>

    <div class="test-section">
      <h3>箭头图标</h3>
      <div class="icon-row">
        <Icon name="ChevronLeft" />
        <Icon name="ChevronRight" />
        <Icon name="ChevronUp" />
        <Icon name="ChevronDown" />
      </div>
    </div>

    <div class="test-section">
      <h3>状态图标</h3>
      <div class="icon-row">
        <Icon name="Check" color="#67C23A" />
        <Icon name="X" color="#F56C6C" />
        <Icon name="AlertCircle" color="#E6A23C" />
        <Icon name="Info" color="#409EFF" />
      </div>
    </div>

    <div class="test-section">
      <h3>常用操作</h3>
      <div class="icon-row">
        <Icon name="Edit" />
        <Icon name="Trash" />
        <Icon name="Plus" />
        <Icon name="Save" />
        <Icon name="RefreshCw" />
      </div>
    </div>
  </div>
</template>

<script setup>
import Icon from './index.vue'
</script>

<style scoped>
.icon-test-container {
  padding: 20px;
  max-width: 800px;
  margin: 0 auto;
}

h2 {
  margin-bottom: 24px;
  color: var(--text-primary);
}

.test-section {
  margin-bottom: 32px;
  padding: 16px;
  background: var(--bg-section);
  border-radius: 8px;
}

h3 {
  margin-bottom: 16px;
  color: var(--text-regular);
  font-size: 16px;
}

.icon-row {
  display: flex;
  gap: 16px;
  align-items: center;
  flex-wrap: wrap;
}
</style>
