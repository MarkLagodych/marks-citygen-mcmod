import java.util.ArrayList;
import org.markscitygen.lib.RoadGenerator;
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

    void genRoads() {
        var gen =
                new RoadGenerator.Builder(field)
                        .bounds(new Vec2(800, 600))
                        .maxPoints(1200)
                        .stepSize(0.01, 30.0)
                        .integrationTolerance(0.00001)
                        .minRoadLength(40.0)
                        .maxRoadLength(600)
                        .minGrowLength(0.1)
                        .crossingDistance(40.0)
                        .proximityThreshold(2.0)
                        .build();

        var time1 = System.nanoTime();

        roads = gen.generateRoads(30);

        var roadNet = gen.createRoadNet(roads);
        roads = roadNet.sections(); // FIXME remove this after debugging

        var time2 = System.nanoTime();
        System.out.println("Road generation time: " + (time2 - time1) * 1e-6 + " ms");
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
        strokeWeight(5);

        for (var road : roads) {
            stroke(randomColor());
            for (int i = 0; i < road.segmentCount(); i++) {
                var point = road.getPoint(i);
                var nextPoint = road.getPoint(i + 1);
                line((float) point.x, (float) point.y, (float) nextPoint.x, (float) nextPoint.y);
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
    }
}
