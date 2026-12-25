package org.markscitygen.lib;

import java.util.ArrayList;
import java.util.HashSet;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.core.Vec2;

final class RoadIntersectionFinder {
    // Chosen intuitively, works OK in practice
    private static final double INTERSECTION_TOLERANCE_DISTANCE = 5e-4;

    private static final int CELL_PADDING = 1;

    /// Cell size for the intersection finder is a fraction of the crossing distance.
    /// Any fraction between 0.1 and 1.0 should work well.
    /// This particular value was chosen empirically.
    private static final double CROSSING_DISTANCE_TO_CELL_SIZE = 0.25;

    final ArrayList<Path2> roads;
    final Cell[][] cells;
    final double coordToCellIndex;

    /// @param roads Referenced for the whole lifetime of intersection finder.
    /// When processing roads, only road IDs (indexes into the roads list) are used.
    /// This is for maximum resource reuse.
    ///
    /// @param crossingDistance Used to calculate an optimal cell size for the best speed
    /// and memory efficiency.
    public RoadIntersectionFinder(ArrayList<Path2> roads, Vec2 bounds, double crossingDistance) {
        this.roads = roads;

        var cellSize = crossingDistance * CROSSING_DISTANCE_TO_CELL_SIZE;
        this.coordToCellIndex = 1.0 / cellSize;

        var rows = (int) Math.ceil(bounds.y * coordToCellIndex) + 2 * CELL_PADDING;
        var cols = (int) Math.ceil(bounds.x * coordToCellIndex) + 2 * CELL_PADDING;
        this.cells = new Cell[rows][cols];

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            add(roadId);
        }
    }

    int getRow(double y) {
        return (int) Math.floor(y * coordToCellIndex) + CELL_PADDING;
    }

    int getCol(double x) {
        return (int) Math.floor(x * coordToCellIndex) + CELL_PADDING;
    }

    public void add(int roadId) {
        add(roadId, 0);
    }

    public void add(int roadId, int minSegmentId) {
        var startSegmentId = minSegmentId;
        var road = roads.get(roadId);

        for (int currentSegmentId = minSegmentId;
                currentSegmentId < road.segmentCount();
                currentSegmentId++) {
            var col0 = getCol(road.getX(currentSegmentId));
            var row0 = getRow(road.getY(currentSegmentId));
            var col1 = getCol(road.getX(currentSegmentId + 1));
            var row1 = getRow(road.getY(currentSegmentId + 1));

            var sameCell = col0 == col1 && row0 == row1;
            var isLast = currentSegmentId == road.segmentCount() - 1;

            if (sameCell && !isLast) {
                continue;
            }

            addRecordToCell(roadId, startSegmentId, currentSegmentId, row0, col0);
            startSegmentId = currentSegmentId;

            if (!sameCell) {
                var minRow = Math.min(row0, row1);
                var maxRow = Math.max(row0, row1);
                var minCol = Math.min(col0, col1);
                var maxCol = Math.max(col0, col1);

                for (int row = minRow; row <= maxRow; row++) {
                    for (int col = minCol; col <= maxCol; col++) {
                        if ((row == row0 && col == col0) || (row == row1 && col == col1)) {
                            continue;
                        }

                        addRecordToCell(roadId, currentSegmentId, currentSegmentId, row, col);
                    }
                }

                if (isLast) {
                    addRecordToCell(roadId, currentSegmentId, currentSegmentId, row1, col1);
                }
            }
        }
    }

    void addRecordToCell(int roadId, int firstSegmentId, int lastSegmentId, int row, int col) {
        var cell = cells[row][col];

        if (cell == null) {
            cell = new Cell(new ArrayList<>());
            cells[row][col] = cell;
        }

        cell.records.add(new CellRecord(roadId, firstSegmentId, lastSegmentId));
    }

    public void findAllIntersections(int roadId, ArrayList<Intersection> outIntersections) {
        var road = roads.get(roadId);

        for (int segmentId = 0; segmentId < road.segmentCount(); segmentId++) {
            findIntersections(roadId, segmentId, outIntersections);
        }
    }

    /// @param outIntersections MUST be an empty list.
    ///
    /// Finds all intersections for a given road, but only for roads with higher IDs.
    /// Collecting all intersections using this function effectively deduplicates intersections.
    public void findAllIntersectionsDeduplicated(
            int roadId, ArrayList<Intersection> outIntersections) {

        findAllIntersections(roadId, outIntersections);

        outIntersections.removeIf(x -> x.intersectedRoadId <= roadId);
    }

    public void findIntersections(
            int roadId, int segmentId, ArrayList<Intersection> outIntersections) {

        var road = roads.get(roadId);
        var p0 = road.getPoint(segmentId);
        var p1 = road.getPoint(segmentId + 1);

        var minRow = getRow(Math.min(p0.y, p1.y) - INTERSECTION_TOLERANCE_DISTANCE);
        var maxRow = getRow(Math.max(p0.y, p1.y) + INTERSECTION_TOLERANCE_DISTANCE);
        var minCol = getCol(Math.min(p0.x, p1.x) - INTERSECTION_TOLERANCE_DISTANCE);
        var maxCol = getCol(Math.max(p0.x, p1.x) + INTERSECTION_TOLERANCE_DISTANCE);

        var intersectedSegments = new HashSet<IntersectedSegment>();

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                var cell = cells[row][col];

                if (cell == null) {
                    continue;
                }

                findIntersectionsInCell(
                        cell, roadId, segmentId, p0, p1, outIntersections, intersectedSegments);
            }
        }
    }

    void findIntersectionsInCell(
            Cell cell,
            int roadId,
            int segmentId,
            Vec2 p0,
            Vec2 p1,
            ArrayList<Intersection> outIntersections,
            HashSet<IntersectedSegment> intersectedSegments) {

        for (var record : cell.records) {

            if (record.roadId == roadId) {
                continue;
            }

            var intersectedRoad = roads.get(record.roadId);

            for (int intersectedSegmentId = record.firstSegmentId;
                    intersectedSegmentId <= record.lastSegmentId;
                    intersectedSegmentId++) {
                // Deduplicate intersections for segments that span multiple cells
                if (intersectedSegments.contains(
                        new IntersectedSegment(record.roadId, intersectedSegmentId))) {
                    continue;
                }

                var q0 = intersectedRoad.getPoint(intersectedSegmentId);
                var q1 = intersectedRoad.getPoint(intersectedSegmentId + 1);

                var p = Vec2.getIntersectionPoint(p0, p1, q0, q1, INTERSECTION_TOLERANCE_DISTANCE);

                if (p == null) {
                    continue;
                }

                intersectedSegments.add(
                        new IntersectedSegment(record.roadId, intersectedSegmentId));

                outIntersections.add(
                        new Intersection(
                                roadId, segmentId, record.roadId, intersectedSegmentId, p));
            }
        }
    }

    record CellRecord(int roadId, int firstSegmentId, int lastSegmentId) {}

    record Cell(ArrayList<CellRecord> records) {}

    /// A single segment cannot intersect another segment multiple times.
    /// This record records exactly this: it represents a segment that has been intersected.
    record IntersectedSegment(int intersectedRoadId, int intersectedSegmentId) {}

    public record Intersection(
            int roadId,
            int segmentId,
            int intersectedRoadId,
            int intersectedSegmentId,
            Vec2 point) {

        public Intersection reverse() {
            return new Intersection(
                    intersectedRoadId, intersectedSegmentId, roadId, segmentId, point);
        }
    }
}
