package org.markscitygen.lib;

public class DirectedRoadSection {
    public int sectionId;
    public boolean isReverse;

    DirectedRoadSection(int sectionId, boolean isReverse) {
        this.sectionId = sectionId;
        this.isReverse = isReverse;
    }

    void invert() {
        isReverse = !isReverse;
    }

    DirectedRoadSection inverted() {
        return new DirectedRoadSection(sectionId, !isReverse);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof DirectedRoadSection)) return false;

        var o = (DirectedRoadSection) other;
        return sectionId == o.sectionId && isReverse == o.isReverse;
    }

    @Override
    public int hashCode() {
        return sectionId * 31 + (isReverse ? 1 : 0);
    }
}
