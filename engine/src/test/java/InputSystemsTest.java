import nv.core.camera.NvCamera;
import nv.core.errors.ex.NvLogicEx;
import nv.core.graphic.NvGraphic;
import nv.core.graphic.NvPixelGraphic;
import nv.core.io.ClickSystem;
import nv.core.io.Clickable;
import nv.core.io.EmptyKeyboardListener;
import nv.core.io.HoverSystem;
import nv.core.io.Hoverable;
import nv.core.io.KeyboardListener;
import nv.core.io.KeyboardSystem;
import nv.utils.NvTextField;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;

@DisplayName("Input Systems & NvTextField Unit Tests")
public class InputSystemsTest {

    @BeforeEach
    void setUp() {
        NvGraphic.camera = new NvCamera(0f, 0f, 1f);
        KeyboardSystem.setKeyboardFocus(new EmptyKeyboardListener());
    }

    @Test
    @DisplayName("ClickSystem rejects non-Clickable components and accepts Clickable ones")
    void testClickSystemRegistration() {
        MockComp plain = new MockComp(0, 0, 10, 10);
        Assertions.assertThrows(NvLogicEx.class, () -> ClickSystem.addClickable(plain));

        class ClickableComp extends MockComp implements Clickable {
            ClickableComp() { super(0, 0, 10, 10); }
            @Override public void onClick(int x, int y) {}
            @Override public void onClickRelease(int x, int y) {}
        }

        ClickableComp clickable = new ClickableComp();
        Assertions.assertDoesNotThrow(() -> ClickSystem.addClickable(clickable));
        ClickSystem.removeClickable(clickable);
    }

    @Test
    @DisplayName("HoverSystem rejects non-Hoverable components and accepts Hoverable ones")
    void testHoverSystemRegistration() {
        MockComp plain = new MockComp(0, 0, 10, 10);
        Assertions.assertThrows(NvLogicEx.class, () -> HoverSystem.addHoverable(plain));

        class HoverableComp extends MockComp implements Hoverable {
            HoverableComp() { super(0, 0, 10, 10); }
        }

        HoverableComp hoverable = new HoverableComp();
        Assertions.assertDoesNotThrow(() -> HoverSystem.addHoverable(hoverable));
        HoverSystem.removeHoverable(hoverable);
    }

    @Test
    @DisplayName("KeyboardSystem updates focused listener")
    void testKeyboardSystemFocus() {
        KeyboardListener custom = new EmptyKeyboardListener();
        KeyboardSystem.setKeyboardFocus(custom);
        Assertions.assertSame(custom, KeyboardSystem.focused);
    }

    @Test
    @DisplayName("NvTextField manages text, cut, clear, and password mode")
    void testNvTextFieldTextOperations() {
        NvTextField field = new NvTextField(0, 0, 200, 40, Color.BLACK, Color.WHITE);
        Assertions.assertEquals("", field.getText());

        field.setText("secret");
        Assertions.assertEquals("secret", field.getText());

        field.changeVisibility(true);
        String cut = field.cut();
        Assertions.assertEquals("secret", cut);
        Assertions.assertEquals("", field.getText());

        field.setText("hello");
        field.clear();
        Assertions.assertEquals("", field.getText());
    }
}
