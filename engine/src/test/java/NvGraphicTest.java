import nv.core.AppendableGeometry;
import nv.core.Scene;
import nv.core.camera.NvCamera;
import nv.core.components.NvComp;
import nv.core.graphic.NvGraphic;
import nv.core.graphic.NvPixelGraphic;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("NvGraphic & NvPixelGraphic Unit Tests")
public class NvGraphicTest {

    private NvPixelGraphic graphic;

    @BeforeEach
    void setUp() {
        NvGraphic.camera = new NvCamera(0f, 0f, 1f);
        graphic = new NvPixelGraphic();
        graphic.initialize(1920f, 1080f, 0.1f, 0.2f, null);
    }

    @Test
    @DisplayName("drawRect emits 4 vertices and 6 indices with expected coordinates and color")
    void testDrawRectGeometry() {
        graphic.setTransparency(0.75f);
        graphic.drawRect(10f, 20f, 100f, 50f, 0.2f, 0.4f, 0.6f);

        Assertions.assertEquals(4 * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(6, graphic.getIndexCount());

        float[] v = graphic.getVerticesArray();
        // Vertex 0: (10, 20)
        Assertions.assertEquals(10f, v[0], 0.0001f);
        Assertions.assertEquals(20f, v[1], 0.0001f);
        Assertions.assertEquals(0.2f, v[2], 0.0001f);
        Assertions.assertEquals(0.4f, v[3], 0.0001f);
        Assertions.assertEquals(0.6f, v[4], 0.0001f);
        Assertions.assertEquals(0.75f, v[8], 0.0001f);

        // Vertex 2: (110, 70)
        int v2 = 2 * NvGraphic.FLOATS_PER_VERTEX;
        Assertions.assertEquals(110f, v[v2], 0.0001f);
        Assertions.assertEquals(70f, v[v2 + 1], 0.0001f);

        int[] idx = graphic.getIndices();
        Assertions.assertArrayEquals(new int[]{0, 1, 2, 2, 3, 0}, idx);
    }

    @Test
    @DisplayName("drawOval incremental rotation matches exact sin/cos positions")
    void testDrawOvalIncrementalRotation() {
        int accuracy = 64;
        float cx = 200f;
        float cy = 150f;
        float radius = 50f;

        graphic.drawOval(cx, cy, radius, accuracy, 1f, 0f, 0f);

        Assertions.assertEquals((accuracy + 1) * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(accuracy * 3, graphic.getIndexCount());

        float[] v = graphic.getVerticesArray();
        // Center vertex
        Assertions.assertEquals(cx, v[0], 0.0001f);
        Assertions.assertEquals(cy, v[1], 0.0001f);

        // Perimeter vertices should match exact cos/sin within tight float tolerance
        for (int i = 0; i < accuracy; i++) {
            double angle = i * (2.0 * Math.PI / accuracy);
            float expectedX = cx + (float) Math.cos(angle) * radius;
            float expectedY = cy + (float) Math.sin(angle) * radius;
            int offset = (i + 1) * NvGraphic.FLOATS_PER_VERTEX;
            Assertions.assertEquals(expectedX, v[offset], 0.01f, "Mismatch at vertex " + i + " X");
            Assertions.assertEquals(expectedY, v[offset + 1], 0.01f, "Mismatch at vertex " + i + " Y");
        }
    }

    @Test
    @DisplayName("drawRoundRect emits valid vertex and index counts and grows dynamic buffers")
    void testDrawRoundRectAndDynamicGrowth() {
        graphic.drawRoundRect(0f, 0f, 120f, 80f, 12f, 0.5f, 0.5f, 0.5f);

        int segments = 8;
        int expectedVerts = 4 + 4 * (segments + 1);
        int expectedIndices = 30 + 12 * segments;

        Assertions.assertEquals(expectedVerts * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(expectedIndices, graphic.getIndexCount());

        // Trigger larger oval after roundRect to verify dynamic buffer growth
        graphic.drawOval(10f, 10f, 20f, 128, 1f, 1f, 1f);
        Assertions.assertEquals((expectedVerts + 129) * NvGraphic.FLOATS_PER_VERTEX, graphic.getVertexFloatCount());
        Assertions.assertEquals(expectedIndices + 128 * 3, graphic.getIndexCount());
    }

    @Test
    @DisplayName("Batch mode produces identical vertices and indices to non-batch mode")
    void testBatchModeEquivalence() {
        NvPixelGraphic direct = new NvPixelGraphic();
        direct.initialize(1920f, 1080f, 0.1f, 0.2f, null);

        for (int i = 0; i < 50; i++) {
            direct.drawRect(i * 10f, i * 5f, 8f, 8f, 1f, 0f, 0f);
            direct.drawOval(i * 12f, 100f, 5f, 8, 0f, 1f, 0f);
        }

        graphic.beginBatch();
        for (int i = 0; i < 50; i++) {
            graphic.batchDrawRect(i * 10f, i * 5f, 8f, 8f, 1f, 0f, 0f);
            graphic.batchDrawOval(i * 12f, 100f, 5f, 8, 0f, 1f, 0f);
        }
        graphic.endBatch();

        Assertions.assertEquals(direct.getVertexFloatCount(), graphic.getVertexFloatCount());
        Assertions.assertEquals(direct.getIndexCount(), graphic.getIndexCount());
        Assertions.assertArrayEquals(direct.getVertices(), graphic.getVertices(), 0.0001f);
        Assertions.assertArrayEquals(direct.getIndices(), graphic.getIndices());
    }

    @Test
    @DisplayName("appendImageGeometry grows image buffers independently of normal geometry")
    void testAppendImageGeometryCapacityWithoutNormalGeometry() {
        class TestImageGraphic extends NvPixelGraphic {
            void pushLargeImage(int quads) {
                int vFloats = quads * 4 * FLOATS_PER_VERTEX;
                int iCount = quads * 6;
                float[] verts = new float[vFloats];
                int[] inds = new int[iCount];
                for (int q = 0; q < quads; q++) {
                    int base = q * 4;
                    int idx = q * 6;
                    inds[idx] = base;
                    inds[idx + 1] = base + 1;
                    inds[idx + 2] = base + 2;
                    inds[idx + 3] = base + 2;
                    inds[idx + 4] = base + 3;
                    inds[idx + 5] = base;
                }
                appendImageGeometry(verts, vFloats, inds, iCount);
            }
        }

        TestImageGraphic imgGraphic = new TestImageGraphic();
        imgGraphic.initialize(800f, 600f, 0.1f, 0.2f, null);

        // Normal vertexFloatCount is 0; pushing >1024 image indices must still grow image buffers cleanly
        imgGraphic.pushLargeImage(400);

        Assertions.assertEquals(0, imgGraphic.getVertexFloatCount());
        Assertions.assertEquals(400 * 4 * NvGraphic.FLOATS_PER_VERTEX, imgGraphic.getImageVertexFloatCount());
        Assertions.assertEquals(400 * 6, imgGraphic.getImageIndexCount());
    }

    @Test
    @DisplayName("applyTransformsToBatch rotates component vertices 90 degrees around pivot")
    void testApplyTransformsToBatchRotation() {
        NvComp comp = new NvComp(0f, 0f, 100f, 100f) {
            @Override public void drawIntern(NvGraphic g) {}
            @Override public void update(float dt) {}
        };
        TestHelper.attachDummyContext(comp);
        comp.setHUD(true);
        comp.rotation = 90f;
        comp.pivotX = 0.5f;
        comp.pivotY = 0.5f;

        graphic.setComponent(comp);
        int vStart = graphic.getVertexFloatCount();
        int iStart = graphic.getImageVertexFloatCount();
        graphic.drawRect(0f, 0f, 100f, 100f, 1f, 1f, 1f);
        graphic.applyTransformsToBatch(vStart, iStart);

        float[] v = graphic.getVerticesArray();
        // Top-left (0, 0) rotated +90 deg around (50, 50) -> (100, 0)
        Assertions.assertEquals(100f, v[0], 0.001f);
        Assertions.assertEquals(0f, v[1], 0.001f);
    }

    @Test
    @DisplayName("setTransparency clamps alpha to [0, 1] and resets on initialize")
    void testTransparencyClampingAndReset() {
        graphic.setTransparency(-0.5f);
        Assertions.assertEquals(0f, graphic.getTransparency(), 0.0001f);

        graphic.setTransparency(2.5f);
        Assertions.assertEquals(1f, graphic.getTransparency(), 0.0001f);

        graphic.setTransparency(0.4f);
        Assertions.assertEquals(0.4f, graphic.getTransparency(), 0.0001f);

        graphic.initialize(800f, 600f, 0.1f, 0.2f, null);
        Assertions.assertEquals(1f, graphic.getTransparency(), 0.0001f);
    }

    @Test
    @DisplayName("AppendableGeometry default slice append compacts oversized arrays correctly")
    void testAppendableGeometryDefaultSlice() {
        final int[] receivedSizes = new int[2];
        AppendableGeometry target = (verts, inds) -> {
            receivedSizes[0] = verts.length;
            receivedSizes[1] = inds.length;
        };

        float[] bigVerts = new float[100];
        int[] bigInds = new int[50];
        target.append(bigVerts, 36, bigInds, 6);

        Assertions.assertEquals(36, receivedSizes[0]);
        Assertions.assertEquals(6, receivedSizes[1]);
    }
}
