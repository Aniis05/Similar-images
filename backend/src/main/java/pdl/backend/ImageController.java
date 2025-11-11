package pdl.backend;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.web.bind.annotation.PutMapping;

import java.nio.file.Paths;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;

@RestController
public class ImageController {

    @Autowired
    private ObjectMapper mapper;

    private final ImageDao imageDao;
    private final ImagesDataBase imagesDataBase;

    @Autowired
    public ImageController(ImageDao imageDao, ImagesDataBase imagesDataBase) {
        this.imageDao = imageDao;
        this.imagesDataBase = imagesDataBase;
    }



private static final String IMAGES_DIRECTORY = "./src/main/resources/static/images/";

@RequestMapping(value = "/images/{imageName:.+}", method = RequestMethod.GET, produces = MediaType.IMAGE_JPEG_VALUE)
public ResponseEntity<?> getImageFromFileSystem(@PathVariable("imageName") String imageName) {
    try {
        Path imagePath = Paths.get(IMAGES_DIRECTORY, imageName);
        if (!Files.exists(imagePath) || !Files.isRegularFile(imagePath)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Image not found");
        }
        byte[] image = Files.readAllBytes(imagePath);
        ByteArrayResource resource = new ByteArrayResource(image);
        return ResponseEntity
                .ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(resource);
    } catch (IOException e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Internal Server Error");
    }
}


   
  
@RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
public ResponseEntity<?> deleteImage(@PathVariable("id") long id) {
    Optional<Image> image = imageDao.retrieve(id);

    if (image.isPresent()) {
        // Supprimer l'image de la base de données
        imageDao.deleteImage(id);
        
        // Supprimer le fichier correspondant du dossier d'images
        try {
            Path imagePath = Paths.get(IMAGES_DIRECTORY, image.get().getName());
            Files.deleteIfExists(imagePath);
        } catch (IOException e) {
            e.printStackTrace();
            return new ResponseEntity<>("Failed to delete image file from server", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        return new ResponseEntity<>("Image id=" + id + " deleted.", HttpStatus.OK);
    }
    return new ResponseEntity<>("Image id=" + id + " not found.", HttpStatus.NOT_FOUND);
}



@RequestMapping(value = "/images", method = RequestMethod.POST)
public ResponseEntity<?> addImage(@RequestParam("file") MultipartFile file) {
    try {
        // Obtenir le type de contenu du fichier
        String contentType = file.getContentType();
        if (contentType == null) {
            return new ResponseEntity<>("Le type de fichier est indéterminé", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        
        // Vérifiez si le type de contenu est supporté (JPEG ou PNG)
        if (!(contentType.equals(MediaType.IMAGE_JPEG_VALUE) || contentType.equals(MediaType.IMAGE_PNG_VALUE))) {
            return new ResponseEntity<>("415 Unsupported Media Type: Seulement les formats JPEG et PNG sont supportés.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        
        Image newImage = new Image(file.getOriginalFilename(), file.getBytes(), contentType);
        
        // Sauvegarde du fichier dans le dossier spécifié
        Path imagePath = Paths.get(IMAGES_DIRECTORY, file.getOriginalFilename());
        Files.write(imagePath, file.getBytes());
        
        // Insertion de l'image dans la base de données
        imageDao.create(newImage);
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body("201 Created: L'image a été ajoutée avec succès avec l'ID " + newImage.getId());
    } catch (IOException e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Erreur lors de la lecture du fichier image.");
    }
}



    @RequestMapping(value = "/images", method = RequestMethod.GET, produces = "application/json")
    @ResponseBody
    public ResponseEntity<?> getImageList() {
        List<Image> images = imageDao.retrieveAll();
        ArrayNode nodes = mapper.createArrayNode();
        for (Image image : images) {
            ObjectNode objectNode = mapper.createObjectNode();
            objectNode.put("id", image.getId());
            objectNode.put("name", image.getName());
            objectNode.put("type", image.getType());
            try {
                objectNode.put("size", getImageSizeDescription(image));
            } catch (Exception e) {
                objectNode.put("size", "Error determining size");
            }
            nodes.add(objectNode);
        }
        return ResponseEntity.ok(nodes);
    }

    private String getImageSizeDescription(Image image) {
        try {
            ByteArrayInputStream bais = new ByteArrayInputStream(image.getData());
            BufferedImage bufferedImage = ImageIO.read(bais);

            if (bufferedImage != null) {
                return bufferedImage.getWidth() + "*" + bufferedImage.getHeight();
            } else {
                return "Unknown size";
            }
        } catch (IOException e) {
            e.printStackTrace();
            return "Error determining size";
        }
    }
    @GetMapping("/images/{id}/similar")
    public ResponseEntity<?> findSimilarImages(
            @PathVariable("id") long id,
            @RequestParam("number") int number) {
        
        Optional<Image> referenceImage = imageDao.retrieve(id);
        
        if (!referenceImage.isPresent()) {
            return new ResponseEntity<>("404 Not Found: No image exists with ID " + id + ".", HttpStatus.NOT_FOUND);
        }
        
        List<Image> similarImages = imageDao.findSimilarImages(referenceImage.get(), number);
        ArrayNode resultArray = mapper.createArrayNode();
        
        for (Image image : similarImages) {
            ObjectNode imageNode = mapper.createObjectNode();
            imageNode.put("id", image.getId());
            imageNode.put("name", image.getName());
            imageNode.put("type", image.getType());
            resultArray.add(imageNode);
        }
        
        return new ResponseEntity<>(resultArray, HttpStatus.OK);
    }
    
}








/*
    @GetMapping("/images/{id}/similar")
    public ResponseEntity<?> findSimilarImages(
            @PathVariable("id") long id,
            @RequestParam("number") int number,
            @RequestParam("descriptor") String descriptor) {
        
        Optional<Image> referenceImage = imageDao.retrieve(id);
        
        if (!referenceImage.isPresent()) {
            return new ResponseEntity<>("404 Not Found: Aucune image existante avec l'indice " + id + ".", HttpStatus.NOT_FOUND);
        }
        
        try {
            // Supposons que vous ayez une méthode qui prend une image et retourne une liste d'images similaires.
            List<Image> similarImages = imageDao.findSimilar(referenceImage.get(), number, descriptor);
            ArrayNode resultArray = mapper.createArrayNode();
            
            for (Image image : similarImages) {
                ObjectNode imageNode = mapper.createObjectNode();
                imageNode.put("id", image.getId());
                imageNode.put("name", image.getName());
                imageNode.put("type", image.getType());
                resultArray.add(imageNode);
            }
            
            return new ResponseEntity<>(resultArray.toString(), HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>("400 Bad Request: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new ResponseEntity<>("500 Internal Server Error: Erreur interne du serveur.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}

*/