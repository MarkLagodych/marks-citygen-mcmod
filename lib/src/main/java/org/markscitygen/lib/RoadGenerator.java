package org.markscitygen.lib;

import java.util.ArrayList;
import java.util.PriorityQueue;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.tensorfield.FieldIntegrator2;
import org.markscitygen.lib.tensorfield.TensorField2;

/// This is a stateful one-off generator, create a new instance for each generation.
public final class RoadGenerator {
    /// Used to slightly extend the road continuation segment to avoid numerical issues with
    /// intersection detection
    private static final double CONTINUATION_EXTENSION_FACTOR = 1; // 1.0001; // TODO remove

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
                new RoadDensityChecker(params.bounds, params.crossingDistance);

        this.minorRoadDensityChecker =
                new RoadDensityChecker(params.bounds, params.crossingDistance);

        this.intersectionFinder =
                new RoadIntersectionFinder(roads, params.bounds, params.crossingDistance);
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

            if (!wentFarFromSeed && !point.isCloseTo(seed.point(), params.proximityThreshold)) {
                wentFarFromSeed = true;
            } else if (wentFarFromSeed
                    && point.isCloseTo(seed.point(), params.proximityThreshold)) {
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

            if (point.isCloseTo(seed.point(), params.proximityThreshold)) {
                road.close();
                return;
            }

            road.add(point);

            var intersections = new ArrayList<RoadIntersectionFinder.Intersection>();
            intersectionFinder.findIntersections(roadId, road.segmentCount() - 1, intersections);

            if (!intersections.isEmpty()) {
                road.pop();

                var segmentOrigin = road.getLastPoint();

                var firstIntersection =
                        intersections.stream()
                                .min(
                                        (a, b) ->
                                                Double.compare(
                                                        segmentOrigin.distanceSquaredTo(a.point()),
                                                        segmentOrigin.distanceSquaredTo(b.point())))
                                .get();

                var p = firstIntersection.point();
                p.sub(segmentOrigin);
                p.mul(CONTINUATION_EXTENSION_FACTOR);
                p.add(segmentOrigin);

                road.add(p);
                return;
            }
        }

        road.size(initialSize);
    }

    void placeSeeds(Path2 road, boolean isMinorLine, PriorityQueue<RoadSeed> seeds, int priority) {

        var length = 0.0;

        for (int i = 0; i < road.segmentCount(); i++) {

            if (length >= params.crossingDistance) {
                length = 0.0;

                seeds.add(new RoadSeed(road.getPoint(i), !isMinorLine, priority));
            }

            length += road.getSegmentLength(i);
        }
    }

    /// Creates a RoadNet from the generated roads.
    /// Must be called after {@link #generateRoads()}.
    public RoadNet createRoadNet() {
        return RoadNet.fromRoads(roads, intersectionFinder);
    }
}
