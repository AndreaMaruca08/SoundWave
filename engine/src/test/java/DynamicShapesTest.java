import nv.core.camera.NvCamera;
import nv.core.graphic.NvGraphic;
import nv.core.graphic.NvPixelGraphic;
import nv.utils.shapes.dynamic.DynamicCircle;
import nv.utils.shapes.dynamic.DynamicHexagon;
import nv.utils.shapes.dynamic.DynamicPentagon;
import nv.utils.shapes.dynamic.DynamicSquare;
import nv.utils.shapes.dynamic.DynamicTriangle;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Dynamic Shapes Unit Tests")
public class DynamicShapesTest {

    private NvPixelGraphic graphic;

    @BeforeEach
    void setUp() {
        NvGraphic.camera = new NvCamera(0f, 0f, 1f);
        graphic = new NvPixelGraphic();
        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
    }

    @Test
    @DisplayName("DynamicSquare emits 4 vertices and 6 indices")
    void testDynamicSquare() {
        DynamicSquare square = new DynamicSquare(10f, 20f, 40f, 60f);
        square.setRgb(0.1f, 0.2f, 0.3f);
        square.draw(graphic);

        Assertions.assertEquals(4 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(6, graphic.getIndexCount());
    }

    @Test
    @DisplayName("DynamicCircle emits 65 vertices and 192 indices (accuracy 64)")
    void testDynamicCircle() {
        DynamicCircle circle = new DynamicCircle(50f, 50f, 30);
        circle.setRgb(1f, 0f, 0f);
        circle.draw(graphic);

        Assertions.assertEquals(65 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(64 * 3, graphic.getIndexCount());
    }

    @Test
    @DisplayName("DynamicTriangle emits 3 vertices and 3 indices")
    void testDynamicTriangle() {
        DynamicTriangle tri = new DynamicTriangle(0f, 0f, 40f, 50f);
        tri.setRgb(0f, 1f, 0f);
        tri.draw(graphic);

        Assertions.assertEquals(3 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(3, graphic.getIndexCount());
    }

    @Test
    @DisplayName("DynamicPentagon and DynamicHexagon emit expected polygon geometry")
    void testDynamicPentagonAndHexagon() {
        DynamicPentagon pentagon = new DynamicPentagon(10f, 10f, 20);
        pentagon.draw(graphic);
        Assertions.assertEquals(6 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(5 * 3, graphic.getIndexCount());

        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
        DynamicHexagon hexagon = new DynamicHexagon(10f, 10f, 20);
        hexagon.draw(graphic);
        Assertions.assertEquals(7 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(6 * 3, graphic.getIndexCount());
    }
}
