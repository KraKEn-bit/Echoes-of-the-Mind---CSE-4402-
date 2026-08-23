package com.echoesofthemind.assets;

import com.echoesofthemind.GameConstants;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Minimal Wavefront MTL loader — {@code newmtl}, {@code Kd}, and {@code map_Kd}.
 */
public final class MtlLoader {

    private MtlLoader() {
    }

    public static Map<String, PhongMaterial> load(Path mtlFile, Color fallbackDiffuse) throws IOException {
        Map<String, PhongMaterial> materials = new HashMap<>();
        Path mtlDir = mtlFile.getParent() != null ? mtlFile.getParent() : Path.of(".");

        String currentName = null;
        double[] kd = {0.8, 0.8, 0.8};
        String diffuseMap = null;

        try (BufferedReader reader = Files.newBufferedReader(mtlFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("newmtl ")) {
                    if (currentName != null) {
                        materials.put(currentName, buildMaterial(mtlDir, kd, diffuseMap, fallbackDiffuse));
                    }
                    currentName = line.substring(7).trim();
                    kd = new double[] {0.8, 0.8, 0.8};
                    diffuseMap = null;
                } else if (line.startsWith("Kd ")) {
                    String[] t = line.substring(3).trim().split("\\s+");
                    kd[0] = Double.parseDouble(t[0]);
                    kd[1] = Double.parseDouble(t[1]);
                    kd[2] = Double.parseDouble(t[2]);
                } else if (line.startsWith("map_Kd ")) {
                    diffuseMap = line.substring(7).trim();
                }
            }
        }

        if (currentName != null) {
            materials.put(currentName, buildMaterial(mtlDir, kd, diffuseMap, fallbackDiffuse));
        }
        return materials;
    }

    /** Returns the first resolvable diffuse texture referenced by a companion MTL, if any. */
    public static Image loadFirstDiffuseTexture(Path objFile, Color fallbackDiffuse) {
        Path objDir = objFile.getParent() != null ? objFile.getParent() : Path.of(".");
        String mtllib = null;
        try (BufferedReader reader = Files.newBufferedReader(objFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("mtllib ")) {
                    mtllib = line.substring(7).trim();
                    break;
                }
            }
        } catch (IOException e) {
            return null;
        }
        if (mtllib == null || mtllib.isBlank()) {
            return null;
        }
        Path mtlPath = objDir.resolve(mtllib);
        if (!Files.isRegularFile(mtlPath)) {
            return null;
        }
        try {
            for (PhongMaterial material : load(mtlPath, fallbackDiffuse).values()) {
                Image map = material.getDiffuseMap();
                if (map != null && !map.isError()) {
                    return map;
                }
            }
        } catch (IOException ignored) {
            return null;
        }
        return null;
    }

    private static PhongMaterial buildMaterial(
            Path mtlDir,
            double[] kd,
            String diffuseMap,
            Color fallbackDiffuse) {
        PhongMaterial material = new PhongMaterial();
        material.setSpecularColor(Color.color(
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR,
                GameConstants.MATERIAL_SPECULAR));
        material.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);

        Path texturePath = resolveTexturePath(mtlDir, diffuseMap);
        if (texturePath != null) {
            Image image = new Image(texturePath.toUri().toString(), false);
            if (!image.isError()) {
                material.setDiffuseMap(image);
                double level = GameConstants.TEXTURE_DIFFUSE_LEVEL;
                material.setDiffuseColor(Color.color(level, level, level));
                return material;
            }
            System.err.println("Failed to load texture image: " + texturePath);
        }

        Color diffuse = kd != null
                ? Color.color(
                        clamp(kd[0] * GameConstants.TEXTURE_DIFFUSE_LEVEL),
                        clamp(kd[1] * GameConstants.TEXTURE_DIFFUSE_LEVEL),
                        clamp(kd[2] * GameConstants.TEXTURE_DIFFUSE_LEVEL))
                : fallbackDiffuse;
        material.setDiffuseColor(diffuse);
        return material;
    }

    private static Path resolveTexturePath(Path mtlDir, String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return null;
        }
        if (rawPath.length() > 1 && rawPath.charAt(1) == ':') {
            String fileName = Path.of(rawPath.replace('\\', '/')).getFileName().toString();
            Path byFileName = mtlDir.resolve("textures").resolve(fileName);
            if (Files.isRegularFile(byFileName)) {
                return byFileName;
            }
            return null;
        }

        Path direct = mtlDir.resolve(rawPath.replace('\\', '/'));
        if (Files.isRegularFile(direct)) {
            return direct;
        }

        String fileName = Path.of(rawPath.replace('\\', '/')).getFileName().toString();
        Path byFileName = mtlDir.resolve("textures").resolve(fileName);
        if (Files.isRegularFile(byFileName)) {
            return byFileName;
        }
        return null;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
