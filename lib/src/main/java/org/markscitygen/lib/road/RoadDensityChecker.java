package org.markscitygen.lib.road;

import java.util.ArrayList;
import org.markscitygen.lib.common.AccelerationGrid;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;

/// Searches for nearby roads in a constant radius in 2D space.
final class RoadDensityChecker {
    private static final double RADIUS_TO_CELL_SIZE = 1.0 / 2.0;

    /// This many cells are added to each side of the bounding box to avoid edge cases
    /// where a point is near the edge of the bounding box.
    private static final int CELL_PADDING = 1;

    /// Maximum distance between consecutive sampled points added along a road segment.
    private static final double POINT_DISTANCE_TOLERANCE = 2.0;

    private final double radiusSquared;
    private final AccelerationGrid<ArrayList<Vec2>> grid;

    public RoadDensityChecker(Vec2 bounds, double radius) {
        this.radiusSquared = radius * radius;
        var cellSize = radius * RADIUS_TO_CELL_SIZE;
        this.grid = new AccelerationGrid<>(bounds, cellSize, CELL_PADDING);
    }

    /// Add a road to the density checker.
    public void add(Path2 road) {
        for (int i = 0; i < road.segmentCount(); i++) {
            var startPoint = road.getPoint(i);
            var segmentDirection = road.getSegmentDirection(i);
            var segmentLength = segmentDirection.length();

            var steps = Math.max(1, (int) Math.ceil(segmentLength / POINT_DISTANCE_TOLERANCE));

            for (int step = 0; step <= steps; step++) {
                var k = (double) step / steps;
                var point = Vec2.sum(startPoint, k, segmentDirection);
                addPoint(point);
            }
        }
    }

    private void addPoint(Vec2 point) {
        var row = grid.getRow(point.y);
        var col = grid.getCol(point.x);
        var cell = grid.getCell(row, col);

        if (cell == null) {
            cell = new ArrayList<>();
            grid.setCell(row, col, cell);
        }

        cell.add(point);
    }

    /// @return True if the road net is too dense near the given point, false otherwise.
    public boolean checkTooDenseNear(Vec2 point) {
        var centerRow = grid.getRow(point.y);
        var centerCol = grid.getCol(point.x);

        for (int row = centerRow - 1; row <= centerRow + 1; row++) {
            for (int col = centerCol - 1; col <= centerCol + 1; col++) {
                var cell = grid.getCell(row, col);
                if (cell == null) {
                    continue;
                }

                for (var cellPoint : cell) {
                    if (point.distanceSquaredTo(cellPoint) < radiusSquared) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
