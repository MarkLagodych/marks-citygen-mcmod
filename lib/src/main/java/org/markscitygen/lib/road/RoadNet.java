package org.markscitygen.lib.road;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;

/// @param sections
/// Unintersected road sections. A section ID is an index into this array.
/// Each section does not have to start/end at an intersection point,
/// but if it does, the intersection point must be the first/last point of the section.
///
/// @param crossings
/// Crossing point -> IDs of the sections that start/end at that point.
/// Sections are sorted clockwise around each crossing point.
public record RoadNet(ArrayList<Path2> sections, HashMap<Vec2, IntArrayList> crossings) {

    /// @param intersectionFinder An intersection finder with all roads added to it.
    public static RoadNet fromRoads(
            ArrayList<Path2> roads, RoadIntersectionFinder intersectionFinder) {

        // Intersection point -> IDs of the sections that start/end at that intersection point
        var crossings = new HashMap<Vec2, IntArrayList>(roads.size());

        // Road ID -> Intersections on that road
        var allIntersections =
                new ArrayList<ArrayList<RoadIntersectionFinder.Intersection>>(roads.size());

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            allIntersections.add(new ArrayList<>());
        }

        findAllIntersections(allIntersections, crossings, roads, intersectionFinder);
        sortIntersectionsAlongRoads(allIntersections, roads);
        insertIntersectionsIntoRoads(allIntersections, roads);

        var sections = new ArrayList<Path2>(roads.size());
        splitRoadsIntoSections(sections, crossings, roads);
        insertSectionsIntoCrossings(sections, crossings);

        sortSectionsCWAroundCrossings(sections, crossings);

        return new RoadNet(sections, crossings);
    }

    /// Fills `allIntersections` and adds all keys to `crossings`
    private static void findAllIntersections(
            ArrayList<ArrayList<RoadIntersectionFinder.Intersection>> allIntersections,
            HashMap<Vec2, IntArrayList> crossings,
            ArrayList<Path2> roads,
            RoadIntersectionFinder intersectionFinder) {

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            var found = new ArrayList<RoadIntersectionFinder.Intersection>();
            intersectionFinder.findAllIntersectionsDeduplicated(roadId, found);

            for (var intersection : found) {
                crossings.put(intersection.point(), new IntArrayList());

                allIntersections.get(roadId).add(intersection);
                allIntersections.get(intersection.intersectedRoadId()).add(intersection.reverse());
            }
        }
    }

    /// Sorts each road's intersections by the order they appear along the road
    private static void sortIntersectionsAlongRoads(
            ArrayList<ArrayList<RoadIntersectionFinder.Intersection>> allIntersections,
            ArrayList<Path2> roads) {

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            var road = roads.get(roadId);
            var intersections = allIntersections.get(roadId);
            intersections.sort(
                    (a, b) -> {
                        int cmp = Integer.compare(a.segmentId(), b.segmentId());
                        if (cmp != 0) return cmp;

                        // Lines are on the same segment, sort by distance from the segment origin
                        var segmentOrigin = road.getPoint(a.segmentId());
                        return Double.compare(
                                segmentOrigin.distanceSquaredTo(a.point()),
                                segmentOrigin.distanceSquaredTo(b.point()));
                    });
        }
    }

    /// Inserts intersection points into the roads
    private static void insertIntersectionsIntoRoads(
            ArrayList<ArrayList<RoadIntersectionFinder.Intersection>> allIntersections,
            ArrayList<Path2> roads) {

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            var road = roads.get(roadId);
            var intersections = allIntersections.get(roadId);

            // Intersections are inserted starting from the end of the road to avoid invalidating
            // the segment IDs of the remaining intersections
            for (var intersection : intersections.reversed()) {
                var intersectionPoint = intersection.point();
                var segmentId = intersection.segmentId();

                // Skip inserting the intersection point if it falls right on a segment end
                var segmentStart = road.getPoint(segmentId);
                var segmentEnd = road.getPoint(segmentId + 1);
                if (intersectionPoint.equals(segmentStart)
                        || intersectionPoint.equals(segmentEnd)) {
                    continue;
                }

                // Insert AFTER segment start (will appear between segment start and end)
                road.insert(segmentId + 1, intersectionPoint);
            }
        }
    }

    /// Splits roads into unintersected sections.
    /// All intersections must fall only on the endpoints of these sections.
    private static void splitRoadsIntoSections(
            ArrayList<Path2> sections,
            HashMap<Vec2, IntArrayList> crossings,
            ArrayList<Path2> roads) {

        for (var road : roads) {

            var startPointId = 0;
            for (int pointId = 1; pointId < road.size(); pointId++) {
                var point = road.getPoint(pointId);

                if (crossings.containsKey(point) || pointId == road.size() - 1) {
                    var section = road.slice(startPointId, pointId);

                    // Skip dead ends
                    //
                    // We skip dead ends in the process of road net construction, not before,
                    // which looks like a hack, but seems kinda necessary.
                    // TODO Are dead ends created during the section splitting process?
                    // If yes, leave this as is.
                    // If no, trim roads right after their generation in RoadGenerator
                    // and remove this check.
                    if (crossings.containsKey(section.getPoint(0))
                            && crossings.containsKey(section.getLastPoint())) {
                        sections.add(section);
                    }

                    startPointId = pointId;
                }
            }
        }
    }

    /// Fills `crossings` with `sections`
    private static void insertSectionsIntoCrossings(
            ArrayList<Path2> sections, HashMap<Vec2, IntArrayList> crossings) {
        for (int sectionId = 0; sectionId < sections.size(); sectionId++) {
            var section = sections.get(sectionId);

            // These points CAN be intersections, but they don't have to be (e.g. for loop roads)
            var startPoint = section.getPoint(0);
            var endPoint = section.getLastPoint();

            var startPointCrossing = crossings.get(startPoint);
            if (startPointCrossing != null) {
                startPointCrossing.add(sectionId);
            }

            var endPointCrossing = crossings.get(endPoint);
            if (endPointCrossing != null) {
                endPointCrossing.add(sectionId);
            }
        }
    }

    /// Sorts sections clockwise around each intersection point
    private static void sortSectionsCWAroundCrossings(
            ArrayList<Path2> sections, HashMap<Vec2, IntArrayList> crossings) {

        for (var entry : crossings.entrySet()) {
            var intersectionPoint = entry.getKey();
            var sectionIds = entry.getValue();

            sectionIds.sort(
                    (a, b) -> {
                        var tipDirA = sections.get(a).getTipDirection(intersectionPoint);
                        var tipDirB = sections.get(b).getTipDirection(intersectionPoint);

                        return Double.compare(tipDirA.getCWOrdering(), tipDirB.getCWOrdering());
                    });
        }
    }
}
