package pdl.backend;

import java.io.IOException;
import java.nio.file.Files;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;
import org.springframework.http.MediaType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.*;
import java.awt.Color;
import java.util.stream.Collectors;

@Repository
public class ImageDao implements Dao<Image> {

    private final Map<Long, Image> images = new HashMap<>();
    private final double similarityThreshold = 0.7;

    private final ImagesDataBase imagesDataBase;

    @Autowired
    public ImageDao(ImagesDataBase imagesDB) {
        this.imagesDataBase = imagesDB;
        final ClassPathResource imgFile = new ClassPathResource("test.jpg");
        byte[] fileContent;
        try {
            fileContent = Files.readAllBytes(imgFile.getFile().toPath());
            Image img = new Image("test.jpg", fileContent, MediaType.IMAGE_JPEG_VALUE); // Utiliser la valeur de chaîne du MediaType.
            images.put(img.getId(), img);
        } catch (final IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Optional<Image> retrieve(final long id) {
        return Optional.ofNullable(images.get(id));
    }

    @Override
    public List<Image> retrieveAll() {
        return new ArrayList<Image>(images.values());
    }

    @Override
    public void create(final Image img) {
        imagesDataBase.insertOrUpdate(img);
        images.put(img.getId(), img);
    }

    @Override
    public void update(final Image img, final String[] params) {
        img.setName(Objects.requireNonNull(params[0], "Name cannot be null"));
        images.put(img.getId(), img);
    }

    @Override
    public void delete(final Image img) {
        images.remove(img.getId());
    }
    
    public void deleteImage(long id) {
    imagesDataBase.deleteImage(id);
}
/*
public ResponseEntity<?> findSimilarImages(long id, int n) {
        Optional<Image> targetImage = imagesDataBase.findImageById(id);
        if (!targetImage.isPresent()) {
            return ResponseEntity.notFound().build();
        }

        List<Image> similarImages = imagesDataBase.findSimilarImages(targetImage.get(), n);
        return ResponseEntity.ok(similarImages);
    }
/* 
    public List<Image> findSimilar(Image referenceImage, int number, String descriptor) throws IOException {
        if (!(descriptor.equals("color") || descriptor.equals("size"))) {
            throw new IllegalArgumentException("Descriptor non reconnu.");
        }

        int[][] referenceHistogram = null;
        String referenceSize = null;

        if (descriptor.equals("color")) {
            // Convertir l'image de référence en histogramme de couleur si nécessaire
            referenceHistogram = calculateColorHistogram(referenceImage);
        } else if (descriptor.equals("size")) {
            // Convertir l'image de référence en dimension si nécessaire
            referenceSize = getSizeDescription(referenceImage);
        }

        PriorityQueue<ImageSimilarity> queue = new PriorityQueue<>();

        for (Image image : images.values()) {
            double score = 0.0;

            if (descriptor.equals("color")) {
                int[][] imageHistogram = calculateColorHistogram(image);
                score = compareHistograms(referenceHistogram, imageHistogram);
            } else if (descriptor.equals("size")) {
                String imageSize = getSizeDescription(image);
                score = compareSize(referenceSize, imageSize);
            }

            if (score <= similarityThreshold) {
                queue.add(new ImageSimilarity(image, score));
            }
        }

        List<Image> similarImages = new ArrayList<>();
        while (!queue.isEmpty() && similarImages.size() < number) {
            similarImages.add(queue.poll().image);
        }

        return similarImages;
    }
 */   

    private int[][] calculateColorHistogram(Image image) throws IOException {
        ByteArrayInputStream bais = new ByteArrayInputStream(image.getData());
        BufferedImage bufferedImage = ImageIO.read(bais);

        // Création de l'histogramme pour les 3 canaux RGB
        int[][] histogram = new int[3][256];
        for (int x = 0; x < bufferedImage.getWidth(); x++) {
            for (int y = 0; y < bufferedImage.getHeight(); y++) {
                int rgb = bufferedImage.getRGB(x, y);
                histogram[0][(rgb >> 16) & 0xFF]++; // Rouge
                histogram[1][(rgb >> 8) & 0xFF]++;  // Vert
                histogram[2][(rgb) & 0xFF]++;       // Bleu
            }
        }
        return histogram;
    }
/*
    private double compareHistograms(int[][] hist1, int[][] hist2) {
        double sum = 0;
        for (int i = 0; i < 3; i++) { // Pour chaque canal de couleur
            for (int j = 0; j < 256; j++) { // Pour chaque valeur de ce canal
                double diff = hist1[i][j] - hist2[i][j];
                sum += diff * diff;
            }
        }
        return -Math.sqrt(sum); // Le '-' est pour inverser l'ordre dans la PriorityQueue
    }

    private String getSizeDescription(Image image) throws IOException {
        ByteArrayInputStream bais = new ByteArrayInputStream(image.getData());
        BufferedImage bufferedImage = ImageIO.read(bais);
        return bufferedImage.getWidth() + "x" + bufferedImage.getHeight();
    }


*/
    private double compareHistograms(int[] histogram1, int[] histogram2) {
        double sum = 0;
        for (int i = 0; i < histogram1.length; i++) {
            double diff = histogram1[i] - histogram2[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }

    public List<Image> findSimilarImages(Image referenceImage, int number) {
        List<Image> allImages = new ArrayList<>(images.values());
        return allImages.stream()
            .filter(image -> image.getId() != referenceImage.getId()) // Change here: use != instead of !.equals
            .sorted(Comparator.comparingDouble(image -> compareHistograms(referenceImage.getHistogramRgb(), image.getHistogramRgb())))
            .limit(number)
            .collect(Collectors.toList());
    }
    

    private double compareSize(String size1, String size2) {
        String[] parts1 = size1.split("x");
        String[] parts2 = size2.split("x");

        int width1 = Integer.parseInt(parts1[0]);
        int height1 = Integer.parseInt(parts1[1]);
        int width2 = Integer.parseInt(parts2[0]);
        int height2 = Integer.parseInt(parts2[1]);

        // Calculer la différence relative des tailles
        double widthDiff = Math.abs(width1 - width2) / (double) Math.max(width1, width2);
        double heightDiff = Math.abs(height1 - height2) / (double) Math.max(height1, height2);

        // Retourner le score basé sur la différence de taille
        return (widthDiff + heightDiff) / 2.0; // La valeur retour est la moyenne des différences relatives
    }
}