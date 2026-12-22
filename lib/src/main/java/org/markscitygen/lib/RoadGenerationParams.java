package org.markscitygen.lib;

import org.markscitygen.lib.core.Vec2;

public class RoadGenerationParams {
    public int initialSeedCount = 10;

    /// The input bouding box size
    public Vec2 bounds = new Vec2(1000, 1000);

    /// Maximum number of points in each road.
    public int maxPoints = 10000;

    /// The minimum step size for road growth
    public double minStepSize = 0.1;
    /// The maximum step size for road growth
    public double maxStepSize = 1.0;

    /// The tolerance for the numerical integration of the field.
    public double integrationTolerance = 0.01;

    /// If the grow direction vector at the current point is shorter than this length,
    /// the point is considered degenerate and road growing stops.
    public double minRoadLength = 10;
    public double maxRoadLength = 1000;
    public double minGrowLength = 0.03;

    /// Preferred distance between crossings
    public double crossingDistance = 30;

    /// Tolerance for distance checking: if `|p1-p2| <= proximityThreshold`,
    /// then p1 and p2 are considered to be at the same location.
    /// This is used for intersection detection.
    public double proximityThreshold = 1.0;
}
