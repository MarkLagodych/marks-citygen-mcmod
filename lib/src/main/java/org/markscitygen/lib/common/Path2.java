package org.markscitygen.lib.common;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

/// A 2D path represented as a sequence of points.
///
/// A path is logically divided into segments, where the i-th segment is the straight line
/// connecting the i-th point and the (i+1)-th point.
/// Segment indexes go from 0 to {@link #size()} - 2 (i.e. {@link #segmentCount()} - 1)
///
/// Calling functions that operate on segments with an invalid index or when the path
/// has less than 2 points will throw an {@link IndexOutOfBoundsException}.
public final class Path2 {
    /// Stores sequences of x and y coordinates in the form [x0, y0, x1, y1, x2, y2, ...].
    private final DoubleArrayList coords = new DoubleArrayList();

    public Path2() {}

    public Path2(Path2 other) {
        this.add(other);
    }

    public Path2(Vec2... points) {
        for (var point : points) {
            add(point);
        }
    }

    public int size() {
        return coords.size() >> 1;
    }

    /// Resizes the path.
    ///
    /// If the new size is **smaller** than the current size, points are removed from the end.
    /// However, the underlying memory is not freed for the sake of performace.
    /// To trim the internal array to fit the current size, use {@link #trim()}.
    ///
    /// If the new size is **larger** than the current size,
    /// new points are added to the end with coordinates (0, 0).
    public void size(int size) {
        coords.size(size << 1);
    }

    /// Trims the internal array to fit the current size.
    public void trim() {
        coords.trim();
    }

    public int segmentCount() {
        return Math.max(0, size() - 1);
    }

    public void add(double x, double y) {
        coords.add(x);
        coords.add(y);
    }

    public void add(Vec2 point) {
        add(point.x, point.y);
    }

    public void add(Path2 other) {
        coords.addAll(other.coords);
    }

    /// Adds a range of points from another path, inclusive
    public void addSlice(Path2 other, int firstIndex, int lastIndex) {
        var len = lastIndex - firstIndex + 1;
        coords.addElements(coords.size(), other.coords.elements(), firstIndex << 1, len << 1);
    }

    /// Returns a new path containing a range of points from this path, inclusive
    public Path2 slice(int firstIndex, int lastIndex) {
        var slice = new Path2();
        slice.addSlice(this, firstIndex, lastIndex);

        return slice;
    }

    public void insert(int index, double x, double y) {
        coords.add(index << 1, x);
        coords.add((index << 1) + 1, y);
    }

    public void insert(int index, Vec2 point) {
        insert(index, point.x, point.y);
    }

    /// Removes one element
    public void remove(int index) {
        coords.removeElements(index, index + 2);
    }

    /// Removes a range of elements, inclusive
    public void remove(int firstIndex, int lastIndex) {
        coords.removeElements(firstIndex << 1, (lastIndex + 1) << 1);
    }

    /// Does nothing if the path is empty, otherwise removes the last point.
    public void pop() {
        var size = size();
        if (size > 0) {
            coords.size((size - 1) << 1);
        }
    }

    public double getX(int index) {
        return coords.elements()[index << 1];
    }

    public double getY(int index) {
        return coords.elements()[(index << 1) + 1];
    }

    public void setX(int index, double x) {
        coords.elements()[index << 1] = x;
    }

    public void setY(int index, double y) {
        coords.elements()[(index << 1) + 1] = y;
    }

    public Vec2 getPoint(int index) {
        return new Vec2(getX(index), getY(index));
    }

    public void setPoint(int index, Vec2 point) {
        setX(index, point.x);
        setY(index, point.y);
    }

    public Vec2 getLastPoint() {
        return getPoint(size() - 1);
    }

    /// Adds the starting point to the end.
    ///
    /// If the path has less than 3 points, throws an {@link IllegalStateException}.
    public void close() {
        if (size() < 3) {
            throw new IllegalStateException("Cannot close an empty path");
        }

        add(getX(0), getY(0));
    }

    /// Checks if the path ends exactly where it starts (e.g. bitwise equal coordinates).
    /// To reliably close a path, use {@link #close()}.
    public boolean isClosed() {
        var size = size();
        if (size < 2) return false;
        return getX(0) == getX(size - 1) && getY(0) == getY(size - 1);
    }

    public Vec2 getSegmentDirection(int segmentIndex) {
        var p0 = getPoint(segmentIndex);
        var p1 = getPoint(segmentIndex + 1);
        return p0.directionTo(p1);
    }

    public Vec2 getLastSegmentDirection() {
        return getSegmentDirection(segmentCount() - 1);
    }

    public double getSegmentLength(int segmentIndex) {
        return getSegmentDirection(segmentIndex).length();
    }

    public double totalLength() {
        var sum = 0.0;
        for (int i = 0; i < segmentCount(); i++) {
            sum += getSegmentLength(i);
        }
        return sum;
    }

    public void reverse() {
        var elements = coords.elements();
        var size = coords.size();

        for (int i = 0, j = size - 2; i < j; i += 2, j -= 2) {
            var x1 = elements[i];
            var y1 = elements[i + 1];
            var x2 = elements[j];
            var y2 = elements[j + 1];

            elements[i] = x2;
            elements[i + 1] = y2;
            elements[j] = x1;
            elements[j + 1] = y1;
        }
    }

    /// Returns the segment vector starting from the start tip
    public Vec2 getStartTipDirection() {
        return getSegmentDirection(0);
    }

    /// Returns the segment vector starting from the end tip
    public Vec2 getEndTipDirection() {
        var dir = getLastSegmentDirection();
        dir.flip();
        return dir;
    }

    public Vec2 getTipDirection(boolean isEnd) {
        if (isEnd) {
            return getEndTipDirection();
        } else {
            return getStartTipDirection();
        }
    }

    public Vec2 getTipDirection(Vec2 tipPoint) {
        var endPoint = getLastPoint();
        var isEnd = tipPoint.equals(endPoint);
        return getTipDirection(isEnd);
    }

    public Vec2 getTipPoint(boolean isEnd) {
        if (isEnd) {
            return getLastPoint();
        } else {
            return getPoint(0);
        }
    }

    public BoundingBox2 getBoundingBox() {
        var box = BoundingBox2.empty();

        for (int i = 0; i < size(); i++) {
            box = box.union(new BoundingBox2(getPoint(i), getPoint(i)));
        }

        return box;
    }

    /// Calculates the number of full clockwise turns made by the path.
    /// Positive for clockwise turns, negative for counter-clockwise turns.
    /// This uses the screen coordinates.
    public int getCWFullTurns() {
        if (segmentCount() < 2) {
            return 0;
        }

        var quadrantTurns = 0;

        var dirA = getSegmentDirection(0);
        var quadrantA = dirA.getQuadrant();

        for (int i = 1; i < segmentCount(); i++) {
            var dirB = getSegmentDirection(i);
            var quadrantB = dirB.getQuadrant();

            var deltaQuadrant = quadrantB - quadrantA;
            deltaQuadrant += 4;
            deltaQuadrant %= 4;

            if (deltaQuadrant == 1) {
                quadrantTurns += 1;
            } else if (deltaQuadrant == 3) {
                quadrantTurns -= 1;
            } else if (deltaQuadrant == 2) {
                quadrantTurns += dirA.cross(dirB) >= 0 ? 2 : -2;
            }

            dirA = dirB;
            quadrantA = quadrantB;
        }

        return quadrantTurns / 4;
    }
}
