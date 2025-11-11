package pdl.backend;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public class ImagesDataBase implements InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void afterPropertiesSet() throws Exception {
        ensureTableExists();
    }

    private void ensureTableExists() {
        String sql = "CREATE TABLE IF NOT EXISTS images (" +
                     "id BIGINT PRIMARY KEY, " +
                     "name VARCHAR(255), " +
                     "histogram_rgb TEXT, " +
                     "histogram_hsv TEXT)";
        jdbcTemplate.execute(sql);
    }

    public void insertOrUpdate(Image img) {
        String sql = "INSERT INTO images (id, name, histogram_rgb, histogram_hsv) VALUES (?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, histogram_rgb = EXCLUDED.histogram_rgb, histogram_hsv = EXCLUDED.histogram_hsv";
        String histogramRgbSerialized = Arrays.toString(img.getHistogramRgb());
        String histogramHsvSerialized = Arrays.toString(img.getHistogramHsv());
        jdbcTemplate.update(sql, img.getId(), img.getName(), histogramRgbSerialized, histogramHsvSerialized);
    }

    public void deleteImage(long id) {
        String sql = "DELETE FROM images WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }
    @SuppressWarnings("deprecation")
    public Optional<Image> findImageById(long id) {
        try {
            String sql = "SELECT id, name FROM images WHERE id = ?";
            
            Image  image = jdbcTemplate.queryForObject(sql, new Object[]{id}, (rs, rowNum) -> {
                Image img = new Image(rs.getString("name"), null, null); 
                img.setId(rs.getLong("id"));
                return img;
            });
            return Optional.ofNullable(image);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Image> findAllImages() {
        String sql = "SELECT id, name FROM images";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Image img = new Image(rs.getString("name"), null, null); // Ici, null est passé pour les données
            img.setId(rs.getLong("id"));
            return img;
        });
    }

    /*  
    public List<Long> findSimilarImages(long targetImageId, int limit) {
        String sql = "SELECT other.id, " +
                     "       MY_SIMILARITY_FUNCTION(target.histogram_hsv, other.histogram_hsv) AS similarity " +
                     "FROM images AS other " +
                     "CROSS JOIN (SELECT histogram_hsv FROM images WHERE id = ?) AS target " +
                     "WHERE other.id <> ? " +
                     "ORDER BY similarity DESC " +
                     "LIMIT ?";
        return jdbcTemplate.queryForList(sql, Long.class, targetImageId, targetImageId, limit);
    }
    */
}