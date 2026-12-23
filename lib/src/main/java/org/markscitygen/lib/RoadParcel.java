package org.markscitygen.lib;

import java.util.ArrayList;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.core.Vec2;

public class RoadParcel {
    public ArrayList<DirectedRoadSection> directedSections = new ArrayList<>();

    Vec2 getSegmentDirection(
            ArrayList<Path2> sections, DirectedRoadSection directedSection, int segmentId) {

        var section = sections.get(directedSection.sectionId);
        var dir = section.getSegmentDirection(segmentId);

        if (directedSection.isReverse) {
            dir.flip();
        }

        return dir;
    }

    Vec2 getFirstSegmentDirection(ArrayList<Path2> sections, DirectedRoadSection directedSection) {
        var section = sections.get(directedSection.sectionId);
        var segmentId = directedSection.isReverse ? section.segmentCount() - 1 : 0;

        return getSegmentDirection(sections, directedSection, segmentId);
    }

    /// Returns true if the parcel is oriented clockwise, false otherwise.
    boolean isCW(ArrayList<Path2> sections) {
        var area = 0.0;

        var lastDir = getFirstSegmentDirection(sections, directedSections.get(0));

        for (int i = 0; i < directedSections.size(); i++) {

            var directedSection = directedSections.get(i);
            var section = sections.get(directedSection.sectionId);

            for (int segmentId = 0; segmentId < section.segmentCount(); segmentId++) {
                var dir = getSegmentDirection(sections, directedSection, segmentId);

                area += lastDir.cross(dir);
                lastDir = dir;
            }
        }

        return area > 0;
    }

    void invert() {
        for (var directedSection : directedSections) {
            directedSection.invert();
        }
    }

    void makeCW(ArrayList<Path2> sections) {
        if (!isCW(sections)) {
            invert();
        }
    }
}
