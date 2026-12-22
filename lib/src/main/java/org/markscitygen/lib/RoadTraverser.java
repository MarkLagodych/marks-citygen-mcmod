package org.markscitygen.lib;

import org.markscitygen.lib.core.Vec2;

/// @param sectionId Start section ID.
/// @param tipPoint Start tip point. Must be the first or last point of the section.
/// Does not have to be an intersection point.
public record RoadTraverser(RoadNet roadNet, int sectionId, Vec2 tipPoint) {

    // TODO we can't just return a marker straight away because the sign really depends
    // on the "inward" direction and not the order of sections in a parcel.

    // /// @return
    // int sectionMarker() {
    //     var section = roadNet.sections()[sectionId];

    //     if (tipPoint.equals(section.getPoint(0))) {
    //         return sectionId;
    //     }

    //     return -sectionId;
    // }

    // void next() {}
}
