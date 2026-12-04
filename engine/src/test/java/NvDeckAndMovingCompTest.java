import nv.core.camera.NvCamera;
import nv.core.components.NvComp;
import nv.core.components.Vector2D;
import nv.core.graphic.NvGraphic;
import nv.core.graphic.NvPixelGraphic;
import nv.utils.NvDeck;
import nv.utils.NvMovingComp;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

@DisplayName("NvDeck & NvMovingComp Unit Tests")
public class NvDeckAndMovingCompTest {

    @BeforeEach
    void setUp() {
        NvGraphic.camera = new NvCamera(0f, 0f, 1f);
    }

    @Test
    @DisplayName("NvDeck cycles cards with next/previous wrap-around and adjusts coordinates")
    void testNvDeckNavigationAndAdjustment() {
        MockComp card1 = new MockComp(5, 10, 20, 20);
        MockComp card2 = new MockComp(15, 25, 20, 20);
        List<NvComp> cards = new ArrayList<>(List.of(card1, card2));

        NvDeck deck = new NvDeck(cards, 100f, 200f, 300f, 400f);

        Assertions.assertEquals(105f, card1.getX(), 0.0001f);
        Assertions.assertEquals(210f, card1.getY(), 0.0001f);
        Assertions.assertEquals(115f, card2.getX(), 0.0001f);
        Assertions.assertEquals(225f, card2.getY(), 0.0001f);

        Assertions.assertEquals(0, deck.getIndex());
        Assertions.assertSame(card1, deck.getActive());

        deck.next();
        Assertions.assertEquals(1, deck.getIndex());
        Assertions.assertSame(card2, deck.getActive());

        deck.next();
        Assertions.assertEquals(0, deck.getIndex());

        deck.previous();
        Assertions.assertEquals(1, deck.getIndex());

        MockComp card3 = new MockComp(0, 0, 10, 10);
        deck.addCard(card3);
        Assertions.assertEquals(100f, card3.getX(), 0.0001f);
        Assertions.assertEquals(200f, card3.getY(), 0.0001f);

        deck.removeCard(card3);
        Assertions.assertSame(card2, deck.getActive());
    }

    @Test
    @DisplayName("NvDeck delegates drawIntern and update to active card")
    void testNvDeckDelegation() {
        class TrackingComp extends MockComp {
            boolean updated;
            boolean drawn;
            TrackingComp() { super(0, 0, 50, 50); }
            @Override public void update(float dt) { updated = true; }
            @Override public void drawIntern(NvGraphic g) { drawn = true; }
        }
        TrackingComp card1 = new TrackingComp();
        TrackingComp card2 = new TrackingComp();
        NvDeck deck = new NvDeck(new ArrayList<>(List.of(card1, card2)), 0f, 0f, 50f, 50f);

        NvPixelGraphic g = new NvPixelGraphic();
        g.initialize(800f, 600f, 0.1f, 0.2f, null);

        deck.update(0.016f);
        Assertions.assertTrue(card1.updated);
        Assertions.assertFalse(card2.updated);

        deck.next();
        deck.drawIntern(g);
        Assertions.assertTrue(card2.drawn);
        Assertions.assertFalse(card1.drawn);
    }

    @Test
    @DisplayName("NvMovingComp updates position using velocity, acceleration, and direction")
    void testNvMovingCompMotion() {
        NvMovingComp comp = new NvMovingComp(0f, 0f, 10f, 10f, 100f, 0f, false, Vector2D.RIGHT) {
            @Override
            public void drawIntern(NvGraphic g) {}
        };
        TestHelper.attachDummyContext(comp);

        comp.setAccelerationX(50f);
        comp.update(1.0f);

        // velocityX becomes 150, direction.x = 1 -> x += 150
        Assertions.assertEquals(150f, comp.getX(), 0.0001f);
        Assertions.assertEquals(0f, comp.getY(), 0.0001f);
    }

    @Test
    @DisplayName("NvMovingComp applies gravity acceleration when followGravity is enabled")
    void testNvMovingCompGravity() {
        NvMovingComp comp = new NvMovingComp(0f, 0f, 10f, 10f, 0f, 0f, true, Vector2D.RIGHT) {
            @Override
            public void drawIntern(NvGraphic g) {}
        };
        TestHelper.attachDummyContext(comp);

        comp.update(1.0f);
        Assertions.assertTrue(comp.getY() > 0f, "Gravity should move component downward");
    }
}
