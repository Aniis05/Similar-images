<script setup lang="ts">
import { ref } from 'vue';
import { api } from '@/http-api';
import { ImageType } from '@/image';
import './globalStyles.css'; // Assurez-vous que le chemin est correct
import { onMounted, onUnmounted } from 'vue';
import { useEventBus } from '@/eventBus';
import { fetchImageList } from '@/imageUtils';



const selectedImageName = ref('');
const imageSrc = ref('');
const imageList = ref<ImageType[]>([]);

// Récupération de la liste des images
api.getImageList()
  .then(data => {
    imageList.value = data;
  })
  .catch(e => {
    console.error(e.message);
  });


  

// Fonction pour charger et afficher l'image sélectionnée
function showImage() {
  if (selectedImageName.value) {
    const imageName = selectedImageName.value;
    const imageURL = `http://localhost:8282/images/${imageName}`;

    imageSrc.value = imageURL;
  }
}

onMounted(() => {
  useEventBus().on('image-deleted', fetchImageList);
});

onUnmounted(() => {
  useEventBus().off('image-deleted', fetchImageList);
});
</script>

<template>
  <div class="container">
    <h3 class="title-choose-image" >Choose an image</h3>
    <div>
      <select  class="select-button" v-model="selectedImageName" @change="showImage" Select an image>
        <option v-for="image in imageList" :value="image.name" :key="image.id">{{ image.name }}</option>
      </select>
    </div>
    <div v-if="imageSrc">
      <img :src="imageSrc" alt="Selected image will appear here" />
    </div>
  </div>
</template>

<style scoped>
</style>
