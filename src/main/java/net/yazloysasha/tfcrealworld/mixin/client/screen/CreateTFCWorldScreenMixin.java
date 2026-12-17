package net.yazloysasha.tfcrealworld.mixin.client.screen;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dries007.tfc.client.screen.CreateTFCWorldScreen;
import net.dries007.tfc.world.settings.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.yazloysasha.tfcrealworld.TFCRealWorld;
import net.yazloysasha.tfcrealworld.client.screen.SpawnCityScreen;
import net.yazloysasha.tfcrealworld.client.widget.ScrollableOptionsPanel;
import net.yazloysasha.tfcrealworld.config.TFCRealWorldConfig;
import net.yazloysasha.tfcrealworld.mixin.minecraft.client.gui.screens.ScreenAccessor;
import net.yazloysasha.tfcrealworld.types.SpawnMode;
import net.yazloysasha.tfcrealworld.util.profile.MapProfile;
import net.yazloysasha.tfcrealworld.util.profile.ProfileManager;
import net.yazloysasha.tfcrealworld.util.spawn.SpawnCity;
import net.yazloysasha.tfcrealworld.util.spawn.SpawnCityCatalog;
import net.yazloysasha.tfcrealworld.world.noise.png.BasePNGNoise;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(CreateTFCWorldScreen.class)
public class CreateTFCWorldScreenMixin {

  @Unique
  private OptionInstance<String> mapProfile;

  @Unique
  private OptionInstance<SpawnMode> spawnMode;

  @Unique
  private OptionInstance<Double> spawnCenterLongitude;

  @Unique
  private OptionInstance<Double> spawnCenterLatitude;

  @Shadow
  private OptionInstance<Integer> spawnCenterX;

  @Shadow
  private OptionInstance<Integer> spawnCenterZ;

  @Shadow
  private OptionInstance<Integer> spawnDistance;

  @Unique
  private OptionInstance<Boolean> canyonsNotVolcanic;

  @Shadow
  private OptionInstance<Boolean> flatBedrock;

  @Shadow
  private OptionInstance<Boolean> finiteContinents;

  @Shadow
  private OptionInstance<Double> continentalness;

  @Shadow
  private OptionInstance<Double> grassDensity;

  @Shadow
  private OptionInstance<Double> temperatureConstant;

  @Shadow
  private OptionInstance<Double> rainfallConstant;

  @Shadow
  private OptionInstance<Integer> temperatureScale;

  @Shadow
  private OptionInstance<Integer> rainfallScale;

  @Unique
  private OptionInstance<Integer> horizontalScale;

  @Unique
  private OptionInstance<Integer> verticalScale;

  @Unique
  private OptionInstance<Boolean> continentFromMap;

  @Unique
  private OptionInstance<Boolean> lakesFromMap;

  @Unique
  private OptionInstance<Boolean> tectonicsFromMap;

  @Unique
  private OptionInstance<Boolean> volcanoesFromMap;

  @Unique
  private OptionInstance<Boolean> riversFromMap;

  @Unique
  private OptionInstance<Boolean> climateFromMap;

  @Unique
  private AbstractWidget spawnModeWidget;

  @Unique
  private Button tfcrealworld$spawnCityButton;

  @Unique
  private @Nullable SpawnCity tfcrealworld$selectedSpawnCity;

  @Unique
  private boolean tfcrealworld$applyingSpawnCity;

  @Unique
  private @Nullable Draft tfcrealworld$draft;

  @Unique
  private ScrollableOptionsPanel tfcrealworld$optionsPanel;

  @Unique
  private int tfcrealworld$savedScroll;

  @Unique
  private AbstractWidget spawnCenterLongitudeWidget;

  @Unique
  private AbstractWidget spawnCenterLatitudeWidget;

  @Unique
  private AbstractWidget spawnCenterXWidget;

  @Unique
  private AbstractWidget spawnCenterZWidget;

  @Unique
  private AbstractWidget horizontalScaleWidget;

  @Unique
  private AbstractWidget verticalScaleWidget;

  @Unique
  private double scaleRatio = 2.0;

  @Unique
  private boolean updatingScales = false;

  @Unique
  private int tfcrealworld$optionsCount;

  @Unique
  private int tfcrealworld$kmOptionCount;

  @Unique
  private GridLayout.RowHelper tfcrealworld$rowHelper;

  /**
   * Option values captured before opening the (separate) city picker screen.
   * Returning to the TFC screen re-runs its {@code init()}, which would
   * otherwise reload every option from the global config and discard the
   * player's pending edits.
   */
  private static final class Draft {

    String mapProfile;
    SpawnMode spawnMode;
    double spawnCenterLongitude;
    double spawnCenterLatitude;
    int spawnCenterX;
    int spawnCenterZ;
    int spawnDistance;
    boolean canyonsNotVolcanic;
    boolean flatBedrock;
    boolean finiteContinents;
    double continentalness;
    double grassDensity;
    double temperatureConstant;
    double rainfallConstant;
    int temperatureScale;
    int rainfallScale;
    int horizontalScale;
    int verticalScale;
    boolean continentFromMap;
    boolean lakesFromMap;
    boolean tectonicsFromMap;
    boolean volcanoesFromMap;
    boolean riversFromMap;
    boolean climateFromMap;
    boolean forceCustomSpawnCity;
    @Nullable
    SpawnCity chosenSpawnCity;
  }

  @Unique
  private static String getCaption(String suffix) {
    return TFCRealWorld.MOD_ID + "." + suffix;
  }

  @Unique
  private static OptionInstance<Boolean> booleanOption(
    String caption,
    boolean defaultValue,
    Consumer<Boolean> onChange
  ) {
    return new OptionInstance<>(
      caption,
      OptionInstance.cachedConstantTooltip(
        Component.translatable(caption + ".tooltip")
      ),
      (text, value) ->
        value
          ? Component.translatable("options.on")
          : Component.translatable("options.off"),
      OptionInstance.BOOLEAN_VALUES,
      defaultValue,
      onChange
    );
  }

  @Unique
  private static OptionInstance<Double> doubleOption(
    String caption,
    double defaultValue,
    double min,
    double max,
    Consumer<Double> onChange
  ) {
    double range = max - min;
    return new OptionInstance<>(
      caption,
      OptionInstance.cachedConstantTooltip(
        Component.translatable(caption + ".tooltip")
      ),
      (text, value) ->
        Options.genericValueLabel(
          text,
          Component.literal(String.format("%.2f", value))
        ),
      OptionInstance.UnitDouble.INSTANCE.xmap(
        sliderValue -> min + sliderValue * range,
        value -> (value - min) / range
      ),
      Math.max(min, Math.min(max, defaultValue)),
      onChange
    );
  }

  @Unique
  private static <E extends Enum<E>> OptionInstance<E> enumOption(
    String caption,
    Class<E> enumClass,
    E defaultValue,
    Consumer<E> onChange
  ) {
    List<E> values = List.of(enumClass.getEnumConstants());

    Codec<E> codec = Codec.STRING.xmap(
      name -> {
        try {
          return Enum.valueOf(enumClass, name.toUpperCase());
        } catch (IllegalArgumentException e) {
          return defaultValue;
        }
      },
      value -> value.name().toLowerCase()
    );

    OptionInstance.Enum<E> enumValueSet = new OptionInstance.Enum<>(
      values,
      codec
    );

    return new OptionInstance<>(
      caption,
      OptionInstance.cachedConstantTooltip(
        Component.translatable(caption + ".tooltip")
      ),
      (text, value) ->
        Component.translatable(caption + "." + value.name().toLowerCase()),
      enumValueSet,
      defaultValue,
      onChange
    );
  }

  @Unique
  private OptionInstance<String> stringOptionWithProfileCallback(
    String caption,
    List<String> values,
    String defaultValue
  ) {
    Codec<String> codec = Codec.STRING.xmap(
      name -> values.contains(name) ? name : defaultValue,
      value -> value
    );

    OptionInstance.Enum<String> enumValueSet = new OptionInstance.Enum<>(
      values,
      codec
    );

    return new OptionInstance<>(
      caption,
      OptionInstance.cachedConstantTooltip(
        Component.translatable(caption + ".tooltip")
      ),
      (text, value) -> {
        MapProfile profile = ProfileManager.getProfile(value);
        String languageCode = Minecraft.getInstance().options.languageCode;
        String displayName = profile.getDisplayName(languageCode);
        return Component.literal(displayName);
      },
      enumValueSet,
      defaultValue,
      profileId -> applyProfileSpawnSettings(profileId)
    );
  }

  @Unique
  private void applyProfileSpawnSettings(String profileId) {
    MapProfile profile = ProfileManager.getProfile(profileId);

    double westEdge = profile.westEdgeLongitude();
    double eastEdge = profile.eastEdgeLongitude();
    double southEdge = profile.southEdgeLatitude();
    double northEdge = profile.northEdgeLatitude();

    spawnCenterLongitude = doubleOption(
      getCaption("create_world.spawn_center_longitude"),
      profile.spawnCenterLongitude(),
      westEdge,
      eastEdge,
      this::tfcrealworld$onCoordinateChanged
    );
    spawnCenterLatitude = doubleOption(
      getCaption("create_world.spawn_center_latitude"),
      profile.spawnCenterLatitude(),
      southEdge,
      northEdge,
      this::tfcrealworld$onCoordinateChanged
    );
    spawnCenterX.set(profile.getSpawnCenterX());
    spawnCenterZ.set(profile.getSpawnCenterZ());

    int profileHorizontalScale = profile.horizontalScale();
    int profileVerticalScale = profile.verticalScale();
    scaleRatio = (double) profileHorizontalScale / profileVerticalScale;

    updatingScales = true;
    try {
      horizontalScale.set(profileHorizontalScale);
      verticalScale.set(profileVerticalScale);
    } finally {
      updatingScales = false;
    }

    updateWidgets();
    tfcrealworld$detectSpawnCity();
  }

  @Unique
  private void tfcrealworld$onSpawnModeChanged(SpawnMode mode) {
    if (tfcrealworld$applyingSpawnCity) {
      return;
    }
    if (mode == SpawnMode.GEOGRAPHIC) {
      tfcrealworld$detectSpawnCity();
    } else {
      tfcrealworld$selectedSpawnCity = null;
      tfcrealworld$updateSpawnCityButton();
    }
  }

  @Unique
  private void tfcrealworld$onCoordinateChanged(Double value) {
    if (tfcrealworld$applyingSpawnCity) {
      return;
    }
    SpawnCity selected = tfcrealworld$selectedSpawnCity;
    if (
      selected != null &&
      (Math.abs(spawnCenterLongitude.get() - selected.longitude()) > 1.0e-4 ||
        Math.abs(spawnCenterLatitude.get() - selected.latitude()) > 1.0e-4)
    ) {
      tfcrealworld$selectedSpawnCity = null;
      tfcrealworld$updateSpawnCityButton();
    }
  }

  @Unique
  private void tfcrealworld$detectSpawnCity() {
    Draft draft = tfcrealworld$draft;
    if (draft != null && draft.forceCustomSpawnCity) {
      tfcrealworld$selectedSpawnCity = null;
      tfcrealworld$updateSpawnCityButton();
      return;
    }
    if (
      draft != null &&
      draft.chosenSpawnCity != null &&
      spawnMode.get() == SpawnMode.GEOGRAPHIC
    ) {
      tfcrealworld$selectedSpawnCity = draft.chosenSpawnCity;
      tfcrealworld$updateSpawnCityButton();
      return;
    }

    tfcrealworld$selectedSpawnCity = null;
    if (spawnMode.get() == SpawnMode.GEOGRAPHIC) {
      List<SpawnCity> cities = SpawnCityCatalog.forProfile(
        mapProfile.get(),
        Minecraft.getInstance().options.languageCode
      );
      tfcrealworld$selectedSpawnCity = SpawnCityCatalog.findMatching(
        cities,
        spawnCenterLongitude.get(),
        spawnCenterLatitude.get()
      );
    }
    tfcrealworld$updateSpawnCityButton();
  }

  @Unique
  private Component tfcrealworld$spawnCityButtonMessage() {
    Component cityName =
      tfcrealworld$selectedSpawnCity != null &&
      spawnMode.get() == SpawnMode.GEOGRAPHIC
        ? Component.literal(tfcrealworld$selectedSpawnCity.name())
        : Component.translatable(
            TFCRealWorld.MOD_ID + ".create_world.spawn_city.custom"
          );
    return Component.translatable(
      TFCRealWorld.MOD_ID + ".create_world.spawn_city",
      cityName
    );
  }

  @Unique
  private void tfcrealworld$updateSpawnCityButton() {
    if (tfcrealworld$spawnCityButton != null) {
      tfcrealworld$spawnCityButton.setMessage(
        tfcrealworld$spawnCityButtonMessage()
      );
    }
  }

  @Unique
  private Draft tfcrealworld$captureDraft() {
    Draft draft = new Draft();
    draft.mapProfile = mapProfile.get();
    draft.spawnMode = spawnMode.get();
    draft.spawnCenterLongitude = spawnCenterLongitude.get();
    draft.spawnCenterLatitude = spawnCenterLatitude.get();
    draft.spawnCenterX = spawnCenterX.get();
    draft.spawnCenterZ = spawnCenterZ.get();
    draft.spawnDistance = spawnDistance.get();
    draft.canyonsNotVolcanic = canyonsNotVolcanic.get();
    draft.flatBedrock = flatBedrock.get();
    draft.finiteContinents = finiteContinents.get();
    draft.continentalness = continentalness.get();
    draft.grassDensity = grassDensity.get();
    draft.temperatureConstant = temperatureConstant.get();
    draft.rainfallConstant = rainfallConstant.get();
    draft.temperatureScale = temperatureScale.get();
    draft.rainfallScale = rainfallScale.get();
    draft.horizontalScale = horizontalScale.get();
    draft.verticalScale = verticalScale.get();
    draft.continentFromMap = continentFromMap.get();
    draft.lakesFromMap = lakesFromMap.get();
    draft.tectonicsFromMap = tectonicsFromMap.get();
    draft.volcanoesFromMap = volcanoesFromMap.get();
    draft.riversFromMap = riversFromMap.get();
    draft.climateFromMap = climateFromMap.get();
    draft.chosenSpawnCity = tfcrealworld$selectedSpawnCity;
    draft.forceCustomSpawnCity = tfcrealworld$selectedSpawnCity == null;
    return draft;
  }

  @Unique
  private void tfcrealworld$openSpawnCityScreen() {
    tfcrealworld$draft = tfcrealworld$captureDraft();
    Minecraft minecraft = Minecraft.getInstance();
    minecraft.setScreen(
      new SpawnCityScreen(
        (CreateTFCWorldScreen) (Object) this,
        mapProfile.get(),
        tfcrealworld$selectedSpawnCity,
        this::tfcrealworld$chooseSpawnCity,
        this::tfcrealworld$chooseCustomSpawn
      )
    );
  }

  @Unique
  private void tfcrealworld$chooseSpawnCity(SpawnCity city) {
    Draft draft = tfcrealworld$draft;
    if (draft == null) {
      return;
    }
    MapProfile profile = ProfileManager.getProfile(draft.mapProfile);
    draft.spawnMode = SpawnMode.GEOGRAPHIC;
    draft.spawnCenterLongitude = Math.max(
      profile.westEdgeLongitude(),
      Math.min(profile.eastEdgeLongitude(), city.longitude())
    );
    draft.spawnCenterLatitude = Math.max(
      profile.southEdgeLatitude(),
      Math.min(profile.northEdgeLatitude(), city.latitude())
    );
    draft.chosenSpawnCity = city;
    draft.forceCustomSpawnCity = false;
  }

  @Unique
  private void tfcrealworld$chooseCustomSpawn() {
    Draft draft = tfcrealworld$draft;
    if (draft == null) {
      return;
    }
    draft.spawnMode = SpawnMode.GEOGRAPHIC;
    draft.chosenSpawnCity = null;
    draft.forceCustomSpawnCity = true;
  }

  @Unique
  private static OptionInstance<Integer> kmOptionWithCallback(
    String caption,
    int min,
    int max,
    int defaultValue,
    Consumer<Integer> callback
  ) {
    return new OptionInstance<>(
      caption,
      OptionInstance.cachedConstantTooltip(
        Component.translatable(caption + ".tooltip")
      ),
      (text, value) ->
        Options.genericValueLabel(
          text,
          Component.translatable(
            "tfc.settings.km",
            String.format("%.1f", value / 1000.0)
          )
        ),
      new OptionInstance.IntRange(min, max),
      defaultValue,
      callback
    );
  }

  @Unique
  private void updateVerticalScaleFromHorizontal(int newHorizontalScale) {
    if (updatingScales) return;
    updatingScales = true;
    try {
      int newVerticalScale = (int) Math.round(newHorizontalScale / scaleRatio);
      int minVertical = TFCRealWorldConfig.VERTICAL_SCALE.getMin();
      int maxVertical = TFCRealWorldConfig.VERTICAL_SCALE.getMax();

      newVerticalScale = Math.max(
        minVertical,
        Math.min(maxVertical, newVerticalScale)
      );

      if (verticalScale.get() != newVerticalScale) {
        verticalScale.set(newVerticalScale);
        updateWidget(verticalScaleWidget, verticalScale, widget ->
          verticalScaleWidget = widget
        );
      }
    } finally {
      updatingScales = false;
    }
  }

  @Unique
  private void updateHorizontalScaleFromVertical(int newVerticalScale) {
    if (updatingScales) return;
    updatingScales = true;
    try {
      int newHorizontalScale = (int) Math.round(newVerticalScale * scaleRatio);
      int minHorizontal = TFCRealWorldConfig.HORIZONTAL_SCALE.getMin();
      int maxHorizontal = TFCRealWorldConfig.HORIZONTAL_SCALE.getMax();

      newHorizontalScale = Math.max(
        minHorizontal,
        Math.min(maxHorizontal, newHorizontalScale)
      );

      if (horizontalScale.get() != newHorizontalScale) {
        horizontalScale.set(newHorizontalScale);
        updateWidget(horizontalScaleWidget, horizontalScale, widget ->
          horizontalScaleWidget = widget
        );
      }
    } finally {
      updatingScales = false;
    }
  }

  @Unique
  private void updateWidget(
    AbstractWidget currentWidget,
    OptionInstance<?> option,
    Consumer<AbstractWidget> setter
  ) {
    final CreateTFCWorldScreenAccessor accessor =
      (CreateTFCWorldScreenAccessor) (Object) this;

    AbstractWidget newWidget = accessor.tfcrealworld$invokeSmallButton(option);
    if (tfcrealworld$optionsPanel != null) {
      tfcrealworld$optionsPanel.replaceWidget(currentWidget, newWidget);
    } else {
      final ScreenAccessor screenAccessor = (ScreenAccessor) (Object) this;
      newWidget.setPosition(currentWidget.getX(), currentWidget.getY());
      newWidget.setWidth(currentWidget.getWidth());
      screenAccessor.tfcrealworld$invokeRemoveWidget(currentWidget);
      screenAccessor.tfcrealworld$invokeAddRenderableWidget(newWidget);
    }
    setter.accept(newWidget);
  }

  @Unique
  private void updateWidgets() {
    updateWidget(spawnCenterLongitudeWidget, spawnCenterLongitude, widget ->
      spawnCenterLongitudeWidget = widget
    );
    updateWidget(spawnCenterLatitudeWidget, spawnCenterLatitude, widget ->
      spawnCenterLatitudeWidget = widget
    );
    updateWidget(spawnCenterXWidget, spawnCenterX, widget ->
      spawnCenterXWidget = widget
    );
    updateWidget(spawnCenterZWidget, spawnCenterZ, widget ->
      spawnCenterZWidget = widget
    );
    updateWidget(horizontalScaleWidget, horizontalScale, widget ->
      horizontalScaleWidget = widget
    );
    updateWidget(verticalScaleWidget, verticalScale, widget ->
      verticalScaleWidget = widget
    );
  }

  @Inject(method = "init()V", at = @At("TAIL"))
  private void tfcrealworld$wrapOptionsInScrollPanel(CallbackInfo ci) {
    tfcrealworld$draft = null;
    if (tfcrealworld$optionsPanel != null) {
      tfcrealworld$savedScroll = tfcrealworld$optionsPanel.getScroll();
    }

    Screen screen = (Screen) (Object) this;
    List<GuiEventListener> screenChildren = new ArrayList<>(
      screen.children()
    );
    if (screenChildren.size() < 3) {
      return;
    }

    GuiEventListener doneListener = screenChildren.get(
      screenChildren.size() - 2
    );
    GuiEventListener cancelListener = screenChildren.get(
      screenChildren.size() - 1
    );
    if (
      !(doneListener instanceof Button doneButton) ||
      !(cancelListener instanceof Button cancelButton)
    ) {
      return;
    }

    List<AbstractWidget> optionWidgets = new ArrayList<>();
    for (int i = 0; i < screenChildren.size() - 2; i++) {
      if (screenChildren.get(i) instanceof AbstractWidget widget) {
        optionWidgets.add(widget);
      }
    }
    if (optionWidgets.isEmpty()) {
      return;
    }

    final ScreenAccessor screenAccessor = (ScreenAccessor) (Object) this;
    for (GuiEventListener child : screenChildren) {
      screenAccessor.tfcrealworld$invokeRemoveWidget(child);
    }

    int screenWidth = screen.width;
    int screenHeight = screen.height;
    int fixedWidth = Math.min(400, Math.max(100, screenWidth - 8));
    int cancelY = screenHeight - 24;
    int doneY = cancelY - 24;
    int viewportTop = 22;
    int viewportBottom = Math.max(viewportTop + 24, doneY - 6);

    doneButton.setWidth(fixedWidth);
    doneButton.setPosition((screenWidth - fixedWidth) / 2, doneY);
    cancelButton.setWidth(fixedWidth);
    cancelButton.setPosition((screenWidth - fixedWidth) / 2, cancelY);

    tfcrealworld$optionsPanel = ScrollableOptionsPanel.create(
      optionWidgets,
      screenWidth,
      viewportTop,
      viewportBottom,
      tfcrealworld$savedScroll
    );
    tfcrealworld$savedScroll = tfcrealworld$optionsPanel.getScroll();

    screenAccessor.tfcrealworld$invokeAddRenderableWidget(
      tfcrealworld$optionsPanel
    );
    screenAccessor.tfcrealworld$invokeAddRenderableWidget(doneButton);
    screenAccessor.tfcrealworld$invokeAddRenderableWidget(cancelButton);
  }

  @Inject(method = "init()V", at = @At("HEAD"))
  private void tfcrealworld$initAdditionalOptions(CallbackInfo ci) {
    tfcrealworld$kmOptionCount = 0;
    tfcrealworld$optionsCount = 0;

    Draft draft = tfcrealworld$draft;
    List<String> availableProfiles = ProfileManager.discoverProfiles();
    String defaultProfile =
      draft != null ? draft.mapProfile : TFCRealWorldConfig.MAP_PROFILE.get();
    if (!availableProfiles.contains(defaultProfile)) {
      defaultProfile = TFCRealWorldConfig.DEFAULT_MAP_PROFILE;
    }
    MapProfile initialProfile = ProfileManager.getProfile(defaultProfile);

    mapProfile = stringOptionWithProfileCallback(
      getCaption("create_world.map_profile"),
      availableProfiles,
      defaultProfile
    );
    spawnMode = enumOption(
      getCaption("create_world.spawn_mode"),
      SpawnMode.class,
      draft != null
        ? draft.spawnMode
        : TFCRealWorldConfig.SPAWN_MODE.get(),
      this::tfcrealworld$onSpawnModeChanged
    );
    spawnCenterLongitude = doubleOption(
      getCaption("create_world.spawn_center_longitude"),
      draft != null
        ? draft.spawnCenterLongitude
        : TFCRealWorldConfig.SPAWN_CENTER_LONGITUDE.get(),
      initialProfile.westEdgeLongitude(),
      initialProfile.eastEdgeLongitude(),
      this::tfcrealworld$onCoordinateChanged
    );
    spawnCenterLatitude = doubleOption(
      getCaption("create_world.spawn_center_latitude"),
      draft != null
        ? draft.spawnCenterLatitude
        : TFCRealWorldConfig.SPAWN_CENTER_LATITUDE.get(),
      initialProfile.southEdgeLatitude(),
      initialProfile.northEdgeLatitude(),
      this::tfcrealworld$onCoordinateChanged
    );
    canyonsNotVolcanic = OptionInstance.createBoolean(
      getCaption("create_world.canyons_not_volcanic"),
      draft != null
        ? draft.canyonsNotVolcanic
        : TFCRealWorldConfig.CANYONS_NOT_VOLCANIC.get(),
      value -> {}
    );

    int initialHorizontalScale =
      draft != null
        ? draft.horizontalScale
        : TFCRealWorldConfig.HORIZONTAL_SCALE.get();
    int initialVerticalScale =
      draft != null
        ? draft.verticalScale
        : TFCRealWorldConfig.VERTICAL_SCALE.get();
    scaleRatio = (double) initialHorizontalScale / initialVerticalScale;

    horizontalScale = kmOptionWithCallback(
      getCaption("create_world.horizontal_scale"),
      TFCRealWorldConfig.HORIZONTAL_SCALE.getMin(),
      TFCRealWorldConfig.HORIZONTAL_SCALE.getMax(),
      initialHorizontalScale,
      this::updateVerticalScaleFromHorizontal
    );
    verticalScale = kmOptionWithCallback(
      getCaption("create_world.vertical_scale"),
      TFCRealWorldConfig.VERTICAL_SCALE.getMin(),
      TFCRealWorldConfig.VERTICAL_SCALE.getMax(),
      initialVerticalScale,
      this::updateHorizontalScaleFromVertical
    );
    continentFromMap = booleanOption(
      getCaption("create_world.continent_from_map"),
      draft != null
        ? draft.continentFromMap
        : TFCRealWorldConfig.CONTINENT_FROM_MAP.get(),
      value -> {}
    );
    lakesFromMap = booleanOption(
      getCaption("create_world.lakes_from_map"),
      draft != null
        ? draft.lakesFromMap
        : TFCRealWorldConfig.LAKES_FROM_MAP.get(),
      value -> {}
    );
    tectonicsFromMap = booleanOption(
      getCaption("create_world.tectonics_from_map"),
      draft != null
        ? draft.tectonicsFromMap
        : TFCRealWorldConfig.TECTONICS_FROM_MAP.get(),
      value -> {}
    );
    volcanoesFromMap = booleanOption(
      getCaption("create_world.volcanoes_from_map"),
      draft != null
        ? draft.volcanoesFromMap
        : TFCRealWorldConfig.VOLCANOES_FROM_MAP.get(),
      value -> {}
    );
    riversFromMap = booleanOption(
      getCaption("create_world.rivers_from_map"),
      draft != null
        ? draft.riversFromMap
        : TFCRealWorldConfig.RIVERS_FROM_MAP.get(),
      value -> {}
    );
    climateFromMap = booleanOption(
      getCaption("create_world.climate_from_map"),
      draft != null
        ? draft.climateFromMap
        : TFCRealWorldConfig.CLIMATE_FROM_MAP.get(),
      value -> {}
    );

    tfcrealworld$detectSpawnCity();
  }

  @Inject(
    method = "init()V",
    at = @At(
      value = "INVOKE",
      target = "Lnet/dries007/tfc/client/screen/CreateTFCWorldScreen;smallButton(Lnet/minecraft/client/OptionInstance;)Lnet/minecraft/client/gui/components/AbstractWidget;",
      ordinal = 0,
      shift = At.Shift.BEFORE
    ),
    locals = LocalCapture.CAPTURE_FAILHARD
  )
  private void tfcrealworld$addAllOptionsInOrder(
    CallbackInfo ci,
    ChunkGenerator generator,
    Settings settings,
    GridLayout grid,
    GridLayout.RowHelper builder
  ) {
    final CreateTFCWorldScreenAccessor accessor =
      (CreateTFCWorldScreenAccessor) (Object) this;

    tfcrealworld$rowHelper = builder;

    Draft draft = tfcrealworld$draft;
    if (draft != null) {
      spawnCenterX.set(draft.spawnCenterX);
      spawnCenterZ.set(draft.spawnCenterZ);
      spawnDistance.set(draft.spawnDistance);
      flatBedrock.set(draft.flatBedrock);
      finiteContinents.set(draft.finiteContinents);
      continentalness.set(draft.continentalness);
      grassDensity.set(draft.grassDensity);
      temperatureConstant.set(draft.temperatureConstant);
      rainfallConstant.set(draft.rainfallConstant);
      temperatureScale.set(draft.temperatureScale);
      rainfallScale.set(draft.rainfallScale);
    }

    builder.addChild(accessor.tfcrealworld$invokeSmallButton(mapProfile));
    spawnModeWidget = accessor.tfcrealworld$invokeSmallButton(spawnMode);
    builder.addChild(spawnModeWidget);
    tfcrealworld$spawnCityButton = Button.builder(
      tfcrealworld$spawnCityButtonMessage(),
      button -> tfcrealworld$openSpawnCityScreen()
    )
      .width(400)
      .tooltip(
        Tooltip.create(
          Component.translatable(
            TFCRealWorld.MOD_ID + ".create_world.spawn_city.tooltip"
          )
        )
      )
      .build();
    builder.addChild(tfcrealworld$spawnCityButton, 2);
    spawnCenterLongitudeWidget = accessor.tfcrealworld$invokeSmallButton(
      spawnCenterLongitude
    );
    builder.addChild(spawnCenterLongitudeWidget);
    spawnCenterLatitudeWidget = accessor.tfcrealworld$invokeSmallButton(
      spawnCenterLatitude
    );
    builder.addChild(spawnCenterLatitudeWidget);
    spawnCenterXWidget = accessor.tfcrealworld$invokeSmallButton(spawnCenterX);
    builder.addChild(spawnCenterXWidget);
    spawnCenterZWidget = accessor.tfcrealworld$invokeSmallButton(spawnCenterZ);
    builder.addChild(spawnCenterZWidget);
    builder.addChild(accessor.tfcrealworld$invokeSmallButton(spawnDistance));
    builder.addChild(
      accessor.tfcrealworld$invokeSmallButton(canyonsNotVolcanic)
    );
    builder.addChild(accessor.tfcrealworld$invokeSmallButton(flatBedrock));
    builder.addChild(accessor.tfcrealworld$invokeSmallButton(finiteContinents));
    builder.addChild(accessor.tfcrealworld$invokeSmallButton(continentalness));
    builder.addChild(accessor.tfcrealworld$invokeSmallButton(grassDensity));
    builder.addChild(
      accessor.tfcrealworld$invokeSmallButton(temperatureConstant)
    );

    tfcrealworld$optionsCount = 0;
  }

  @Redirect(
    method = "init()V",
    at = @At(
      value = "INVOKE",
      target = "Lnet/dries007/tfc/client/screen/CreateTFCWorldScreen;kmOption(Ljava/lang/String;III)Lnet/minecraft/client/OptionInstance;"
    )
  )
  private OptionInstance<Integer> tfcrealworld$redirectKmOption(
    String caption,
    int min,
    int max,
    int defaultValue
  ) {
    tfcrealworld$kmOptionCount++;

    switch (tfcrealworld$kmOptionCount) {
      case 1:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          TFCRealWorldConfig.SPAWN_DISTANCE.getMin(),
          TFCRealWorldConfig.SPAWN_DISTANCE.getMax(),
          TFCRealWorldConfig.SPAWN_DISTANCE.get()
        );
      case 2:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          TFCRealWorldConfig.SPAWN_CENTER_X.getMin(),
          TFCRealWorldConfig.SPAWN_CENTER_X.getMax(),
          TFCRealWorldConfig.SPAWN_CENTER_X.get()
        );
      case 3:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          TFCRealWorldConfig.SPAWN_CENTER_Z.getMin(),
          TFCRealWorldConfig.SPAWN_CENTER_Z.getMax(),
          TFCRealWorldConfig.SPAWN_CENTER_Z.get()
        );
      case 4:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          TFCRealWorldConfig.TEMPERATURE_SCALE.getMin(),
          TFCRealWorldConfig.TEMPERATURE_SCALE.getMax(),
          TFCRealWorldConfig.TEMPERATURE_SCALE.get()
        );
      case 5:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          TFCRealWorldConfig.RAINFALL_SCALE.getMin(),
          TFCRealWorldConfig.RAINFALL_SCALE.getMax(),
          TFCRealWorldConfig.RAINFALL_SCALE.get()
        );
      default:
        return CreateTFCWorldScreenAccessor.tfcrealworld$invokeKmOption(
          caption,
          min,
          max,
          defaultValue
        );
    }
  }

  @Redirect(
    method = "init()V",
    at = @At(
      value = "INVOKE",
      target = "Lnet/dries007/tfc/client/screen/CreateTFCWorldScreen;smallButton(Lnet/minecraft/client/OptionInstance;)Lnet/minecraft/client/gui/components/AbstractWidget;"
    )
  )
  private AbstractWidget tfcrealworld$cancelOriginalSmallButton(
    CreateTFCWorldScreen instance,
    OptionInstance<?> option
  ) {
    tfcrealworld$optionsCount++;

    final CreateTFCWorldScreenAccessor accessor =
      (CreateTFCWorldScreenAccessor) (Object) this;

    switch (tfcrealworld$optionsCount) {
      case 1:
        return accessor.tfcrealworld$invokeSmallButton(rainfallConstant);
      case 2:
        return accessor.tfcrealworld$invokeSmallButton(temperatureScale);
      case 3:
        return accessor.tfcrealworld$invokeSmallButton(rainfallScale);
      case 4:
        horizontalScaleWidget = accessor.tfcrealworld$invokeSmallButton(
          horizontalScale
        );
        return horizontalScaleWidget;
      case 5:
        verticalScaleWidget = accessor.tfcrealworld$invokeSmallButton(
          verticalScale
        );
        return verticalScaleWidget;
      case 6:
        return accessor.tfcrealworld$invokeSmallButton(continentFromMap);
      case 7:
        return accessor.tfcrealworld$invokeSmallButton(lakesFromMap);
      case 8:
        return accessor.tfcrealworld$invokeSmallButton(tectonicsFromMap);
      case 9:
        return accessor.tfcrealworld$invokeSmallButton(volcanoesFromMap);
      case 10:
        return accessor.tfcrealworld$invokeSmallButton(riversFromMap);
      case 11:
        return accessor.tfcrealworld$invokeSmallButton(climateFromMap);
      default:
        return accessor.tfcrealworld$invokeSmallButton(option);
    }
  }

  @Inject(method = "applySettings()V", at = @At("TAIL"))
  private void tfcrealworld$applyAdditionalSettings(CallbackInfo ci) {
    String previousProfile = TFCRealWorldConfig.MAP_PROFILE.get();
    String newProfile = mapProfile.get();

    TFCRealWorldConfig.MAP_PROFILE.set(newProfile);
    TFCRealWorldConfig.SPAWN_MODE.set(spawnMode.get());
    TFCRealWorldConfig.SPAWN_CENTER_LONGITUDE.set(spawnCenterLongitude.get());
    TFCRealWorldConfig.SPAWN_CENTER_LATITUDE.set(spawnCenterLatitude.get());
    TFCRealWorldConfig.SPAWN_CENTER_X.set(spawnCenterX.get());
    TFCRealWorldConfig.SPAWN_CENTER_Z.set(spawnCenterZ.get());
    TFCRealWorldConfig.SPAWN_DISTANCE.set(spawnDistance.get());
    TFCRealWorldConfig.CANYONS_NOT_VOLCANIC.set(canyonsNotVolcanic.get());
    TFCRealWorldConfig.FLAT_BEDROCK.set(flatBedrock.get());
    TFCRealWorldConfig.FINITE_CONTINENTS.set(finiteContinents.get());
    TFCRealWorldConfig.CONTINENTALNESS.set(continentalness.get());
    TFCRealWorldConfig.GRASS_DENSITY.set(grassDensity.get());
    TFCRealWorldConfig.TEMPERATURE_CONSTANT.set(
      temperatureConstant.get() * 2.0 - 1.0
    );
    TFCRealWorldConfig.RAINFALL_CONSTANT.set(
      rainfallConstant.get() * 2.0 - 1.0
    );
    TFCRealWorldConfig.TEMPERATURE_SCALE.set(temperatureScale.get());
    TFCRealWorldConfig.RAINFALL_SCALE.set(rainfallScale.get());
    TFCRealWorldConfig.HORIZONTAL_SCALE.set(horizontalScale.get());
    TFCRealWorldConfig.VERTICAL_SCALE.set(verticalScale.get());
    TFCRealWorldConfig.CONTINENT_FROM_MAP.set(continentFromMap.get());
    TFCRealWorldConfig.LAKES_FROM_MAP.set(lakesFromMap.get());
    TFCRealWorldConfig.TECTONICS_FROM_MAP.set(tectonicsFromMap.get());
    TFCRealWorldConfig.VOLCANOES_FROM_MAP.set(volcanoesFromMap.get());
    TFCRealWorldConfig.RIVERS_FROM_MAP.set(riversFromMap.get());
    TFCRealWorldConfig.CLIMATE_FROM_MAP.set(climateFromMap.get());

    TFCRealWorldConfig.saveConfig();

    if (!newProfile.equals(previousProfile)) {
      BasePNGNoise.clearImageCache();
    }
  }
}
