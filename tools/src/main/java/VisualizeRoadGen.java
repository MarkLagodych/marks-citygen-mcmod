import java.util.ArrayList;
import org.markscitygen.lib.RoadGenerationParams;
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
        var params = new RoadGenerationParams();
        params.initialSeedCount = 30;
        params.field = field;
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

        var gen = new RoadGenerator(params);

        var time1 = System.nanoTime();

        roads = gen.generateRoads();

        var roadNet = gen.createRoadNet();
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
