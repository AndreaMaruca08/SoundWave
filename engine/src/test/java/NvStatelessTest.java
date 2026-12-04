import nv.core.camera.NvCamera;
import nv.core.graphic.NvGraphic;
import nv.core.graphic.NvPixelGraphic;
import nv.utils.shapes.statics.StaticCircle;
import nv.utils.shapes.statics.StaticHexagon;
import nv.utils.shapes.statics.StaticPentagon;
import nv.utils.shapes.statics.StaticSquare;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("NvStateless & Static Shapes Unit Tests")
public class NvStatelessTest {

    private NvPixelGraphic graphic;

    @BeforeEach
    void setUp() {
        NvGraphic.camera = new NvCamera(0f, 0f, 1f);
        TestHelper.attachCameraContext(NvGraphic.camera, 1920, 1080);
        graphic = new NvPixelGraphic();
        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
    }

    @Test
    @DisplayName("StaticSquare caches geometry on first draw and reuses it without rebuilding")
    void testStaticSquareCachingAndInvalidate() {
        StaticSquare square = new StaticSquare(10f, 20f, 50f, 60f);
        TestHelper.attachDummyContext(square);
        square.setRGB(0.2f, 0.4f, 0.8f);

        Assertions.assertFalse(square.initialized);
        square.draw(graphic);
        Assertions.assertTrue(square.initialized);
        Assertions.assertEquals(4 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(6, graphic.getIndexCount());

        // Second draw on fresh graphic appends cached geometry
        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
        square.draw(graphic);
        Assertions.assertEquals(4 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());

        // Invalidate resets initialized flag and clears cached counts
        square.invalidate();
        Assertions.assertFalse(square.initialized);

        square.setRGB(1f, 0f, 0f);
        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
        square.draw(graphic);
        Assertions.assertTrue(square.initialized);
        Assertions.assertEquals(1f, graphic.getVerticesArray()[2], 0.0001f);
    }

    @Test
    @DisplayName("StaticCircle grows initial small NvStateless buffers cleanly")
    void testStaticCircleBufferGrowth() {
        StaticCircle circle = new StaticCircle(100f, 100f, 40f);
        TestHelper.attachDummyContext(circle);
        circle.setRGB(0f, 1f, 0f);

        circle.draw(graphic);

        // Default drawOval accuracy = 16 -> 17 vertices, 48 indices
        Assertions.assertTrue(circle.initialized);
        Assertions.assertEquals(17 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(16 * 3, graphic.getIndexCount());
    }

    @Test
    @DisplayName("StaticPentagon and StaticHexagon emit expected vertex and index counts")
    void testStaticPentagonAndHexagon() {
        StaticPentagon pentagon = new StaticPentagon(50f, 50f, 25f);
        StaticHexagon hexagon = new StaticHexagon(150f, 150f, 25f);
        TestHelper.attachDummyContext(pentagon);
        TestHelper.attachDummyContext(hexagon);

        pentagon.draw(graphic);
        Assertions.assertEquals(6 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(5 * 3, graphic.getIndexCount());

        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
        hexagon.draw(graphic);
        Assertions.assertEquals(7 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(6 * 3, graphic.getIndexCount());
    }

    @Test
    @DisplayName("NvStateless skips draw when outside camera frustum")
    void testStaticShapeFrustumCulling() {
        StaticSquare offscreen = new StaticSquare(5000f, 5000f, 50f, 50f);
        TestHelper.attachDummyContext(offscreen);

        offscreen.draw(graphic);

        Assertions.assertFalse(offscreen.initialized);
        Assertions.assertEquals(0, graphic.getVertexFloatCount());
        Assertions.assertEquals(0, graphic.getIndexCount());
    }
}
