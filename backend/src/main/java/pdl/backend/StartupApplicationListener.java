package pdl.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

@Component
public class StartupApplicationListener {

    @Autowired
    private ImageDao imageDao;

    private static final List<String> SUPPORTED_IMAGE_FORMATS = Arrays.asList("jpg", "jpeg", "png");

    @EventListener(ApplicationReadyEvent.class)
    public void loadImagesOnStartup() {
        try {
            // Chargement de la resource
            Resource resource = new ClassPathResource("static/images");
            File[] files = resource.getFile().listFiles();
            if (files == null) {
                throw new RuntimeException("Le dossier des images n'existe pas ou est inaccessible.");
            }
            // Filtre pour exclure des sous-dossiers et vérifier le format des fichiers
            Arrays.stream(files)
                    .filter(file -> !file.isDirectory())
                    .filter(file -> isSupportedImageFormat(file.getName()))
                    .forEach(file -> {
                        try {
                            String fileName = file.getName();
                            byte[] fileContent = Files.readAllBytes(file.toPath());
                            // Utilisation du constructeur prenant le nom, les données et le type de fichier
                            Image image = new Image(fileName, fileContent, determineImageType(fileName));
                            imageDao.create(image);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    });
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger le dossier des images", e);
        }
    }

    private boolean isSupportedImageFormat(String fileName) {
        String fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return SUPPORTED_IMAGE_FORMATS.contains(fileExtension);
    }

    // Méthode pour déterminer le type de fichier image en fonction de son extension
    private String determineImageType(String fileName) {
        String fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        if (fileExtension.equals("jpg") || fileExtension.equals("jpeg")) {
            return "image/jpeg";
        } else if (fileExtension.equals("png")) {
            return "image/png";
        }
        return "image/jpeg"; // Valeur par défaut
    }
}
