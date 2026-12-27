package org.markscitygen.lib.common;

public record BoundingBox2(double minX, double minY, double maxX, double maxY) {
    public BoundingBox2(Vec2 min, Vec2 max) {
        this(min.x, min.y, max.x, max.y);
    }

    public Vec2 min() {
        return new Vec2(minX, minY);
    }

    public Vec2 max() {
        return new Vec2(maxX, maxY);
    }

    public Vec2 size() {
        return new Vec2(maxX - minX, maxY - minY);
    }

    public static BoundingBox2 empty() {
        return new BoundingBox2(
                Double.POSITIVE_INFINITY,
                Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                Double.NEGATIVE_INFINITY);
    }

    public static BoundingBox2 infinite() {
        return new BoundingBox2(
                Double.NEGATIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                Double.POSITIVE_INFINITY,
                Double.POSITIVE_INFINITY);
    }

    public BoundingBox2 union(BoundingBox2 other) {
        return new BoundingBox2(
                Math.min(this.minX, other.minX),
                Math.min(this.minY, other.minY),
                Math.max(this.maxX, other.maxX),
                Math.max(this.maxY, other.maxY));
    }

    public BoundingBox2 intersection(BoundingBox2 other) {
        return new BoundingBox2(
                Math.max(this.minX, other.minX),
                Math.max(this.minY, other.minY),
                Math.min(this.maxX, other.maxX),
                Math.min(this.maxY, other.maxY));
    }
}
