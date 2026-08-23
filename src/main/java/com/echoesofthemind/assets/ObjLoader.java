package com.echoesofthemind.assets;

import com.echoesofthemind.GameConstants;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Wavefront OBJ geometry loader (v / vt / f). Optional diffuse texture from a
 * companion .mtl is applied as a single material on the whole mesh.
 *
 * Geometry is re-centered: X/Z straddle 0, Y starts at 0 (feet on floor).
 */
public final class ObjLoader {

    private ObjLoader() {
    }

    public static final class LoadedMesh {
        public final Node root;
        public final double width;
        public final double height;
        public final double depth;
        public final boolean textured;

        LoadedMesh(Node root, double width, double height, double depth, boolean textured) {
            this.root = root;
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.textured = textured;
        }
    }

    public static LoadedMesh load(Path objFile) throws IOException {
        return load(objFile, Color.web("#888888"));
    }

    public static LoadedMesh load(Path objFile, Color fallbackDiffuse) throws IOException {
        return load(objFile, fallbackDiffuse, null, null, GameConstants.MAX_OBJ_FACES);
    }

    /**
     * Loads geometry optionally clipped in the OBJ's native Z axis before re-centering.
     * Useful when one .obj file contains multiple props (e.g. two wall cabinets).
     */
    public static LoadedMesh load(
            Path objFile,
            Color fallbackDiffuse,
            Double minNativeZ,
            Double maxNativeZ) throws IOException {
        return load(objFile, fallbackDiffuse, minNativeZ, maxNativeZ, GameConstants.MAX_OBJ_FACES);
    }

    public static LoadedMesh load(
            Path objFile,
            Color fallbackDiffuse,
            Double minNativeZ,
            Double maxNativeZ,
            int maxFaces) throws IOException {
        return load(objFile, fallbackDiffuse, minNativeZ, maxNativeZ, maxFaces, false);
    }

    /** When {@code skipTextures} is true, companion .mtl / map_Kd images are ignored entirely. */
    public static LoadedMesh load(
            Path objFile,
            Color fallbackDiffuse,
            Double minNativeZ,
            Double maxNativeZ,
            int maxFaces,
            boolean skipTextures) throws IOException {
        List<double[]> vertices = new ArrayList<>();
        List<double[]> texCoords = new ArrayList<>();
        List<int[]> faceVertexIndices = new ArrayList<>();
        List<int[]> faceTexIndices = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(objFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("v ")) {
                    String[] t = line.substring(2).trim().split("\\s+");
                    vertices.add(new double[] {
                            Double.parseDouble(t[0]),
                            Double.parseDouble(t[1]),
                            Double.parseDouble(t[2])
                    });
                } else if (line.startsWith("vt ")) {
                    String[] t = line.substring(3).trim().split("\\s+");
                    texCoords.add(new double[] {
                            Double.parseDouble(t[0]),
                            t.length > 1 ? Double.parseDouble(t[1]) : 0.0
                    });
                } else if (line.startsWith("f ")) {
                    String[] t = line.substring(2).trim().split("\\s+");
                    int[] vIdx = new int[t.length];
                    int[] vtIdx = new int[t.length];
                    for (int i = 0; i < t.length; i++) {
                        String[] parts = t[i].split("/");
                        vIdx[i] = Integer.parseInt(parts[0]) - 1;
                        vtIdx[i] = (parts.length > 1 && !parts[1].isEmpty())
                                ? Integer.parseInt(parts[1]) - 1
                                : -1;
                    }
                    for (int i = 1; i + 1 < t.length; i++) {
                        if (!vertexInNativeZBounds(vertices, vIdx[0], minNativeZ, maxNativeZ)
                                || !vertexInNativeZBounds(vertices, vIdx[i], minNativeZ, maxNativeZ)
                                || !vertexInNativeZBounds(vertices, vIdx[i + 1], minNativeZ, maxNativeZ)) {
                            continue;
                        }
                        faceVertexIndices.add(new int[] { vIdx[0], vIdx[i], vIdx[i + 1] });
                        faceTexIndices.add(new int[] { vtIdx[0], vtIdx[i], vtIdx[i + 1] });
                    }
                }
            }
        }

        if (vertices.isEmpty() || faceVertexIndices.isEmpty()) {
            throw new IOException("No geometry found in " + objFile);
        }
        if (faceVertexIndices.size() > maxFaces) {
            throw new IOException(
                    faceVertexIndices.size() + " faces exceeds limit of "
                            + maxFaces + " in " + objFile.getFileName());
        }

        return buildMesh(
                objFile, fallbackDiffuse, vertices, texCoords, faceVertexIndices, faceTexIndices, skipTextures);
    }

    private static boolean vertexInNativeZBounds(
            List<double[]> vertices,
            int index,
            Double minNativeZ,
            Double maxNativeZ) {
        double z = vertices.get(index)[2];
        if (minNativeZ != null && z < minNativeZ) {
            return false;
        }
        if (maxNativeZ != null && z > maxNativeZ) {
            return false;
        }
        return true;
    }

    private static LoadedMesh buildMesh(
            Path objFile,
            Color fallbackDiffuse,
            List<double[]> vertices,
            List<double[]> texCoords,
            List<int[]> faceVertexIndices,
            List<int[]> faceTexIndices,
            boolean skipTextures) throws IOException {
        boolean[] used = new boolean[vertices.size()];
        for (int[] vi : faceVertexIndices) {
            for (int index : vi) {
                used[index] = true;
            }
        }

        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < vertices.size(); i++) {
            if (!used[i]) {
                continue;
            }
            double[] v = vertices.get(i);
            minX = Math.min(minX, v[0]);
            maxX = Math.max(maxX, v[0]);
            minY = Math.min(minY, v[1]);
            maxY = Math.max(maxY, v[1]);
            minZ = Math.min(minZ, v[2]);
            maxZ = Math.max(maxZ, v[2]);
        }
        double centerX = (minX + maxX) / 2.0;
        double centerZ = (minZ + maxZ) / 2.0;
        double baseY = minY;
        double height = maxY - minY;
        double width = maxX - minX;
        double depth = maxZ - minZ;

        TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_TEXCOORD);

        float[] points = new float[vertices.size() * 3];
        for (int i = 0; i < vertices.size(); i++) {
            double[] v = vertices.get(i);
            points[i * 3] = (float) (v[0] - centerX);
            points[i * 3 + 1] = (float) (v[1] - baseY);
            points[i * 3 + 2] = (float) (v[2] - centerZ);
        }
        mesh.getPoints().addAll(points);

        if (texCoords.isEmpty()) {
            mesh.getTexCoords().addAll(0f, 0f);
        } else {
            float[] uvs = new float[texCoords.size() * 2];
            for (int i = 0; i < texCoords.size(); i++) {
                double[] uv = texCoords.get(i);
                uvs[i * 2] = (float) uv[0];
                uvs[i * 2 + 1] = (float) (1.0 - uv[1]);
            }
            mesh.getTexCoords().addAll(uvs);
        }

        int[] faces = new int[faceVertexIndices.size() * 6];
        for (int i = 0; i < faceVertexIndices.size(); i++) {
            int[] vi = faceVertexIndices.get(i);
            int[] ti = faceTexIndices.get(i);
            for (int j = 0; j < 3; j++) {
                faces[i * 6 + j * 2] = vi[j];
                faces[i * 6 + j * 2 + 1] = texCoords.isEmpty() ? 0 : Math.max(ti[j], 0);
            }
        }
        mesh.getFaces().addAll(faces);

        MeshView view = new MeshView(mesh);
        view.setCullFace(CullFace.NONE);

        Image diffuse = skipTextures ? null : MtlLoader.loadFirstDiffuseTexture(objFile, fallbackDiffuse);
        if (diffuse != null) {
            PhongMaterial textured = new PhongMaterial();
            textured.setDiffuseMap(diffuse);
            double level = GameConstants.TEXTURE_DIFFUSE_LEVEL;
            textured.setDiffuseColor(Color.color(level, level, level));
            textured.setSpecularColor(Color.color(
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR,
                    GameConstants.MATERIAL_SPECULAR));
            textured.setSpecularPower(GameConstants.MATERIAL_SPECULAR_POWER);
            view.setMaterial(textured);
            return new LoadedMesh(view, width, height, depth, true);
        }

        return new LoadedMesh(view, width, height, depth, false);
    }
}
