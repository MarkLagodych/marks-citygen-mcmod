import java.util.ArrayList;
import org.markscitygen.lib.common.Path2;
import org.markscitygen.lib.common.Vec2;
import org.markscitygen.lib.road.RoadBlock;
import org.markscitygen.lib.road.RoadBlockFinder;
import org.markscitygen.lib.road.RoadGenerationParams;
import org.markscitygen.lib.road.RoadGenerator;
import org.markscitygen.lib.road.RoadNet;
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

    static final float ZOOM_FACTOR = 1.2f;
    float zoomX = 0;
    float zoomY = 0;
    float zoom = 1;

    boolean shouldRegenerateRoads = false;

    ArrayList<Path2> roads;
    ArrayList<Path2> sections;
    RoadNet roadNet;
    ArrayList<RoadBlock> blocks;

    boolean drawRoads = true;
    boolean drawRoadStarts = false;
    boolean drawBlocks = false;
    boolean drawCrossings = false;

    // AI-generated
    void diagnoseRoadNet(RoadNet roadNet) {
        var sections = roadNet.sections();
        var crossings = roadNet.crossings();
        var keys = new ArrayList<>(crossings.keySet());

        // 1. Check for NaN tip orderings & low-degree crossings
        for (var entry : crossings.entrySet()) {
            var pt = entry.getKey();
            var ids = entry.getValue();
            // Low-degree crossings appear quite frequently since we remove dead-ends in a hacky way
            // if (ids.size() < 3) {
            //     System.out.println(
            //             "Low-degree crossing (" + ids.size() + ") at " + pt + " sections=" +
            // ids);
            // }
            for (int id : ids) {
                var dir = sections.get(id).getTipDirection(pt);
                if (Double.isNaN(dir.getCWOrdering())) {
                    System.out.println(
                            "NaN CWOrdering at " + pt + " section " + id + " len=" + dir.length());
                }
            }
        }

        // 2. Check for split crossings (two crossing keys right on top of each other)
        for (int i = 0; i < keys.size(); i++) {
            for (int j = i + 1; j < keys.size(); j++) {
                if (keys.get(i).isCloseTo(keys.get(j), 1e-4)) {
                    System.out.println(
                            "Split crossing: "
                                    + keys.get(i)
                                    + " vs "
                                    + keys.get(j)
                                    + " dist="
                                    + keys.get(i).distanceTo(keys.get(j)));
                }
            }
        }

        record FreeTip(int sectionId, boolean isEnd, Vec2 pt) {}
        var freeTips = new ArrayList<FreeTip>();
        for (int id = 0; id < sections.size(); id++) {
            var s = sections.get(id);
            if (!crossings.containsKey(s.getPoint(0)))
                freeTips.add(new FreeTip(id, false, s.getPoint(0)));
            if (!crossings.containsKey(s.getLastPoint()))
                freeTips.add(new FreeTip(id, true, s.getLastPoint()));
        }
        for (int i = 0; i < freeTips.size(); i++) {
            for (int j = i + 1; j < freeTips.size(); j++) {
                var a = freeTips.get(i);
                var b = freeTips.get(j);
                if (a.pt().isCloseTo(b.pt(), 1e-4)) {
                    System.out.printf(
                            "Unjoined free tips at %s: sec %d (%s, len=%.3f) & sec %d (%s, len=%.3f) dist=%e%n",
                            a.pt(),
                            a.sectionId(),
                            a.isEnd() ? "end" : "start",
                            sections.get(a.sectionId()).totalLength(),
                            b.sectionId(),
                            b.isEnd() ? "end" : "start",
                            sections.get(b.sectionId()).totalLength(),
                            a.pt().distanceTo(b.pt()));
                }
            }
        }
    }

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
        params.loopCloseDistance = 2.0;

        var gen = new RoadGenerator(field, params);

        var startTime = System.nanoTime();

        roads = gen.generateRoads();

        roadNet = gen.createRoadNet();
        diagnoseRoadNet(roadNet);
        sections = roadNet.sections();

        var blockFinder = new RoadBlockFinder(roadNet);
        blocks = blockFinder.findBlocks();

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
        if (shouldRegenerateRoads) {
            genRoads();
            shouldRegenerateRoads = false;
        }

        translate(zoomX, zoomY);
        scale(zoom);

        background(0xff000000);
        fill(0xffffffff);

        if (drawRoads) {
            strokeCap(ROUND);
            stroke(0xffffffff);
            strokeWeight(5 / zoom);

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
            strokeWeight(12 / zoom);
            for (var road : roads) {
                var start = road.getPoint(0);
                point((float) start.x, (float) start.y);
            }
        }

        if (drawCrossings) {
            strokeCap(PROJECT);
            strokeWeight(7 / zoom);

            for (var entry : roadNet.crossings().entrySet()) {
                var crossingPoint = entry.getKey();

                for (var sectionId : entry.getValue()) {
                    var section = sections.get(sectionId);
                    var segmentDirection = section.getTipDirection(crossingPoint);

                    var dir = new Vec2(segmentDirection);
                    dir.normalize();
                    dir.mul(20.0 / zoom);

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

        if (drawBlocks) {
            strokeCap(SQUARE);
            strokeWeight(4 / zoom);
            for (var block : blocks) {
                var center = getBlockCenter(block);

                stroke(0xffffffff);
                strokeCap(ROUND);

                textSize(12 / zoom);
                var t = Integer.toString(block.directedSections.size());
                var w = textWidth(t);
                text(t, (float) center.x - w / 2, (float) center.y);

                strokeCap(SQUARE);

                pushMatrix();
                translate((float) center.x, (float) center.y);
                scale(0.7f);
                translate((float) -center.x, (float) -center.y);

                stroke(randomColor(0xaa));

                for (var directedSection : block.directedSections) {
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

    Vec2 getBlockCenter(RoadBlock block) {
        var center = new Vec2(0, 0);
        var count = 0;
        for (var directedSection : block.directedSections) {
            var section = sections.get(directedSection.sectionId());
            var p = section.getTipPoint(directedSection.isReverse());

            center.add(p);
            count++;
        }
        center.mul(1.0 / count);
        return center;
    }

    static int randomColor(int alpha) {
        int color = 0;
        do {
            color = (int) (Math.random() * 0xffffff);
        } while (luma(color) < 0.3); // Avoid dark colors
        return color | (alpha << 24);
    }

    static int randomColor() {
        return randomColor(0xff);
    }

    static float luma(int color) {
        // Rec. 601 luma
        float r = (float) ((color >> 16) & 0xff) / 0xff;
        float g = (float) ((color >> 8) & 0xff) / 0xff;
        float b = (float) (color & 0xff) / 0xff;
        return 0.299f * r + 0.587f * g + 0.114f * b;
    }

    @Override
    public void keyPressed() {
        // Update
        if (key == 'u') {
            redraw();
        }

        // Generate
        if (key == 'g') {
            shouldRegenerateRoads = true;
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

        // Blocks
        if (key == 'p') {
            drawBlocks = !drawBlocks;
            redraw();
        }

        // Crossings
        if (key == 'c') {
            drawCrossings = !drawCrossings;
            redraw();
        }

        if (key == '0') {
            zoom = 1;
            zoomX = 0;
            zoomY = 0;
            redraw();
        }
    }

    @Override
    public void mousePressed() {
        float k = 1;
        if (mouseButton == LEFT) {
            k = ZOOM_FACTOR;
        } else if (mouseButton == RIGHT) {
            k = 1 / ZOOM_FACTOR;
        } else {
            return;
        }

        zoomX = mouseX - (mouseX - zoomX) * k;
        zoomY = mouseY - (mouseY - zoomY) * k;

        zoom *= k;

        redraw();
    }
}
