<script setup lang="ts">
import { defineProps, ref } from 'vue';

const props = defineProps<{ imageUrl: string }>();
const showModal = ref(true);

function close() {
  showModal.value = false;
}
</script>

<template>
  <div v-if="showModal" class="modal">
    <span class="close" @click="close">&times;</span>
    <img :src="imageUrl" class="modal-content">
  </div>
</template>

<style scoped>
.modal {
  display: flex;
  position: fixed;
  z-index: 1;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  overflow: auto;
  background-color: rgba(0,0,0,0.5);
}

.modal-content {
  margin: auto;
  display: block;
  width: 80%;
  max-width: 700px;
}

.close {
  position: absolute;
  top: 15px;
  right: 35px;
  color: #fff;
  font-size: 40px;
  font-weight: bold;
  cursor: pointer;
}
</style>
