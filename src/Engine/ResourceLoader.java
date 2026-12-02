package Engine;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;

// finds game files (images, map files, sounds) by their path, e.g. "Resources/Cat.png"
// looks inside the jar first, then on disk, which is where they are when running from the IDE (working directory = project folder)
public class ResourceLoader {
    public static URL find(String path) {
        URL url = ResourceLoader.class.getClassLoader().getResource(path);
        if (url != null) {
            return url;
        }
        File file = new File(path);
        try {
            return file.exists() ? file.toURI().toURL() : null;
        } catch (MalformedURLException e) {
            return null;
        }
    }

    private ResourceLoader() { }
}
