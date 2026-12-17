package net.yazloysasha.tfcrealworld.client.widget;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * A clipped, vertically scrollable viewport for option widgets produced by a
 * two-column grid layout. Child widgets keep their own coordinates inside the
 * viewport, so their normal rendering, tooltips and input handling still work.
 */
public class ScrollableOptionsPanel extends AbstractContainerWidget {

  private static final int SCROLLBAR_WIDTH = 6;
  private static final int SCROLLBAR_HIT_WIDTH = 9;
  private static final int SCROLLBAR_GUTTER = 10;
  private static final int SCROLL_STEP = 24;
  private static final int MIN_THUMB_HEIGHT = 16;

  private static final class Child {

    AbstractWidget widget;
    final int contentX;
    final int contentY;

    Child(AbstractWidget widget, int contentX, int contentY) {
      this.widget = widget;
      this.contentX = contentX;
      this.contentY = contentY;
    }
  }

  private final List<Child> entries = new ArrayList<>();
  private final List<AbstractWidget> children = new ArrayList<>();
  private final int contentHeight;
  private int scroll;
  private int maxScroll;
  private int centerOffset;
  private boolean draggingScrollbar;

  private ScrollableOptionsPanel(
    List<AbstractWidget> widgets,
    int panelX,
    int panelY,
    int panelWidth,
    int panelHeight,
    int initialScroll
  ) {
    super(
      panelX,
      panelY,
      panelWidth,
      panelHeight,
      Component.translatable("tfc_real_world.create_world.options")
    );
    int minX = Integer.MAX_VALUE;
    int minY = Integer.MAX_VALUE;
    int maxX = Integer.MIN_VALUE;
    int maxY = Integer.MIN_VALUE;
    for (AbstractWidget widget : widgets) {
      minX = Math.min(minX, widget.getX());
      minY = Math.min(minY, widget.getY());
      maxX = Math.max(maxX, widget.getX() + widget.getWidth());
      maxY = Math.max(maxY, widget.getY() + widget.getHeight());
    }
    this.contentHeight = Math.max(0, maxY - minY);
    for (AbstractWidget widget : widgets) {
      entries.add(
        new Child(widget, widget.getX() - minX, widget.getY() - minY)
      );
      children.add(widget);
    }
    this.scroll = Math.max(0, initialScroll);
    updateScrollMetrics();
  }

  public static ScrollableOptionsPanel create(
    List<AbstractWidget> widgets,
    int screenWidth,
    int viewportTop,
    int viewportBottom,
    int initialScroll
  ) {
    int minX = Integer.MAX_VALUE;
    int maxX = Integer.MIN_VALUE;
    for (AbstractWidget widget : widgets) {
      minX = Math.min(minX, widget.getX());
      maxX = Math.max(maxX, widget.getX() + widget.getWidth());
    }
    int contentWidth = Math.max(1, maxX - minX);
    int panelWidth = contentWidth + SCROLLBAR_GUTTER;
    int panelX = Math.max(2, (screenWidth - panelWidth) / 2);
    int panelY = viewportTop;
    int panelHeight = Math.max(24, viewportBottom - viewportTop);
    return new ScrollableOptionsPanel(
      widgets,
      panelX,
      panelY,
      panelWidth,
      panelHeight,
      initialScroll
    );
  }

  public int getScroll() {
    return scroll;
  }

  public void replaceWidget(AbstractWidget oldWidget, AbstractWidget newWidget) {
    for (Child entry : entries) {
      if (entry.widget == oldWidget) {
        newWidget.setWidth(oldWidget.getWidth());
        entry.widget = newWidget;
        int index = children.indexOf(oldWidget);
        if (index >= 0) {
          children.set(index, newWidget);
        }
        boolean wasFocused = getFocused() == oldWidget;
        if (wasFocused) {
          super.setFocused(null);
        }
        positionChild(entry);
        if (wasFocused) {
          setFocused(newWidget);
        }
        return;
      }
    }
    newWidget.setPosition(oldWidget.getX(), oldWidget.getY());
    newWidget.setWidth(oldWidget.getWidth());
    entries.add(
      new Child(
        newWidget,
        oldWidget.getX() - getX(),
        oldWidget.getY() - getY() + scroll - centerOffset
      )
    );
    children.add(newWidget);
  }

  private void updateScrollMetrics() {
    maxScroll = Math.max(0, contentHeight - height);
    centerOffset = maxScroll == 0
      ? Math.max(0, (height - contentHeight) / 2)
      : 0;
    scroll = Mth.clamp(scroll, 0, maxScroll);
    for (Child entry : entries) {
      positionChild(entry);
    }
  }

  private void positionChild(Child entry) {
    entry.widget.setX(getX() + entry.contentX);
    entry.widget.setY(getY() + centerOffset + entry.contentY - scroll);
  }

  private void setScroll(int value) {
    int clamped = Mth.clamp(value, 0, maxScroll);
    if (clamped != scroll) {
      scroll = clamped;
      for (Child entry : entries) {
        positionChild(entry);
      }
    }
  }

  private void scrollBy(double delta) {
    if (delta == 0.0) {
      return;
    }
    setScroll(scroll + (int) Math.round(delta));
  }

  private void ensureVisible(AbstractWidget widget) {
    int top = widget.getY() - getY();
    int bottom = top + widget.getHeight();
    if (top < 0) {
      setScroll(scroll + top);
    } else if (bottom > height) {
      setScroll(scroll + bottom - height);
    }
  }

  private boolean isOverScrollbar(double mouseX, double mouseY) {
    return (
      maxScroll > 0 &&
      mouseX >= getX() + width - SCROLLBAR_HIT_WIDTH &&
      mouseX < getX() + width &&
      mouseY >= getY() &&
      mouseY < getY() + height
    );
  }

  private void updateScrollFromMouse(double mouseY) {
    if (maxScroll <= 0) {
      return;
    }
    int trackTop = getY() + 2;
    int trackHeight = Math.max(1, height - 4);
    int thumbHeight = thumbHeight(trackHeight);
    int travel = Math.max(1, trackHeight - thumbHeight);
    double ratio = (mouseY - trackTop - thumbHeight / 2.0) / travel;
    setScroll(
      (int) Math.round(Mth.clamp(ratio, 0.0, 1.0) * maxScroll)
    );
  }

  private int thumbHeight(int trackHeight) {
    if (contentHeight <= 0) {
      return trackHeight;
    }
    int thumb = Math.round(
      trackHeight * (float) height / (float) contentHeight
    );
    return Mth.clamp(thumb, MIN_THUMB_HEIGHT, trackHeight);
  }

  @Override
  protected void renderWidget(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    graphics.enableScissor(getX(), getY(), getX() + width, getY() + height);
    for (Child entry : entries) {
      AbstractWidget widget = entry.widget;
      if (!widget.visible) {
        continue;
      }
      int top = widget.getY();
      int bottom = top + widget.getHeight();
      if (bottom <= getY() || top >= getY() + height) {
        continue;
      }
      widget.render(graphics, mouseX, mouseY, partialTick);
    }
    graphics.disableScissor();

    if (maxScroll > 0) {
      int trackX = getX() + width - SCROLLBAR_WIDTH - 2;
      int trackTop = getY() + 2;
      int trackHeight = Math.max(1, height - 4);
      int thumbHeight = thumbHeight(trackHeight);
      int travel = Math.max(0, trackHeight - thumbHeight);
      int thumbY =
        trackTop +
        (maxScroll == 0 ? 0 : Math.round(travel * (scroll / (float) maxScroll)));

      graphics.fill(
        trackX,
        trackTop,
        trackX + SCROLLBAR_WIDTH,
        trackTop + trackHeight,
        0x60202020
      );
      graphics.fill(
        trackX + 1,
        thumbY,
        trackX + SCROLLBAR_WIDTH - 1,
        thumbY + thumbHeight,
        0xFFB0B0B0
      );
    }
  }

  @Override
  public List<? extends GuiEventListener> children() {
    return children;
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (!isMouseOver(mouseX, mouseY)) {
      return false;
    }
    if (button == 0 && isOverScrollbar(mouseX, mouseY)) {
      draggingScrollbar = true;
      updateScrollFromMouse(mouseY);
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseDragged(
    double mouseX,
    double mouseY,
    int button,
    double dragX,
    double dragY
  ) {
    if (draggingScrollbar && button == 0) {
      updateScrollFromMouse(mouseY);
      return true;
    }
    return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    if (draggingScrollbar && button == 0) {
      draggingScrollbar = false;
      return true;
    }
    return super.mouseReleased(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseScrolled(
    double mouseX,
    double mouseY,
    double scrollX,
    double scrollY
  ) {
    if (!isMouseOver(mouseX, mouseY)) {
      return false;
    }
    if (maxScroll <= 0) {
      return false;
    }
    scrollBy(-scrollY * SCROLL_STEP);
    return true;
  }

  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
      scrollBy(-(height - SCROLL_STEP));
      return true;
    }
    if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
      scrollBy(height - SCROLL_STEP);
      return true;
    }
    if (keyCode == GLFW.GLFW_KEY_HOME) {
      setScroll(0);
      return true;
    }
    if (keyCode == GLFW.GLFW_KEY_END) {
      setScroll(maxScroll);
      return true;
    }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }

  @Override
  public void setFocused(@Nullable GuiEventListener listener) {
    super.setFocused(listener);
    if (listener instanceof AbstractWidget widget && children.contains(widget)) {
      ensureVisible(widget);
    }
  }

  @Override
  protected void updateWidgetNarration(NarrationElementOutput output) {
    GuiEventListener focused = getFocused();
    if (focused instanceof NarratableEntry narratable) {
      narratable.updateNarration(output.nest());
    } else {
      defaultButtonNarrationText(output);
    }
  }
}
