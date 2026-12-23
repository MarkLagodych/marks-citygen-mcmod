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
    RoadNet roadNet;
    ArrayList<RoadParcel> parcels;
    boolean drawParcels = true;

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

        gen.generateRoads();

        roadNet = gen.createRoadNet();
        roads = roadNet.sections();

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

        stroke(0xffffffff);
        strokeWeight(1);

        for (var road : roads) {
            stroke(randomColor());
            for (int i = 0; i < road.segmentCount(); i++) {
                var point = road.getPoint(i);
                var nextPoint = road.getPoint(i + 1);
                line((float) point.x, (float) point.y, (float) nextPoint.x, (float) nextPoint.y);
            }
        }

        // stroke(0xffffffff);
        // strokeWeight(7);
        // for (var entry : roadNet.connectedSectionIds().entrySet()) {
        //     var intersectionPoint = entry.getKey();
        //     point((float) intersectionPoint.x, (float) intersectionPoint.y);

        //     for (var sectionId : entry.getValue()) {
        //         var section = roads.get(sectionId);
        //         var segmentDirection = section.getTipDirection(intersectionPoint);

        //         var cwOrdering = segmentDirection.getCWOrdering();
        //         stroke(0xff000000 | (int) ((cwOrdering + Math.PI) / (Math.PI * 2) * 0xff));

        //         var endPoint = new Vec2(segmentDirection);
        //         endPoint.normalize();
        //         endPoint.mul(20.0);
        //         endPoint.add(intersectionPoint);

        //         line(
        //                 (float) intersectionPoint.x,
        //                 (float) intersectionPoint.y,
        //                 (float) endPoint.x,
        //                 (float) endPoint.y);
        //     }
        // }

        if (drawParcels) {
            for (var parcel : parcels) {
                int color = 0xffff0000;
                stroke(color);
                strokeWeight(10);

                // pushMatrix();
                // translate((float) Math.random() * 5, (float) Math.random() * 5);

                int blue = 0x00;
                for (var directedSection : parcel.directedSections) {
                    var section = roads.get(directedSection.sectionId());

                    if (directedSection.isReverse()) {
                        section.reverse();
                    }

                    // pushMatrix();
                    // translate((float) Math.random() * 5, (float) Math.random() * 5);
                    for (int i = 0; i < section.segmentCount(); i++) {
                        var point = section.getPoint(i);
                        var nextPoint = section.getPoint(i + 1);

                        line(
                                (float) point.x,
                                (float) point.y,
                                (float) nextPoint.x,
                                (float) nextPoint.y);

                        blue += 20;
                        blue %= 256;
                        stroke((blue * 0x01010000));
                    }
                    // popMatrix();

                    if (directedSection.isReverse()) {
                        section.reverse();
                    }
                }

                // color(0xffffffff);

                // var firstDirectedSection = parcel.directedSections.get(0);
                // var firstSection = roads.get(firstDirectedSection.sectionId());
                // var origin = firstSection.getTipPoint(firstDirectedSection.isReverse());
                // point((float) origin.x, (float) origin.y);

                // popMatrix();
                break;
            }
        }
    }

    static int randomColor() {
        return (int) (Math.random() * 0xffffff) | 0xff000000;
    }

    @Override
    public void keyPressed() {
        if (key == 'g') {
            genRoads();
            redraw();
        }

        if (key == 't') {
            drawParcels = !drawParcels;
            redraw();
        }
    }
}
