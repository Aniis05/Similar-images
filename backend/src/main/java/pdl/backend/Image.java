package pdl.backend;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;
import boofcv.alg.color.ColorHsv;
import boofcv.io.image.ConvertBufferedImage;
import java.io.IOException;

public class Image {
    private static Long count = 0L; // Initialisation de count
    private Long id;
    private String name;
    private byte[] data;
    private int[] histogramRgb; // Pour stocker l'histogramme 3D RGB
    private int[] histogramHsv; // Pour stocker l'histogramme 2D Teinte/Saturation
    private String type; // Type de l'image

    public Image(final String name, final byte[] data, final String type) {
        this.id = ++count;
        this.name = name;
        this.data = data;
        this.type = type;
        this.calculateHistograms(); // Calculer les histogrammes lors de la création de l'objet
    }

    // Méthodes pour calculer les histogrammes
    private void calculateHistograms() {
        if (this.data != null) {
            this.histogramRgb = this.hist_3D(this.data);
            this.histogramHsv = this.histo(this.data);
        }
    }

    // Ajoutez les getters et setters pour les nouveaux attributs
    public int[] getHistogramRgb() {
        return histogramRgb;
    }

    public void setHistogramRgb(int[] histogramRgb) {
        this.histogramRgb = histogramRgb;
    }

    public int[] getHistogramHsv() {
        return histogramHsv;
    }

    public void setHistogramHsv(int[] histogramHsv) {
        this.histogramHsv = histogramHsv;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public byte[] getData() {
        return data;
    }

    public int[] hist_3D(byte[] data) {
        ByteArrayInputStream bis = new ByteArrayInputStream(data);
        BufferedImage buffer;
        try {
            buffer = ImageIO.read(bis);
            Planar<GrayU8> image = ConvertBufferedImage.convertFromPlanar(buffer, null, true, GrayU8.class);

            // Calculating the histogram
            int[][][] histogram = new int[6][6][6];
            float[] color = new float[3];

            for (int j = 0; j < image.getHeight(); j++) {
                for (int i = 0; i < image.getWidth(); i++) {
                    color[0] = image.getBand(0).get(i, j);
                    color[1] = image.getBand(1).get(i, j);
                    color[2] = image.getBand(2).get(i, j);

                    int r = (int) color[0] / 50;
                    int g = (int) color[1] / 50;
                    int b = (int) color[2] / 50;

                    histogram[r][g][b]++;
                }
            }

            int[] array = new int[216];
            int index = 0;
            for (int r = 0; r < 6; r++) {
                for (int g = 0; g < 6; g++) {
                    for (int b = 0; b < 6; b++) {
                        array[index++] = histogram[r][g][b];
                    }
                }
            }

            return array;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public int[] histo(byte[] data) {
        ByteArrayInputStream bis = new ByteArrayInputStream(data);
        BufferedImage buffer;
        try {
            buffer = ImageIO.read(bis);
            Planar<GrayU8> image = ConvertBufferedImage.convertFromPlanar(buffer, null, true, GrayU8.class);

            // Calculating the histogram
            int[][] histogram = new int[6][101];
            float[] color = new float[3];
            float[] hsv = new float[3];

            for (int j = 0; j < image.getHeight(); j++) {
                for (int i = 0; i < image.getWidth(); i++) {
                    color[0] = image.getBand(0).get(i, j);
                    color[1] = image.getBand(1).get(i, j);
                    color[2] = image.getBand(2).get(i, j);

                    ColorHsv.rgbToHsv(color[0], color[1], color[2], hsv);

                    // Determine which hue range the pixel falls into
                    int hueRange = (int) (Math.toDegrees(hsv[0]) / 60);
                    if (hueRange == 6) {
                        hueRange = 5; // to handle the case where hue is 360
                    }

                    histogram[hueRange][(int) (hsv[1] * 100)]++;
                }
            }

            int[] array = new int[6 * 101];
            int index = 0;
            for (int i = 0; i < 6; i++) {
                for (int j = 0; j < 101; j++) {
                    array[index++] = histogram[i][j];
                }
            }

            return array;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }



}