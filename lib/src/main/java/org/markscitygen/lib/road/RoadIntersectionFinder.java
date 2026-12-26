package org.markscitygen.lib.road;

import java.util.ArrayList;
import java.util.HashSet;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;

final class RoadIntersectionFinder {
    /// Cell size for the intersection finder is a fraction of the crossing distance.
    /// Any fraction between 0.1 and 1.0 should work well.
    /// This particular value was chosen empirically.
    private static final double CROSSING_DISTANCE_TO_CELL_SIZE = 0.25;

    private final ArrayList<Path2> roads;
    private final RoadAccelerationGrid grid;
    private final double intersectionToleranceDistance;

    /// @param roads Referenced for the whole lifetime of intersection finder.
    /// When processing roads, only road IDs (indexes into the roads list) are used.
    /// This is for maximum resource reuse.
    ///
    /// @param crossingDistance Used to calculate an optimal cell size for the best speed
    /// and memory efficiency.
    ///
    /// @param intersectionToleranceDistance The tolerance for the position of road intersections.
    public RoadIntersectionFinder(
            ArrayList<Path2> roads,
            Vec2 bounds,
            double crossingDistance,
            double intersectionToleranceDistance) {
        this.roads = roads;
        this.intersectionToleranceDistance = intersectionToleranceDistance;

        var cellSize = crossingDistance * CROSSING_DISTANCE_TO_CELL_SIZE;
        this.grid = new RoadAccelerationGrid(bounds, cellSize);

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            add(roadId);
        }
    }

    public void add(int roadId) {
        add(roadId, 0);
    }

    public void add(int roadId, int minSegmentId) {
        var road = this.roads.get(roadId);
        this.grid.add(road, roadId, minSegmentId, road.segmentCount() - 1);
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

        // EACH segment is logically extended by the tolerance distance, so for checking
        // whether TWO segments intersect, the margin must be twice as big
        var margin = 2 * intersectionToleranceDistance;
        var minRow = grid.getRow(Math.min(p0.y, p1.y) - margin);
        var maxRow = grid.getRow(Math.max(p0.y, p1.y) + margin);
        var minCol = grid.getCol(Math.min(p0.x, p1.x) - margin);
        var maxCol = grid.getCol(Math.max(p0.x, p1.x) + margin);

        var intersectedSegments = new HashSet<IntersectedSegment>();

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                var cell = grid.getCell(row, col);

                if (cell == null) {
                    continue;
                }

                findIntersectionsInCell(
                        cell, roadId, segmentId, p0, p1, outIntersections, intersectedSegments);
            }
        }
    }

    private void findIntersectionsInCell(
            RoadAccelerationGrid.Cell cell,
            int roadId,
            int segmentId,
            Vec2 p0,
            Vec2 p1,
            ArrayList<Intersection> outIntersections,
            HashSet<IntersectedSegment> intersectedSegments) {

        for (var range : cell.segmentRanges()) {

            if (range.roadId() == roadId) {
                continue;
            }

            var intersectedRoad = roads.get(range.roadId());

            for (int intersectedSegmentId = range.firstSegmentId();
                    intersectedSegmentId <= range.lastSegmentId();
                    intersectedSegmentId++) {
                // Deduplicate intersections for segments that span multiple cells
                if (intersectedSegments.contains(
                        new IntersectedSegment(range.roadId(), intersectedSegmentId))) {
                    continue;
                }

                var q0 = intersectedRoad.getPoint(intersectedSegmentId);
                var q1 = intersectedRoad.getPoint(intersectedSegmentId + 1);

                var p = Vec2.getIntersectionPoint(p0, p1, q0, q1, intersectionToleranceDistance);

                if (p == null) {
                    continue;
                }

                intersectedSegments.add(
                        new IntersectedSegment(range.roadId(), intersectedSegmentId));

                outIntersections.add(
                        new Intersection(
                                roadId, segmentId, range.roadId(), intersectedSegmentId, p));
            }
        }
    }

    /// A single segment cannot intersect another segment multiple times.
    /// This record records exactly this: it represents a segment that has been intersected.
    private record IntersectedSegment(int intersectedRoadId, int intersectedSegmentId) {}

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
