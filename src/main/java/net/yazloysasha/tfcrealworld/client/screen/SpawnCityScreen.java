package net.yazloysasha.tfcrealworld.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.yazloysasha.tfcrealworld.TFCRealWorld;
import net.yazloysasha.tfcrealworld.util.spawn.SpawnCity;
import net.yazloysasha.tfcrealworld.util.spawn.SpawnCityCatalog;
import org.jetbrains.annotations.Nullable;

/** Searchable picker for the named spawn cities available on a map profile. */
public class SpawnCityScreen extends Screen {

  private static final int LIST_WIDTH = 320;
  private static final int SEARCH_HEIGHT = 18;
  private static final int LIST_TOP = 54;
  private static final int CITY_ROW_HEIGHT = 24;
  private static final int BUTTON_WIDTH = 154;

  private final Screen parent;
  private final List<SpawnCity> allCities;
  private final List<SpawnCity> filteredCities = new ArrayList<>();
  private final Consumer<SpawnCity> onCitySelected;
  private final Runnable onCustomSelected;
  private final @Nullable SpawnCity currentCity;

  private EditBox searchBox;
  private CityList cityList;
  private int listLeft;

  public SpawnCityScreen(
    Screen parent,
    String profileId,
    @Nullable SpawnCity currentCity,
    Consumer<SpawnCity> onCitySelected,
    Runnable onCustomSelected
  ) {
    super(
      Component.translatable(TFCRealWorld.MOD_ID + ".spawn_city.title")
    );
    this.parent = parent;
    this.currentCity = currentCity;
    this.onCitySelected = onCitySelected;
    this.onCustomSelected = onCustomSelected;
    this.allCities = SpawnCityCatalog.forProfile(
      profileId,
      Minecraft.getInstance().options.languageCode
    );
    filteredCities.addAll(allCities);
  }

  @Override
  protected void init() {
    int contentWidth = Math.max(1, width - 16);
    int listWidth = Math.min(LIST_WIDTH, contentWidth);
    listLeft = (width - listWidth) / 2;
    int listTop = Math.min(LIST_TOP, Math.max(SEARCH_HEIGHT + 30, height - 100));
    int buttonsY = Math.max(listTop + 40, height - 32);
    int listHeight = Math.max(40, buttonsY - 10 - listTop);

    searchBox = new EditBox(
      font,
      listLeft,
      listTop - SEARCH_HEIGHT - 6,
      listWidth,
      SEARCH_HEIGHT,
      Component.translatable(TFCRealWorld.MOD_ID + ".spawn_city.search")
    );
    searchBox.setHint(
      Component.translatable(TFCRealWorld.MOD_ID + ".spawn_city.search")
    );
    searchBox.setMaxLength(64);
    searchBox.setResponder(this::applyFilter);
    addRenderableWidget(searchBox);
    setInitialFocus(searchBox);

    cityList = new CityList(
      minecraft,
      listWidth,
      listHeight,
      listTop,
      CITY_ROW_HEIGHT
    );
    cityList.setX(listLeft);
    cityList.replaceCities(filteredCities, currentCity);
    addRenderableWidget(cityList);

    int gap = contentWidth >= 40 ? 8 : 0;
    int buttonWidth = Math.max(
      1,
      Math.min(BUTTON_WIDTH, (contentWidth - gap) / 2)
    );
    int buttonsLeft = (width - (buttonWidth * 2 + gap)) / 2;
    addRenderableWidget(
      Button.builder(
        Component.translatable(
          TFCRealWorld.MOD_ID + ".spawn_city.custom"
        ),
        button -> {
          onCustomSelected.run();
          onClose();
        }
      )
        .bounds(buttonsLeft, buttonsY, buttonWidth, 20)
        .build()
    );
    addRenderableWidget(
      Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
        .bounds(buttonsLeft + buttonWidth + gap, buttonsY, buttonWidth, 20)
        .build()
    );
  }

  private void applyFilter(String query) {
    String needle = query == null
      ? ""
      : query.trim().toLowerCase(Locale.ROOT);
    filteredCities.clear();
    if (needle.isEmpty()) {
      filteredCities.addAll(allCities);
    } else {
      for (SpawnCity city : allCities) {
        if (
          city.name().toLowerCase(Locale.ROOT).contains(needle) ||
          city.id().toLowerCase(Locale.ROOT).contains(needle)
        ) {
          filteredCities.add(city);
        }
      }
    }
    if (cityList != null) {
      cityList.replaceCities(filteredCities, currentCity);
    }
  }

  private void selectCity(SpawnCity city) {
    onCitySelected.accept(city);
    onClose();
  }

  @Override
  public void onClose() {
    if (minecraft != null) {
      minecraft.setScreen(parent);
    }
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    renderBackground(graphics, mouseX, mouseY, partialTick);
    super.render(graphics, mouseX, mouseY, partialTick);
    graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
    if (filteredCities.isEmpty() && cityList != null) {
      graphics.drawCenteredString(
        font,
        Component.translatable(
          TFCRealWorld.MOD_ID + ".spawn_city.no_results"
        ),
        width / 2,
        cityList.getY() + 12,
        0xA0A0A0
      );
    }
  }

  private class CityList
    extends ObjectSelectionList<CityList.CityEntry>
  {

    CityList(
      Minecraft minecraft,
      int width,
      int height,
      int y,
      int itemHeight
    ) {
      super(minecraft, width, height, y, itemHeight);
      centerListVertically = false;
    }

    void replaceCities(
      List<SpawnCity> cities,
      @Nullable SpawnCity selected
    ) {
      clearEntries();
      for (SpawnCity city : cities) {
        addEntry(new CityEntry(city, city.equals(selected)));
      }
      setScrollAmount(0);
    }

    @Override
    public int getRowWidth() {
      return Math.max(1, width - 20);
    }

    class CityEntry extends ObjectSelectionList.Entry<CityEntry> {

      private final SpawnCity city;
      private final boolean selected;

      CityEntry(SpawnCity city, boolean selected) {
        this.city = city;
        this.selected = selected;
      }

      @Override
      public void render(
        GuiGraphics graphics,
        int index,
        int top,
        int left,
        int width,
        int height,
        int mouseX,
        int mouseY,
        boolean hovered,
        float partialTick
      ) {
        int textY = top + (height - 8) / 2;
        int color = selected ? 0xFF80FF80 : (hovered ? 0xFFFFFF : 0xE0E0E0);
        graphics.drawString(font, city.name(), left + 4, textY, color, false);

        String coords = String.format(
          Locale.ROOT,
          "%.2f, %.2f",
          city.longitude(),
          city.latitude()
        );
        graphics.drawString(
          font,
          coords,
          left + width - 4 - font.width(coords),
          textY,
          0xA0A0A0,
          false
        );
      }

      @Override
      public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
          selectCity(city);
          return true;
        }
        return false;
      }

      @Override
      public Component getNarration() {
        return Component.literal(city.name());
      }
    }
  }
}
