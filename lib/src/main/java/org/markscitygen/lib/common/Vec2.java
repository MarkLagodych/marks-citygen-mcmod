package org.markscitygen.lib.common;

public final class Vec2 {
    /// Vectors shorter than this length are considered to be zero-length.
    public static double LENGTH_EPSILON = 1e-10; // chosen intuitively

    /// Radians. Vectors with an angle difference smaller than this are considered to be aligned.
    public static double ANGLE_EPSILON = 1e-10; // chosen intuitively

    /// Same as {@link #ANGLE_EPSILON}, but in sine space.
    public static double ANGLE_SIN_EPSILON = Math.sin(ANGLE_EPSILON); // ≈ ANGLE_EPSILON in practice

    public double x;
    public double y;

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Vec2)) return false;

        Vec2 other = (Vec2) obj;
        return Double.doubleToLongBits(this.x) == Double.doubleToLongBits(other.x)
                && Double.doubleToLongBits(this.y) == Double.doubleToLongBits(other.y);
    }

    @Override
    public int hashCode() {
        return Double.hashCode(x) * 31 + Double.hashCode(y);
    }

    @Override
    public String toString() {
        return String.format("[%.3f, %.3f]", x, y);
    }

    public Vec2(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public Vec2(Vec2 other) {
        this.x = other.x;
        this.y = other.y;
    }

    public Vec2() {
        this.x = 0;
        this.y = 0;
    }

    /// @param angle Polar angle in radians (no restriction on range)
    /// @return A unit vector with the given polar angle
    public static Vec2 fromPolarUnit(double angle) {
        return new Vec2(Math.cos(angle), Math.sin(angle));
    }

    /// @param angle Polar angle in radians (no restriction on range)
    /// @param length Non-negative length
    public static Vec2 fromPolar(double angle, double length) {
        if (length < 0) throw new IllegalArgumentException("Length must be >=0");
        return new Vec2(Math.cos(angle) * length, Math.sin(angle) * length);
    }

    public static Vec2 sum(Vec2 a, Vec2 b) {
        return new Vec2(a.x + b.x, a.y + b.y);
    }

    public static Vec2 sum(Vec2 a, double bk, Vec2 b) {
        return new Vec2(a.x + bk * b.x, a.y + bk * b.y);
    }

    public static Vec2 sum(double ak, Vec2 a, double bk, Vec2 b) {
        return new Vec2(ak * a.x + bk * b.x, ak * a.y + bk * b.y);
    }

    public static Vec2 sum(Vec2 a, double bk, Vec2 b, double ck, Vec2 c) {
        return new Vec2(a.x + bk * b.x + ck * c.x, a.y + bk * b.y + ck * c.y);
    }

    public static Vec2 sum(double ak, Vec2 a, double bk, Vec2 b, double ck, Vec2 c) {
        return new Vec2(ak * a.x + bk * b.x + ck * c.x, ak * a.y + bk * b.y + ck * c.y);
    }

    public static Vec2 sum(Vec2 a, double bk, Vec2 b, double ck, Vec2 c, double dk, Vec2 d) {
        return new Vec2(a.x + bk * b.x + ck * c.x + dk * d.x, a.y + bk * b.y + ck * c.y + dk * d.y);
    }

    public static Vec2 sum(
            double ak, Vec2 a, double bk, Vec2 b, double ck, Vec2 c, double dk, Vec2 d) {
        return new Vec2(
                ak * a.x + bk * b.x + ck * c.x + dk * d.x,
                ak * a.y + bk * b.y + ck * c.y + dk * d.y);
    }

    public static Vec2 sum(
            Vec2 a, double bk, Vec2 b, double ck, Vec2 c, double dk, Vec2 d, double ek, Vec2 e) {
        return new Vec2(
                a.x + bk * b.x + ck * c.x + dk * d.x + ek * e.x,
                a.y + bk * b.y + ck * c.y + dk * d.y + ek * e.y);
    }

    public static Vec2 sum(
            double ak,
            Vec2 a,
            double bk,
            Vec2 b,
            double ck,
            Vec2 c,
            double dk,
            Vec2 d,
            double ek,
            Vec2 e) {
        return new Vec2(
                ak * a.x + bk * b.x + ck * c.x + dk * d.x + ek * e.x,
                ak * a.y + bk * b.y + ck * c.y + dk * d.y + ek * e.y);
    }

    public static Vec2 sum(
            Vec2 a,
            double bk,
            Vec2 b,
            double ck,
            Vec2 c,
            double dk,
            Vec2 d,
            double ek,
            Vec2 e,
            double fk,
            Vec2 f) {
        return new Vec2(
                a.x + bk * b.x + ck * c.x + dk * d.x + ek * e.x + fk * f.x,
                a.y + bk * b.y + ck * c.y + dk * d.y + ek * e.y + fk * f.y);
    }

    public static Vec2 sum(
            double ak,
            Vec2 a,
            double bk,
            Vec2 b,
            double ck,
            Vec2 c,
            double dk,
            Vec2 d,
            double ek,
            Vec2 e,
            double fk,
            Vec2 f) {
        return new Vec2(
                ak * a.x + bk * b.x + ck * c.x + dk * d.x + ek * e.x + fk * f.x,
                ak * a.y + bk * b.y + ck * c.y + dk * d.y + ek * e.y + fk * f.y);
    }

    public static Vec2 sum(double[] coeffs, Vec2[] vectors) {
        if (coeffs.length != vectors.length) {
            throw new IllegalArgumentException(
                    "Coefficients and vectors must have the same length");
        }

        double x = 0;
        double y = 0;
        for (int i = 0; i < coeffs.length; i++) {
            x += coeffs[i] * vectors[i].x;
            y += coeffs[i] * vectors[i].y;
        }
        return new Vec2(x, y);
    }

    public double length() {
        return Math.sqrt(x * x + y * y);
    }

    public double lengthSquared() {
        return x * x + y * y;
    }

    /// @return true if {@link #length} < {@link #LENGTH_EPSILON}.
    public boolean isNearZero() {
        return lengthSquared() < LENGTH_EPSILON * LENGTH_EPSILON;
    }

    public void normalize() {
        var len = length();
        if (len < LENGTH_EPSILON) {
            return;
        }

        x /= len;
        y /= len;
    }

    public void add(Vec2 other) {
        this.x += other.x;
        this.y += other.y;
    }

    public void sub(Vec2 other) {
        this.x -= other.x;
        this.y -= other.y;
    }

    public void mul(double scalar) {
        this.x *= scalar;
        this.y *= scalar;
    }

    public void flip() {
        this.x = -this.x;
        this.y = -this.y;
    }

    /// Performs the dot product.
    public double dot(Vec2 other) {
        return this.x * other.x + this.y * other.y;
    }

    /// Performs the 2D cross product.
    public double cross(Vec2 other) {
        return this.x * other.y - this.y * other.x;
    }

    public Vec2 offsetWith(Vec2 direction) {
        return new Vec2(this.x + direction.x, this.y + direction.y);
    }

    public Vec2 directionTo(Vec2 otherPoint) {
        return new Vec2(otherPoint.x - this.x, otherPoint.y - this.y);
    }

    public double distanceTo(Vec2 otherPoint) {
        var dx = this.x - otherPoint.x;
        var dy = this.y - otherPoint.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    public double distanceSquaredTo(Vec2 otherPoint) {
        var dx = this.x - otherPoint.x;
        var dy = this.y - otherPoint.y;
        return dx * dx + dy * dy;
    }

    public boolean isCloseTo(Vec2 otherPoint, double proximityThreshold) {
        return distanceSquaredTo(otherPoint) <= proximityThreshold * proximityThreshold;
    }

    /// @return true if `this.x` is in [0, max.x) and `this.y` is in [0, max.y).
    public boolean isInBounds(Vec2 max) {
        return bothGreaterEqual(0.0) && bothLess(max);
    }

    /// @return true if `this.x` is in [min.x, max.x) and `this.y` is in [min.y, max.y).
    public boolean isInBounds(Vec2 min, Vec2 max) {
        return bothGreaterEqual(min) && bothLess(max);
    }

    /// Rotates the vector by π/2 radians (90 degrees) clockwise.
    public void rotatePiHalfCW() {
        var tmp = x;
        x = -y;
        y = tmp;
    }

    /// @return true if the angle between `this` and `other` is in [0, π/2].
    public boolean isAlignedWith(Vec2 other) {
        return this.dot(other) >= 0;
    }

    /// Either flips `this` vector or does nothing.
    /// The resulting angle between `this` and `other` is in [0, π/2].
    ///
    /// @see #isAlignedWith()
    public void alignWith(Vec2 other) {
        if (!isAlignedWith(other)) {
            flip();
        }
    }

    // Finds the intersection point of two line segments (p0, p1) and (q0, q1).
    ///
    /// @param toleranceDistance Can be positive or zero, but not negative.
    ///   This is used in several ways:
    ///   1. The segments are logically extended by this distance in both directions,
    ///      this is to avoid floating-point precision issues.
    ///   2. If the intersection point is within this distance from one of the endpoints
    ///      of a segment, the intersection point is snapped to that endpoint.
    ///
    /// @return null if there is no intersection, or if one of the segments is too small.
    public static Vec2 getIntersectionPoint(
            Vec2 p0, Vec2 p1, Vec2 q0, Vec2 q1, double toleranceDistance) {

        if (p0.equals(q0)) return new Vec2(p0);
        if (p0.equals(q1)) return new Vec2(p0);
        if (p1.equals(q0)) return new Vec2(p1);
        if (p1.equals(q1)) return new Vec2(p1);

        var p = p0.directionTo(p1);
        var q = q0.directionTo(q1);
        var d = p0.directionTo(q0);

        var pq = p.cross(q);

        var pLen = p.length();
        var qLen = q.length();
        if (pLen < LENGTH_EPSILON || qLen < LENGTH_EPSILON) {
            // One of the segments is too small
            return null;
        }

        // ∡(p,q) ≈ 0
        // |sin(∡(p,q))| ≤ ε
        // |p ⨯ q| ≤ ε ⋅ |p| ⋅ |q|
        if (Math.abs(pq) <= ANGLE_SIN_EPSILON * pLen * qLen) {
            // Lines are parallel or collinear
            return null;
        }

        var pk = d.cross(q) / pq;
        var qk = d.cross(p) / pq;

        var pTol = toleranceDistance / pLen;
        var qTol = toleranceDistance / qLen;

        if ((-pTol <= pk && pk <= 1 + pTol) && (-qTol <= qk && qk <= 1 + qTol)) {
            if (pk < pTol) {
                return new Vec2(p0);
            } else if (pk > 1 - pTol) {
                return new Vec2(p1);
            }

            if (qk < qTol) {
                return new Vec2(q0);
            } else if (qk > 1 - qTol) {
                return new Vec2(q1);
            }

            return Vec2.sum(p0, pk, p);
        }

        return null;
    }

    /// @return Distance squared to the nearest point on the segment (p0, p1).
    public double distanceSquaredToSegment(Vec2 p0, Vec2 p1) {
        var p = p0.directionTo(p1);
        var d = p0.directionTo(this);

        var pLenSq = p.lengthSquared();
        if (pLenSq < LENGTH_EPSILON * LENGTH_EPSILON) {
            return d.lengthSquared();
        }

        var t = d.dot(p) / pLenSq;
        t = Math.clamp(t, 0.0, 1.0);
        return this.distanceSquaredTo(Vec2.sum(p0, t, p));
    }

    /// @return Distance to the nearest point on the segment (p0, p1).
    public double distanceToSegment(Vec2 p0, Vec2 p1) {
        return Math.sqrt(distanceSquaredToSegment(p0, p1));
    }

    public boolean isCloseToSegment(Vec2 p0, Vec2 p1, double proximityThreshold) {
        return distanceSquaredToSegment(p0, p1) <= proximityThreshold * proximityThreshold;
    }

    /// Computes an absolute clockwise ordering value.
    ///
    /// Given vectors `a`, `b`, `c`, `d` which are sorted by this value ascendingly,
    /// the rotation from `a` to `b` to `c` to `d` is clockwise.
    ///
    /// This function assumes screen coordinates, where the Y-axis points downwards.
    public double getCWOrdering() {
        var l = this.length();
        // DO NOT check l against LENGTH_EPSILON, this function handles small vectors quite well.
        // Returning NaN manually from this function is extremely harmful and breaks logic
        // in other algorithms.

        // Let A be the polar angle of the vector in [0, 2π).

        // cos(A)
        var cosA = x / l;

        // cos(A/2) = ±√( (1 + cos(A)) / 2 )
        var cosAHalf = Math.sqrt(Math.max(0.0, 0.5 + 0.5 * cosA));

        // Resolve the sign ambiguity of sqrt
        cosAHalf = Math.copySign(cosAHalf, y);

        // Translate from math coordinates (Y-axis points UP)
        // to screen coordinates (Y-axis points DOWN)
        return -cosAHalf;
    }

    /// @return The quadrant of the vector:
    /// - 0 when x >= 0, y >= 0
    /// - 1 when x < 0, y >= 0
    /// - 2 when x < 0, y < 0
    /// - 3 when x >= 0, y < 0
    public int getQuadrant() {
        if (y >= 0) {
            return x >= 0 ? 0 : 1;
        } else {
            return x < 0 ? 2 : 3;
        }
    }

    public boolean bothLess(Vec2 other) {
        return this.x < other.x && this.y < other.y;
    }

    public boolean bothLessEqual(Vec2 other) {
        return this.x <= other.x && this.y <= other.y;
    }

    public boolean bothLess(double a) {
        return this.x < a && this.y < a;
    }

    public boolean bothLessEqual(double a) {
        return this.x <= a && this.y <= a;
    }

    public boolean bothGreater(Vec2 other) {
        return this.x > other.x && this.y > other.y;
    }

    public boolean bothGreaterEqual(Vec2 other) {
        return this.x >= other.x && this.y >= other.y;
    }

    public boolean bothGreater(double a) {
        return this.x > a && this.y > a;
    }

    public boolean bothGreaterEqual(double a) {
        return this.x >= a && this.y >= a;
    }
}
