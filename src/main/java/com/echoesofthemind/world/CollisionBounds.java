package com.echoesofthemind.world;

public final class CollisionBounds {

    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    public CollisionBounds(double centerX, double centerZ, double halfWidth, double halfDepth) {
        this.minX = centerX - halfWidth;
        this.maxX = centerX + halfWidth;
        this.minZ = centerZ - halfDepth;
        this.maxZ = centerZ + halfDepth;
    }

    public boolean overlapsCircle(double x, double z, double radius) {
        double closestX = Math.max(minX, Math.min(maxX, x));
        double closestZ = Math.max(minZ, Math.min(maxZ, z));
        double dx = x - closestX;
        double dz = z - closestZ;
        return (dx * dx + dz * dz) < (radius * radius);
    }
}
