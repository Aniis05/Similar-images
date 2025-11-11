package pdl.backend;

import java.util.PriorityQueue;
import java.awt.Color;

// Classe pour stocker les images et leur score de similitude
class ImageSimilarity implements Comparable<ImageSimilarity> {
    public Image image;
    public double score;

    public ImageSimilarity(Image image, double score) {
        this.image = image;
        this.score = score;
    }

    // Pour que l'image avec le score le plus élevé soit prioritaire
    @Override
    public int compareTo(ImageSimilarity other) {
        return Double.compare(other.score, this.score);
    }
}