package org.markscitygen.lib;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.core.Vec2;

/// @param sections
/// Unintersected road sections. A section ID is an index into this array.
/// Each section does not have to start/end at an intersection point,
/// but if it does, the intersection point must be the first/last point of the section.
///
/// @param connections
/// Intersection point -> IDs of the sections that start/end at that intersection point.
/// Sections are sorted clockwise around each intersection point.
public record RoadNet(ArrayList<Path2> sections, HashMap<Vec2, IntArrayList> connections) {}
