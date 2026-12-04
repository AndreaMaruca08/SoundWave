import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class ShaderResourcesTest {
    @Test
    void engineProvidesCompiledShaders() throws Exception {
        for (String name : new String[]{"shader.vert", "shader.frag", "texture.vert", "texture.frag", "postprocess.vert", "postprocess.frag"}) {
            try (InputStream source = nv.core.GraphicsPipeline.class.getResourceAsStream("/shaders/" + name);
                 InputStream compiled = nv.core.GraphicsPipeline.class.getResourceAsStream("/shaders/" + name + ".spv")) {
                assertNotNull(source, name);
                assertNotNull(compiled, name + ".spv");
                assertArrayEquals(new byte[]{3, 2, 35, 7}, compiled.readNBytes(4), name + ".spv");
            }
        }
    }
}
