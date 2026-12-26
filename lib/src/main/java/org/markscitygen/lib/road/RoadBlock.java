package org.markscitygen.lib.road;

import java.util.ArrayList;
import org.markscitygen.lib.common.Path2;

public final class RoadBlock {
    private static final double EPSILON = 1e-6;

    public ArrayList<DirectedRoadSection> directedSections = new ArrayList<>();

    /// Returns true if the block is oriented clockwise, false otherwise.
    boolean isCW(ArrayList<Path2> sections) {
        // Shoelace algorithm

        var firstDirSection = directedSections.get(0);
        var firstSection = sections.get(firstDirSection.sectionId());

        // forward = start tip, reverse = end tip
        var origin = firstSection.getTipPoint(firstDirSection.isReverse());

        var area = 0.0;

        for (var directedSection : directedSections) {
            var section = sections.get(directedSection.sectionId());

            for (int segmentId = 0; segmentId < section.segmentCount(); segmentId++) {
                var p0 = section.getPoint(segmentId);
                var p1 = section.getPoint(segmentId + 1);

                if (directedSection.isReverse()) {
                    var tmp = p0;
                    p0 = p1;
                    p1 = tmp;
                }

                p0.sub(origin);
                p1.sub(origin);

                area += p0.cross(p1);
            }
        }

        // Reject the outer block (which is CCW) and zero-area blocks
        return area > EPSILON;
    }
}
