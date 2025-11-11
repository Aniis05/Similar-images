package pdl.backend;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {
    
    @Bean
    public ImagesDataBase imagesDataBase() {
        return new ImagesDataBase();
    }
}
