package org.markscitygen.lib.road;

import org.markscitygen.lib.common.Vec2;

public final class RoadGenerationParams {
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
    public double integrationTolerance = 0.00001;

    /// If the grow direction vector at the current point is shorter than this length,
    /// the point is considered degenerate and road growing stops.
    public double minRoadLength = 10;
    public double maxRoadLength = 1000;
    public double minGrowLength = 0.03;

    /// Preferred distance between crossings
    public double crossingDistance = 30;

    /// Actual crossing distance cannot be smaller than {@link crossingDistance}
    /// minus this tolerance.
    public double crossingDistanceTolerance = 1;

    /// The tolerance for the position of road intersections.
    public double intersectionToleranceDistance = 0.0005;

    /// Close the road if it comes back to the seed point within this distance.
    public double loopCloseDistance = 1.0;

    /// The minimum size (both width and height) of the bounding box for each road.
    ///
    /// This MUST be greater than {@link #loopCloseDistance}.
    /// This is because the primary purpose of this parameter is to filter out loops
    /// that are too small to be automatically closed using {@link #loopCloseDistance}.
    public double minBoundingBoxSize = 4.0;
}
