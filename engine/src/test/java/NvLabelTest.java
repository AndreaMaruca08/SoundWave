import nv.core.data.FontAtlas;
import nv.core.graphic.NvPixelGraphic;
import nv.utils.shapes.dynamic.NvLabel;
import org.junit.jupiter.api.Test;

import java.awt.Font;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NvLabelTest {
    @Test
    void sizesLabelUsingRenderedGlyphs() {
        FontAtlas atlas = new FontAtlas(new Font("SansSerif", Font.PLAIN, 20));
        FontAtlas largerAtlas = new FontAtlas(new Font("SansSerif", Font.PLAIN, 36));
        try {
            NvPixelGraphic graphic = new NvPixelGraphic();
            NvLabel label = new NvLabel(10, 20);
            graphic.initialize(800, 600, 0, 0, atlas);
            graphic.setComponent(label);
            label.drawIntern(graphic);
            assertEquals(0f, label.getW());
            assertEquals(0f, label.getH());

            label.changeText("Wi é");
            label.drawIntern(graphic);
            assertEquals(atlas.getGlyph('W').advance + atlas.getGlyph('i').advance
                    + atlas.getGlyph(' ').advance + atlas.getGlyph('é').advance, label.getW());
            assertEquals(atlas.getGlyph('W').height, label.getH());

            graphic.initialize(800, 600, 0, 0, largerAtlas);
            label.drawIntern(graphic);
            assertEquals(largerAtlas.getGlyph('W').advance + largerAtlas.getGlyph('i').advance
                    + largerAtlas.getGlyph(' ').advance + largerAtlas.getGlyph('é').advance, label.getW());
            assertEquals(largerAtlas.getGlyph('W').height, label.getH());

            label.changeText("");
            label.drawIntern(graphic);
            assertEquals(0f, label.getW());
            assertEquals(0f, label.getH());
        } finally {
            atlas.close();
            largerAtlas.close();
        }
    }
}