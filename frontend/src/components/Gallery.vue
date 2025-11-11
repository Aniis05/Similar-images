<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import { api } from '@/http-api';
import { useEventBus } from '@/eventBus';
import { ImageType } from '@/image';
import './globalStyles.css'; // Assurez-vous que le chemin est correct

const imageList = ref<ImageType[]>([]);
const currentIndex = ref(0);
const imageSrc = ref('');



function getCurrentImageId() {
  return imageList.value[currentIndex.value]?.id || -1;
}

function reloadCurrentImage() {
  loadCurrentImage();
}


const { on, off } = useEventBus();

onMounted(() => {
  fetchImageList();
  on('image-uploaded', fetchImageList);
});

onUnmounted(() => {
  off('image-uploaded', fetchImageList);
});

function fetchImageList() {
  api.getImageList()
    .then((data) => {
      imageList.value = data;
    })
    .catch(e => {
      console.error(e.message);
    });
}

function loadCurrentImage() {
  const currentImage = imageList.value[currentIndex.value];
  if (!currentImage) return;

  api.getImageFromFileSystem(currentImage.name)
    .then(blob => {
      imageSrc.value = URL.createObjectURL(blob);
    })
    .catch(console.error);
    
}

function nextPage() {
  if (currentIndex.value < imageList.value.length - 1) {
    currentIndex.value++;
    loadCurrentImage();
  }
}

function prevPage() {
  if (currentIndex.value > 0) {
    currentIndex.value--;
    loadCurrentImage();
  }
}

function downloadCurrentImage() {
  const currentImage = imageList.value[currentIndex.value];
  if (!currentImage) return;

  api.getImageFromFileSystem(currentImage.name)
    .then(blob => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = currentImage.name || 'downloadedImage'; // Vous pouvez personnaliser le nom ici
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    })
    .catch(console.error);
}async function deleteCurrentImage() {
  const currentImage = imageList.value[currentIndex.value];
  if (!currentImage || !confirm('Are you sure you want to delete this image?')) {
    return;
  }

  try {
    await api.deleteImage(currentImage.id);
    alert('Image deleted successfully');
    useEventBus().emit('image-deleted');
    fetchImageList(); // Vous pourriez attendre cet appel aussi si nécessaire
  } catch (e) {
    console.error(e);
    alert('Failed to delete the image');
  }
}

function updateImageList() {
  fetchImageList();
}

function applyGrayScaleFilter() {
  const img = new Image();
  img.src = imageSrc.value;
  img.onload = () => {
    const canvas = document.createElement('canvas');
    const ctx = canvas.getContext('2d');

    if (!ctx) {
      console.error('Failed to get canvas context');
      return; // Sortie anticipée de la fonction si ctx est null
    }

    canvas.width = img.width;
    canvas.height = img.height;
    ctx.drawImage(img, 0, 0);
    const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
    const data = imageData.data;

    for (let i = 0; i < data.length; i += 4) {
      const avg = 0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2];
      data[i] = avg; // red
      data[i + 1] = avg; // green
      data[i + 2] = avg; // blue
    }

    ctx.putImageData(imageData, 0, 0);
    imageSrc.value = canvas.toDataURL();
  };
}


function applyBlurFilter() {
  const img = new Image();
  img.src = imageSrc.value;
  img.onload = () => {
    const canvas = document.createElement('canvas');
    const ctx = canvas.getContext('2d');

    if (!ctx) {
      console.error('Failed to get canvas context');
      return; 
    }

    canvas.width = img.width;
    canvas.height = img.height;
    
    ctx.drawImage(img, 0, 0);

    ctx.filter = 'blur(1px)';

    ctx.drawImage(canvas, 0, 0);

    imageSrc.value = canvas.toDataURL();
  };
}
const selectedFilter = ref('default');  // Modifié pour afficher l'option par défaut

function applySelectedFilter() {
  switch (selectedFilter.value) {
    case 'none':
      loadCurrentImage();
      break;
    case 'Gris':
      applyGrayScaleFilter();
      break;
    case 'Flou':
      applyBlurFilter();
      break;
    case 'default':
      // Ne rien faire si l'option par défaut est sélectionnée
      break;
  }
}

// Ajout de propriétés réactives pour les dimensions du recadrage
const cropX = ref(0);
const cropY = ref(0);
const cropWidth = ref(100);
const cropHeight = ref(100);

function applyCrop() {
  const img = new Image();
  img.src = imageSrc.value;
  img.onload = () => {
    const canvas = document.createElement('canvas');
    const ctx = canvas.getContext('2d');
    if (!ctx) {
      console.error('Failed to get canvas context');
      return;
    }

    canvas.width = cropWidth.value;
    canvas.height = cropHeight.value;

    ctx.drawImage(img, cropX.value, cropY.value, cropWidth.value, cropHeight.value, 0, 0, cropWidth.value, cropHeight.value);

    // Mise à jour de l'image recadrée
    canvas.toBlob((blob) => {
      if (blob) {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'croppedImage.png'; // Nom du fichier téléchargé
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url); // Nettoyer l'URL temporaire
      }
    }, 'image/png');
  };
}




onMounted(loadCurrentImage);
</script>

<template>
  <div class="container">
    <div class="image-display">
      <div class="imgs" v-if="imageSrc">
        <img :src="imageSrc" alt="Selected image will appear here"  class="responsive"/>
      </div>
    </div>
    <div>
      <button  class="button" @click="prevPage" :disabled="currentIndex === 0">Previous</button>
      <button class="button" @click="nextPage" :disabled="currentIndex === imageList.length - 1">Next</button>
      <button class="button" @click="downloadCurrentImage">Download</button>
      <button  class="button" @click="deleteCurrentImage">Delete</button> 
      <select class="select-button"  v-model="selectedFilter" @change="applySelectedFilter">
      <option disabled value="default">Appliquer un filtre</option>
      <option value="none">Image initiale</option>
      <option value="Gris">Gris</option>
      <option value="Flou">Flou</option>

</select>

<div class="crop-controls">
  <input v-model.number="cropX" type="number" placeholder="X coord" />
  <input v-model.number="cropY" type="number" placeholder="Y coord" />
  <input v-model.number="cropWidth" type="number" placeholder="Width" />
  <input v-model.number="cropHeight" type="number" placeholder="Height" />
  <button class="button" @click="applyCrop">Apply Crop</button>
</div>



    </div>
  </div>
</template>

<style scoped>
/* globalStyles.css */

img.responsive {
  width: 100%;       /* Adapte la largeur à l'espace disponible dans son conteneur parent */
  max-width: 800px;  /* Largeur maximale de l'image */
  height: auto;      /* La hauteur s'adapte pour maintenir le ratio de l'image */
  object-fit: contain; /* Garde le ratio de l'image sans la déformer, la contient dans les dimensions définies */
  margin: auto;      /* Centre l'image horizontalement si elle est plus petite que la largeur maximale */
  display: block;    /* Assure que l'image est traitée comme un bloc pour le centrage */
}

.crop-controls input {
  margin: 5px;
  width: 80px; /* Largeur fixe pour les champs d'entrée */
}


</style>
