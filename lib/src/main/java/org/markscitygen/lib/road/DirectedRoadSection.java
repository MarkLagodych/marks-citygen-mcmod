package org.markscitygen.lib.road;

public record DirectedRoadSection(int sectionId, boolean isReverse) {
    public DirectedRoadSection inverted() {
        return new DirectedRoadSection(sectionId, !isReverse);
    }
}
