<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';
import router from "@/router";
import { api } from '@/http-api';
import { ImageType } from '@/image'
import { useEventBus } from '@/eventBus';
import './globalStyles.css'; // Assurez-vous que le chemin est correct
import { fetchImageList } from '@/imageUtils';




const selectedId = ref(-1);
const imageList = ref<ImageType[]>([]);
getImageList();

function getImageList() {
  api.getImageList().then((data) => {
    imageList.value = data;
  }).catch(e => {
    console.log(e.message);
  });
}


onMounted(() => {
  useEventBus().on('image-deleted', fetchImageList);
});

onUnmounted(() => {
  useEventBus().off('image-deleted', fetchImageList);
});


function showImage() {
  router.push({ name: 'image', params: { id: selectedId.value } })
}


</script>

<template>
  <div class="container">
    <h3 class="title-choose-image" >Choose an image</h3>
    <div>
      <select class="select-button" v-model="selectedId" @change="showImage">
        <option v-for="image in imageList" :value="image.id" :key="image.id">{{ image.name }}</option>
      </select>
    </div>
  </div>
</template>

<style scoped>
</style>
