package id.incursion;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Skin hanya dipakai di cinematic; skin akun tidak pernah diubah. */
public final class Skins {
    public record Skin(Identifier texture, boolean slim) {}

    public static Skin mc, girl;

    public static void reload() {
        mc = load("skin_mc");
        girl = load("skin_girl");
    }

    public static boolean valid(Path p) {
        try {
            BufferedImage img = ImageIO.read(p.toFile());
            return img != null && img.getWidth() == 64 && img.getHeight() == 64;
        } catch (IOException e) { return false; }
    }

    private static Skin load(String name) {
        Path custom = Cfg.dir.resolve(name + ".png");
        if (Files.exists(custom) && valid(custom)) {
            try (InputStream in = Files.newInputStream(custom)) {
                Identifier id = Identifier.fromNamespaceAndPath("incursion", "custom/" + name);
                NativeImage img = NativeImage.read(in);
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> name, img));
                return new Skin(id, slim(ImageIO.read(custom.toFile())));
            } catch (IOException e) { e.printStackTrace(); }
        }
        String path = "textures/" + name + ".png";
        boolean slim = false;
        try (InputStream in = Skins.class.getResourceAsStream("/assets/incursion/" + path)) {
            slim = slim(ImageIO.read(in));
        } catch (IOException e) { e.printStackTrace(); }
        return new Skin(Identifier.fromNamespaceAndPath("incursion", path), slim);
    }

    private static boolean slim(BufferedImage img) { return (img.getRGB(54, 20) >>> 24) == 0; }
}
