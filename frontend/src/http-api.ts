import axios, { AxiosResponse, AxiosError } from 'axios';
import { ImageType } from '@/image'; // Assurez-vous que le chemin d'accès est correct
import { useEventBus } from '@/eventBus'; 
import { ref, onMounted, onUnmounted } from 'vue';

const instance = axios.create({
  baseURL: "/",
  timeout: 15000,
});

const imageList = ref<ImageType[]>([]);
const currentIndex = ref(0);
const imageSrc = ref('');

const responseBody = (response: AxiosResponse) => response.data;

const requests = {
  get: (url: string, param: {}) => instance.get(url, param).then(responseBody),
  post: (url: string, body: {}) => instance.post(url, body, { headers: { "Content-Type": "multipart/form-data" }, }).then(responseBody),
  put: (url: string, body: {}) => instance.put(url, body).then(responseBody),
  delete: (url: string) => instance.delete(url).then(responseBody)
};

export const api = {
  getImageList: (): Promise<ImageType[]> => requests.get('images', {}),
  getImage: (id: number): Promise<Blob> => requests.get(`images/${id}`, { responseType: "blob" }),
  createImage: (form: FormData): Promise<ImageType> => requests.post('images', form).then((response) => {
    const { emit } = useEventBus();
    emit('image-uploaded');
    return response;
  }),
  deleteImage: (id: number): Promise<void> => requests.delete(`images/${id}`),
  getImageFromFileSystem(imageName: string): Promise<Blob> {
    return fetch(`/images/${imageName}`)
      .then(response => {
        if (!response.ok) {
          throw new Error('Image not found');
        }
        return response.blob();
      });
  },
  // Add a method to fetch similar images
  getSimilarImages: (id: number, limit: number = 5): Promise<ImageType[]> => 
    requests.get(`images/${id}/similar?number=${limit}`, {}),

  
};
