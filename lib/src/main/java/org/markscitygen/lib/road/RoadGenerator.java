package org.markscitygen.lib.road;

import java.util.ArrayList;
import java.util.PriorityQueue;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;
import org.markscitygen.lib.tensorfield.FieldIntegrator2;
import org.markscitygen.lib.tensorfield.TensorField2;

/// This is a stateful one-off generator, create a new instance for each generation.
public final class RoadGenerator {
    final TensorField2 field;
    final RoadGenerationParams params;

    final ArrayList<Path2> roads = new ArrayList<>();

    final RoadDensityChecker majorRoadDensityChecker;
    final RoadDensityChecker minorRoadDensityChecker;
    final RoadIntersectionFinder intersectionFinder;

    public RoadGenerator(TensorField2 field, RoadGenerationParams params) {
        this.field = field;
        this.params = params;

        this.majorRoadDensityChecker =
                new RoadDensityChecker(
                        params.bounds, params.crossingDistance, params.crossingDistanceTolerance);

        this.minorRoadDensityChecker =
                new RoadDensityChecker(
                        params.bounds, params.crossingDistance, params.crossingDistanceTolerance);

        this.intersectionFinder =
                new RoadIntersectionFinder(
                        roads,
                        params.bounds,
                        params.crossingDistance,
                        params.intersectionToleranceDistance);
    }

    public ArrayList<Path2> generateRoads() {
        var seeds = new PriorityQueue<RoadSeed>();
        var nextRoadId = 0;

        var completedSeeds = new ArrayList<RoadSeed>();

        for (int i = 0; i < params.initialSeedCount; i++) {
            seeds.add(RoadSeed.randomInBounds(params.bounds));
        }

        while (!seeds.isEmpty()) {
            var seed = seeds.poll();

            var road = generateRoad(seed, nextRoadId);
            if (road == null) {
                continue;
            }

            roads.add(road);

            completedSeeds.add(seed);

            intersectionFinder.add(nextRoadId);

            if (seed.isMinorLine()) {
                minorRoadDensityChecker.add(road);
            } else {
                majorRoadDensityChecker.add(road);
            }

            placeSeeds(road, seed.isMinorLine(), seeds, seed.priority() + 1);

            nextRoadId++;
        }

        for (int roadId = 0; roadId < roads.size(); roadId++) {
            var road = roads.get(roadId);
            var lastSegmentId = road.segmentCount() - 1;

            continueRoad(road, roadId, completedSeeds.get(roadId));

            intersectionFinder.add(roadId, lastSegmentId + 1);
        }

        return roads;
    }

    /// @return null if failed to generate a road (e.g. if the road is too short)
    Path2 generateRoad(RoadSeed seed, int roadId) {
        final var path = new Path2(seed.point());

        final var integrator =
                new FieldIntegrator2(
                        field,
                        seed.isMinorLine(),
                        params.minStepSize,
                        params.maxStepSize,
                        params.integrationTolerance,
                        seed.point(),
                        seed.growDirection());

        final var roadDensityChecker =
                seed.isMinorLine() ? minorRoadDensityChecker : majorRoadDensityChecker;

        var totalLength = 0.0;
        var wentFarFromSeed = false;

        for (int points = 0; points < params.maxPoints; points++) {
            integrator.calculateNextPoint();

            var point = integrator.nextPoint();

            if (!point.isInBounds(params.bounds)) {
                break;
            }

            if (!wentFarFromSeed && !point.isCloseTo(seed.point(), params.loopCloseDistance)) {
                wentFarFromSeed = true;
            } else if (wentFarFromSeed && point.isCloseTo(seed.point(), params.loopCloseDistance)) {
                path.close();
                break;
            }

            double growLength = integrator.nextDirection().length();

            if (growLength < params.minGrowLength) {
                break;
            }

            if (roadDensityChecker.checkTooDenseNear(point)
                    || totalLength + growLength >= params.maxRoadLength) {
                break;
            }

            path.add(point);
            totalLength += growLength;
        }

        if (totalLength < params.minRoadLength) {
            return null;
        }

        return path;
    }

    void continueRoad(Path2 road, int roadId, RoadSeed seed) {
        if (road.isClosed()) {
            return;
        }

        var totalGrowLength = 0.0;

        final var initialSize = road.size();

        final var integrator =
                new FieldIntegrator2(
                        field,
                        seed.isMinorLine(),
                        params.minStepSize,
                        params.maxStepSize,
                        params.integrationTolerance,
                        road.getLastPoint(),
                        road.getLastSegmentDirection());

        for (; ; ) {
            integrator.calculateNextPoint();
            final var point = integrator.nextPoint();

            if (point == null) {
                break;
            }

            if (!point.isInBounds(params.bounds)) {
                break;
            }

            var growLength = integrator.nextDirection().length();

            if (growLength < params.minGrowLength) {
                break;
            }

            if (totalGrowLength + growLength >= params.crossingDistance) {
                break;
            }

            totalGrowLength += growLength;

            if (point.isCloseTo(seed.point(), params.loopCloseDistance)) {
                road.close();
                return;
            }

            road.add(point);

            var intersection = findFirstIntersection(roadId, road.segmentCount() - 1);
            if (intersection != null) {
                // Snap to the intersection point
                road.pop();
                road.add(intersection.point());

                // Ensure that we did not accidentally make the last segment too short
                if (road.getLastSegmentDirection().length() < params.minGrowLength) {
                    road.pop();
                    road.pop();
                    road.add(intersection.point());
                }

                return;
            }
        }

        road.size(initialSize);
    }

    /// @return null if not found
    RoadIntersectionFinder.Intersection findFirstIntersection(int roadId, int segmentId) {
        var road = roads.get(roadId);
        var segmentOrigin = road.getPoint(segmentId);
        var intersections = new ArrayList<RoadIntersectionFinder.Intersection>();
        intersectionFinder.findIntersections(roadId, segmentId, intersections);

        if (intersections.isEmpty()) {
            return null;
        }

        return intersections.stream()
                .min(
                        (a, b) -> {
                            var distA = segmentOrigin.distanceSquaredTo(a.point());
                            var distB = segmentOrigin.distanceSquaredTo(b.point());
                            return Double.compare(distA, distB);
                        })
                .get();
    }

    void placeSeeds(Path2 road, boolean isMinorLine, PriorityQueue<RoadSeed> seeds, int priority) {
        var spacing = params.crossingDistance;
        if (!Double.isFinite(spacing) || spacing <= 0.0) {
            throw new IllegalArgumentException("crossingDistance must be positive");
        }

        var distanceToNextSeed = spacing;

        for (int i = 0; i < road.segmentCount(); i++) {
            var segmentLength = road.getSegmentLength(i);

            if (distanceToNextSeed >= segmentLength) {
                distanceToNextSeed -= segmentLength;
                continue;
            }

            var startPoint = road.getPoint(i);
            var segmentDirection = road.getSegmentDirection(i);

            while (distanceToNextSeed < segmentLength) {
                var t = distanceToNextSeed / segmentLength;
                var seedPoint = Vec2.sum(startPoint, t, segmentDirection);
                seeds.add(new RoadSeed(seedPoint, !isMinorLine, priority));

                distanceToNextSeed += spacing;
            }

            distanceToNextSeed -= segmentLength;
        }
    }

    /// Creates a RoadNet from the generated roads. Must be called after {@link #generateRoads()}.
    public RoadNet createRoadNet() {
        return RoadNet.fromRoads(roads, intersectionFinder);
    }
}
