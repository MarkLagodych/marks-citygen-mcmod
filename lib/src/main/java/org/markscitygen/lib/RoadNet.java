package org.markscitygen.lib;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.core.Vec2;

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

        // Fill allIntersections and add all keys to crossings
        for (int roadId = 0; roadId < roads.size(); roadId++) {
            var found = new ArrayList<RoadIntersectionFinder.Intersection>();
            intersectionFinder.findAllIntersectionsDeduplicated(roadId, found);

            for (var intersection : found) {
                crossings.put(intersection.point(), new IntArrayList());

                allIntersections.get(roadId).add(intersection);
                allIntersections.get(intersection.intersectedRoadId()).add(intersection.reverse());
            }
        }

        // Sort each road's intersections by the order they appear along the road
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

        // Insert intersection points into the roads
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

        // Split roads into unintersected sections.
        // All intersections must fall only on the endpoints of these sections.
        var sections = new ArrayList<Path2>(roads.size());
        for (var road : roads) {

            var startPointId = 0;
            for (int pointId = 1; pointId < road.size(); pointId++) {
                var point = road.getPoint(pointId);

                if (crossings.containsKey(point) || pointId == road.size() - 1) {

                    var section = road.subpath(startPointId, pointId);

                    // Skip degenerate sections (FIXME why are they generated in the first place?)
                    // if (section.size() > 2 || section.totalLength() > Vec2.EPSILON) {
                    sections.add(section);
                    // } else {
                    // IO.println(section.totalLength());
                    // }

                    startPointId = pointId;
                }
            }
        }

        // Fill crossings with sections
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

        // Sort sections clockwise around each intersection point
        for (var entry : crossings.entrySet()) {
            var intersectionPoint = entry.getKey();
            var sectionIds = entry.getValue();

            sectionIds.sort(
                    (idA, idB) -> {
                        var sectionA = sections.get(idA);
                        var sectionB = sections.get(idB);

                        var tipDirA = sectionA.getTipDirection(intersectionPoint);
                        var tipDirB = sectionB.getTipDirection(intersectionPoint);

                        return Double.compare(tipDirA.getCWOrdering(), tipDirB.getCWOrdering());
                    });
        }

        return new RoadNet(sections, crossings);
    }
}
