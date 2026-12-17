package net.yazloysasha.tfcrealworld.client.screen;

import net.yazloysasha.tfcrealworld.types.SpawnMode;
import net.yazloysasha.tfcrealworld.util.spawn.SpawnCity;
import org.jetbrains.annotations.Nullable;

/**
 * Pending option values captured before opening the separate city picker
 * screen. Returning to the TFC screen re-runs its {@code init()}, which would
 * otherwise reload every option from the global config and discard the
 * player's pending edits.
 */
public final class WorldCreationDraft {

  public String mapProfile;
  public SpawnMode spawnMode;
  public double spawnCenterLongitude;
  public double spawnCenterLatitude;
  public int spawnCenterX;
  public int spawnCenterZ;
  public int spawnDistance;
  public boolean canyonsNotVolcanic;
  public boolean flatBedrock;
  public boolean finiteContinents;
  public double continentalness;
  public double grassDensity;
  public double temperatureConstant;
  public double rainfallConstant;
  public int temperatureScale;
  public int rainfallScale;
  public int horizontalScale;
  public int verticalScale;
  public boolean continentFromMap;
  public boolean lakesFromMap;
  public boolean tectonicsFromMap;
  public boolean volcanoesFromMap;
  public boolean riversFromMap;
  public boolean climateFromMap;
  public boolean forceCustomSpawnCity;
  @Nullable
  public SpawnCity chosenSpawnCity;
}
