package org.markscitygen.lib.road;

import java.util.ArrayList;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;

/// Searches for nearby roads in a constant radius in 2D space.
final class RoadDensityChecker {
    /// We check 3x3 cells around the cell that contains the given point, so each cell MUST be
    /// 1.0 * radius in size.
    private static final double RADIUS_TO_CELL_SIZE = 1.0;

    private final double radius;
    private final ArrayList<Path2> roads;
    private final RoadAccelerationGrid grid;

    public RoadDensityChecker(Vec2 bounds, double radius, double tolerance) {
        this.radius = radius - tolerance;
        this.roads = new ArrayList<>();

        var cellSize = radius * RADIUS_TO_CELL_SIZE;
        this.grid = new RoadAccelerationGrid(bounds, cellSize);
    }

    /// Add a road to the density checker.
    public void add(Path2 road) {
        var roadId = roads.size();
        roads.add(road);
        grid.add(road, roadId, 0, road.segmentCount() - 1);
    }

    /// @return True if the road net is too dense near the given point, false otherwise.
    public boolean checkTooDenseNear(Vec2 point) {
        var centerRow = grid.getRow(point.y);
        var centerCol = grid.getCol(point.x);

        var minRow = Math.max(0, centerRow - 1);
        var maxRow = Math.min(grid.rows - 1, centerRow + 1);
        var minCol = Math.max(0, centerCol - 1);
        var maxCol = Math.min(grid.cols - 1, centerCol + 1);

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                var cell = grid.getCell(row, col);
                if (cell == null) {
                    continue;
                }

                for (var range : cell.segmentRanges()) {
                    var road = roads.get(range.roadId());

                    for (int segmentId = range.firstSegmentId();
                            segmentId <= range.lastSegmentId();
                            segmentId++) {
                        var p0 = road.getPoint(segmentId);
                        var p1 = road.getPoint(segmentId + 1);

                        if (point.isCloseToSegment(p0, p1, radius)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }
}
