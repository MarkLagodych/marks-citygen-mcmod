package org.markscitygen.lib.road;

import java.util.ArrayList;
import org.markscitygen.lib.common.AccelerationGrid2;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;

/// An acceleration grid which stores roads.
/// @see RoadAccelerationGrid.Cell
public class RoadAccelerationGrid extends AccelerationGrid2<RoadAccelerationGrid.Cell> {

    public record SegmentRange(int roadId, int firstSegmentId, int lastSegmentId) {}

    public record Cell(ArrayList<SegmentRange> segmentRanges) {}

    public RoadAccelerationGrid(Vec2 bounds, double cellSize) {
        super(bounds, cellSize, 1);
    }

    public void add(Path2 road, int roadId, int firstSegmentId, int lastSegmentId) {
        var startSegmentId = firstSegmentId;

        for (int currentSegmentId = firstSegmentId;
                currentSegmentId <= lastSegmentId;
                currentSegmentId++) {

            var col0 = getCol(road.getX(currentSegmentId));
            var row0 = getRow(road.getY(currentSegmentId));
            var col1 = getCol(road.getX(currentSegmentId + 1));
            var row1 = getRow(road.getY(currentSegmentId + 1));

            var sameCell = col0 == col1 && row0 == row1;
            var isLast = currentSegmentId == lastSegmentId;

            if (sameCell && !isLast) {
                continue;
            }

            addToCell(row0, col0, new SegmentRange(roadId, startSegmentId, currentSegmentId));

            startSegmentId = currentSegmentId;

            if (!sameCell) {
                var rec = new SegmentRange(roadId, currentSegmentId, currentSegmentId);

                var minRow = Math.min(row0, row1);
                var maxRow = Math.max(row0, row1);
                var minCol = Math.min(col0, col1);
                var maxCol = Math.max(col0, col1);

                for (int row = minRow; row <= maxRow; row++) {
                    for (int col = minCol; col <= maxCol; col++) {
                        if ((row == row0 && col == col0) || (row == row1 && col == col1)) {
                            continue;
                        }

                        addToCell(row, col, rec);
                    }
                }

                if (isLast) {
                    addToCell(row1, col1, rec);
                }
            }
        }
    }

    private Cell getOrInsertCell(int row, int col) {
        var cell = getCell(row, col);

        if (cell == null) {
            cell = new Cell(new ArrayList<>());
            setCell(row, col, cell);
        }

        return cell;
    }

    private void addToCell(int row, int col, SegmentRange record) {
        getOrInsertCell(row, col).segmentRanges.add(record);
    }
}
