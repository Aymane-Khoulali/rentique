package ma.uir.awd.web.servlet;

import java.net.MalformedURLException;
import java.util.Locale;
import java.util.Map;
import javax.servlet.ServletContext;
import ma.uir.awd.entity.Vehicle;

public final class VehiclePhotos {
    private static final String DIRECTORY = "/assets/images/";
    private static final Map<String, String> MODEL_IMAGES = Map.of(
            "fiat500", "fiat-500.jpg",
            "daciaduster", "dacia-duster.jpg",
            "toyotacorolla", "toyota-corolla.jpg",
            "renaultclio", "renault-clio.jpg",
            "hyundaitucson", "hyundai-tucson.jpg",
            "mercedesbenzeclass", "mercedes-e-class.jpg",
            "mercedeseclass", "mercedes-e-class.jpg",
            "renaultzoe", "renault-zoe.jpg"
    );

    private VehiclePhotos() {
    }

    public record Photo(String path, boolean illustrative) {
    }

    static Photo resolve(ServletContext context, Vehicle vehicle) {
        String custom = vehicle.getPhotoPath();
        if (isImage(context, custom)) {
            return new Photo(custom, false);
        }

        String key = (vehicle.getBrand() + vehicle.getModel()).toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
        String file = MODEL_IMAGES.get(key);
        String path = file == null ? null : DIRECTORY + "vehicles/" + file;
        return new Photo(isImage(context, path) ? path : null, true);
    }

    private static boolean isImage(ServletContext context, String path) {
        if (path == null || !path.startsWith(DIRECTORY)
                || path.contains("..") || path.contains("\\")
                || !path.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png|webp)$")) {
            return false;
        }
        try {
            return context.getResource(path) != null;
        } catch (MalformedURLException e) {
            return false;
        }
    }
}
