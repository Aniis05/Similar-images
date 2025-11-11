// imageUtils.ts
import { ref } from 'vue';
import { api } from '@/http-api';
import { ImageType } from '@/image';

export const imageList = ref<ImageType[]>([]);

export function fetchImageList() {
  api.getImageList()
    .then((data) => {
      imageList.value = data;
    })
    .catch(e => {
      console.error(e.message);
    });
}
