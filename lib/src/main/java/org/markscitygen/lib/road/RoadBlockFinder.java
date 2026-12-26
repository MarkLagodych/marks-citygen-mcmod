package org.markscitygen.lib.road;

import java.util.ArrayList;
import java.util.HashSet;

public final class RoadBlockFinder {
    final RoadNet roadNet;

    public RoadBlockFinder(RoadNet roadNet) {
        this.roadNet = roadNet;
    }

    public ArrayList<RoadBlock> findBlocks() {
        var blocks = new ArrayList<RoadBlock>();

        var toVisit = new HashSet<DirectedRoadSection>();
        for (int sectionId = 0; sectionId < roadNet.sections().size(); sectionId++) {
            toVisit.add(new DirectedRoadSection(sectionId, false));
            toVisit.add(new DirectedRoadSection(sectionId, true));
        }

        while (!toVisit.isEmpty()) {
            var block = new RoadBlock();

            var currentSection = toVisit.iterator().next();
            do {
                block.directedSections.add(currentSection);
                toVisit.remove(currentSection);

                currentSection = nextSection(currentSection);
            } while (toVisit.contains(currentSection));

            if (!block.isCW(roadNet.sections())) {
                continue;
            }

            blocks.add(block);
        }

        return blocks;
    }

    /// Can return a {@link DirectedRoadSection} with the same
    /// {@link DirectedRoadSection#sectionId()} for dead ends and loops.
    DirectedRoadSection nextSection(DirectedRoadSection current) {
        var section = roadNet.sections().get(current.sectionId());

        // forward = end tip, reverse = start tip
        var tip = section.getTipPoint(!current.isReverse());

        if (!roadNet.crossings().containsKey(tip)) {
            // Loop
            if (section.isClosed()) {
                return current;
            }

            // Dead end
            return current.inverted();
        }

        var connectedSectionIds = roadNet.crossings().get(tip);
        var index = connectedSectionIds.indexOf(current.sectionId());
        if (index == -1) {
            throw new RuntimeException(
                    "Current section ID not found in connected sections for tip point");
        }

        // Rotate the index.
        // Turning CW along the road results in CCW (-1) rotation around the crossing point.
        index += -1;
        index += connectedSectionIds.size();
        index %= connectedSectionIds.size();

        var nextSectionId = connectedSectionIds.getInt(index);

        var nextSection = roadNet.sections().get(nextSectionId);
        var nextIsReverse = nextSection.getLastPoint().equals(tip);
        return new DirectedRoadSection(nextSectionId, nextIsReverse);
    }
}
