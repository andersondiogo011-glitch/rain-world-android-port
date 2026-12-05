import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

class BakeRoom {
    static BufferedImage read(ZipFile zip, String path) throws Exception {
        try (var input = zip.getInputStream(zip.getEntry(path))) {
            return ImageIO.read(input);
        }
    }

    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[1]);
        Files.createDirectories(output);
        try (var zip = new ZipFile(args[0])) {
            var palette = read(zip, "mods/watcher/palettes/palette69.png");
            for (int i = 1; i <= Integer.parseInt(args[3]); i++) {
                var image = read(zip, "mods/watcher/world/wora-rooms/" + args[2] + "_" + i + ".png");
                var scene = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
                for (int y = 0; y < scene.getHeight(); y++) {
                    for (int x = 0; x < scene.getWidth(); x++) {
                        int data = image.getRGB(x, y) & 0xffffff;
                        int red = data >>> 16;
                        boolean lit = red > 90;
                        int index = Math.max(0, red - (lit ? 91 : 1));
                        int band = Math.min(2, index / 30) + (lit ? 3 : 0);
                        int color = data == 0xffffff ? palette.getRGB(0, 8)
                                : palette.getRGB(index % 30, 15 - band);
                        scene.setRGB(x, y, color);
                    }
                }
                ImageIO.write(scene, "PNG", output.resolve(args[2] + "-camera" + i + ".png").toFile());
            }
        }
    }
}
