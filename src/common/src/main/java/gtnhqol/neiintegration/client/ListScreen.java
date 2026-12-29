package gtnhqol.neiintegration.client;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A title, a scrolling column of rows with Forge's scroll bar beside it and a bar of buttons at the bottom: the shape of
 * Forge's GuiConfig, built from vanilla widgets.
 */
abstract class ListScreen extends Screen {

    static final int ROW = 22;
    static final int TOP = 30;

    final Screen parent;
    private int first;
    private boolean dragging;

    ListScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    abstract int rows();

    /** Adds the widgets of one row, whose top is at y. */
    abstract void row(int index, int y);

    /** Adds the bottom bar, whose top is at y. */
    abstract void bar(int y);

    private int visible() {
        return Math.max(1, (height - TOP - 36) / ROW);
    }

    @Override
    protected void init() {
        label(title, (width - font.width(title)) / 2, 10);
        first = Math.max(0, Math.min(first, rows() - visible()));
        for (int i = 0; i < visible() && first + i < rows(); i++) row(first + i, TOP + i * ROW);
        bar(height - 28);
    }

    StringWidget label(Component text, int x, int y) {
        return addRenderableWidget(new StringWidget(x, y, font.width(text), 9, text, font));
    }

    <T extends AbstractWidget> T add(T widget) {
        return addRenderableWidget(widget);
    }

    Button button(Component text, int x, int y, int w, Consumer<Button> press) {
        return addRenderableWidget(Button.builder(text, press::accept).bounds(x, y, w, 20).build());
    }

    /** The two small buttons Forge's GuiConfig puts after each row: undo the change, and reset to the default. */
    void undoAndReset(int x, int y, boolean changed, boolean notDefault, Runnable undo, Runnable reset) {
        button(Component.literal("\u21B6"), x, y, 20, b -> {
            undo.run();
            rebuildWidgets();
        }).active = changed;
        button(Component.literal("\u2604"), x + 21, y, 20, b -> {
            reset.run();
            rebuildWidgets();
        }).active = notDefault;
    }

    private boolean scroll(double amount) {
        return scrollTo(first - (int) Math.signum(amount));
    }

    private boolean scrollTo(int row) {
        int next = Math.max(0, Math.min(row, rows() - visible()));
        if (next == first) return false;
        first = next;
        rebuildWidgets();
        return true;
    }

    private int barX() {
        return Math.min(width / 2 + 160, width - 6); // still on screen when the window is 320 wide
    }

    private int barHeight() {
        return visible() * ROW - 2;
    }

    private boolean onBar(double x, double y) {
        return rows() > visible() && x >= barX() && x < barX() + 6 && y >= TOP && y < TOP + barHeight();
    }

    /** The thumb's middle follows the mouse. */
    private void drag(double y) {
        int thumb = barHeight() * visible() / rows();
        double at = (y - TOP - thumb / 2.0) / Math.max(1, barHeight() - thumb);
        scrollTo((int) Math.round(at * (rows() - visible())));
    }

    //#if <=1.21.1
    private void scrollBar(GuiGraphics g) {
    //#else
    private void scrollBar(GuiGraphicsExtractor g) {
    //#endif
        if (rows() <= visible()) return;
        int x = barX();
        int thumb = barHeight() * visible() / rows();
        int y = TOP + (barHeight() - thumb) * first / (rows() - visible());
        g.fill(x, TOP, x + 6, TOP + barHeight(), 0xFF000000);
        g.fill(x, y, x + 6, y + thumb, 0xFF808080);
        g.fill(x, y, x + 5, y + thumb - 1, 0xFFC0C0C0);
    }

    //#if 1.20.1
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return scroll(delta) || super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        scrollBar(g);
    }
    //#else
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scroll(scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    //#endif

    //#if 1.21.1
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        scrollBar(g);
    }
    //#elif >=26.4
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        scrollBar(g);
    }
    //#elif >=26.1.2
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        scrollBar(g);
    }
    //#endif

    //#if <=1.21.1
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        dragging = button == 0 && onBar(x, y);
        if (dragging) drag(y);
        return dragging || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) drag(y);
        return dragging || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }
    //#else
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        dragging = event.button() == InputConstants.MOUSE_BUTTON_LEFT && onBar(event.x(), event.y());
        if (dragging) drag(event.y());
        return dragging || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) drag(event.y());
        return dragging || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }
    //#endif

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
