import java.util.ArrayList;
import org.markscitygen.lib.RoadGenerationParams;
import org.markscitygen.lib.RoadGenerator;
import org.markscitygen.lib.RoadNet;
import org.markscitygen.lib.RoadParcel;
import org.markscitygen.lib.RoadParcelFinder;
import org.markscitygen.lib.core.Path2;
import org.markscitygen.lib.core.Vec2;
import org.markscitygen.lib.tensorfield.RadialField2;
import org.markscitygen.lib.tensorfield.RectField2;
import org.markscitygen.lib.tensorfield.SumField2;
import processing.core.PApplet;

public class VisualizeRoadGen extends PApplet {
    public static void main(String[] args) {
        PApplet.main(VisualizeRoadGen.class, args);
    }

    public VisualizeRoadGen() {
        genRoads();
    }

    final SumField2 field =
            new SumField2.Builder()
                    .add(new RadialField2(new Vec2(200, 200)), new Vec2(200, 200), 100)
                    .add(new RadialField2(new Vec2(500, 300)), new Vec2(600, 300), 100)
                    .add(new RadialField2(new Vec2(600, 120)), new Vec2(600, 120), 70)
                    .add(new RectField2(Math.PI / 6, 0.5), new Vec2(0, 0), Double.POSITIVE_INFINITY)
                    .add(new RectField2(-Math.PI / 4, 0.5), new Vec2(400, 400), 150)
                    .build();

    ArrayList<Path2> roads;
    ArrayList<Path2> sections;
    RoadNet roadNet;
    ArrayList<RoadParcel> parcels;

    boolean drawRoads = true;
    boolean drawRoadStarts = false;
    boolean drawParcels = false;
    boolean drawCrossings = false;

    void genRoads() {
        var params = new RoadGenerationParams();
        params.initialSeedCount = 30;
        params.bounds = new Vec2(800, 600);
        params.maxPoints = 1200;
        params.minStepSize = 0.01;
        params.maxStepSize = 30.0;
        params.integrationTolerance = 0.00001;
        params.minRoadLength = 40.0;
        params.maxRoadLength = 600;
        params.minGrowLength = 0.1;
        params.crossingDistance = 40.0;
        params.proximityThreshold = 2.0;

        var gen = new RoadGenerator(field, params);

        var startTime = System.nanoTime();

        roads = gen.generateRoads();

        roadNet = gen.createRoadNet();
        sections = roadNet.sections();

        var parcelFinder = new RoadParcelFinder(roadNet);
        parcels = parcelFinder.findParcels();

        var endTime = System.nanoTime();
        System.out.println("Road generation time: " + (endTime - startTime) * 1e-6 + " ms");
    }

    @Override
    public void settings() {
        size(800, 600);
    }

    @Override
    public void setup() {
        surface.setTitle("Road gen");
        noLoop();
    }

    @Override
    public void draw() {
        background(0xff000000);
        fill(0xffffffff);

        if (drawRoads) {
            strokeCap(ROUND);
            stroke(0xffffffff);
            strokeWeight(5);

            for (var road : sections) {
                stroke(randomColor());
                for (int i = 0; i < road.segmentCount(); i++) {
                    var point = road.getPoint(i);
                    var nextPoint = road.getPoint(i + 1);
                    line(
                            (float) point.x,
                            (float) point.y,
                            (float) nextPoint.x,
                            (float) nextPoint.y);
                }
            }
        }

        if (drawRoadStarts) {
            strokeCap(ROUND);
            stroke(0xaaff0000);
            strokeWeight(12);
            for (var road : roads) {
                var start = road.getPoint(0);
                point((float) start.x, (float) start.y);
            }
        }

        if (drawCrossings) {
            strokeCap(PROJECT);
            strokeWeight(7);

            for (var entry : roadNet.crossings().entrySet()) {
                var crossingPoint = entry.getKey();

                for (var sectionId : entry.getValue()) {
                    var section = sections.get(sectionId);
                    var segmentDirection = section.getTipDirection(crossingPoint);

                    var dir = new Vec2(segmentDirection);
                    dir.normalize();
                    dir.mul(20.0);

                    var endPoint = new Vec2(crossingPoint);
                    endPoint.add(dir);

                    stroke(0xaa0055ff);
                    line(
                            (float) crossingPoint.x,
                            (float) crossingPoint.y,
                            (float) endPoint.x,
                            (float) endPoint.y);
                }

                stroke(0xaa000000);
                point((float) crossingPoint.x, (float) crossingPoint.y);
            }
        }

        if (drawParcels) {
            strokeCap(SQUARE);
            strokeWeight(4);
            for (var parcel : parcels) {
                var center = getParcelCenter(parcel);

                stroke(0xffffffff);
                strokeCap(ROUND);
                point((float) center.x, (float) center.y);
                strokeCap(SQUARE);

                pushMatrix();
                translate((float) center.x, (float) center.y);
                scale(0.7f);
                translate((float) -center.x, (float) -center.y);

                stroke(randomColor(0xaa));

                for (var directedSection : parcel.directedSections) {
                    var section = sections.get(directedSection.sectionId());

                    if (directedSection.isReverse()) {
                        section.reverse();
                    }

                    for (int i = 0; i < section.segmentCount(); i++) {
                        var point = section.getPoint(i);
                        var nextPoint = section.getPoint(i + 1);

                        line(
                                (float) point.x,
                                (float) point.y,
                                (float) nextPoint.x,
                                (float) nextPoint.y);
                    }

                    if (directedSection.isReverse()) {
                        section.reverse();
                    }
                }

                popMatrix();
            }
        }
    }

    Vec2 getParcelCenter(RoadParcel parcel) {
        var center = new Vec2(0, 0);
        var count = 0;
        for (var directedSection : parcel.directedSections) {
            var section = sections.get(directedSection.sectionId());
            var p = section.getTipPoint(directedSection.isReverse());

            center.add(p);
            count++;
        }
        center.mul(1.0 / count);
        return center;
    }

    static int randomColor(int alpha) {
        return (int) (Math.random() * 0xffffff) | (alpha << 24);
    }

    static int randomColor() {
        return randomColor(0xff);
    }

    @Override
    public void keyPressed() {
        // Update
        if (key == 'u') {
            redraw();
        }

        // Generate
        if (key == 'g') {
            genRoads();
            redraw();
        }

        // Roads
        if (key == 'r') {
            drawRoads = !drawRoads;
            redraw();
        }

        // Starts
        if (key == 's') {
            drawRoadStarts = !drawRoadStarts;
            redraw();
        }

        // Parcels
        if (key == 'p') {
            drawParcels = !drawParcels;
            redraw();
        }

        // Crossings
        if (key == 'c') {
            drawCrossings = !drawCrossings;
            redraw();
        }
    }
}
