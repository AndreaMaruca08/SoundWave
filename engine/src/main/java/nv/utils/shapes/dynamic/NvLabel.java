package nv.utils.shapes.dynamic;

import nv.core.NvContext;
import nv.core.components.NvRgbComp;
import nv.core.graphic.NvGraphic;

public class NvLabel extends NvRgbComp {
    private String text = "";
    public NvLabel(float x, float y) {
        super(x, y, 0,0);
    }
    public void changeText(String newText){
        this.text = java.util.Objects.requireNonNull(newText);
        NvContext.markSceneDirty();
    }

    @Override
    public void drawIntern(NvGraphic g) {
        setW(g.getTextWidth(text));
        setH(g.getTextHeight(text));
        g.setRGB(r,this.g,b);
        g.drawText(text, 0,0);
    }

    @Override
    public void update(float dt) {

    }
}
