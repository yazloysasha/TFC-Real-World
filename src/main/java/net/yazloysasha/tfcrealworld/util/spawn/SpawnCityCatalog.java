package net.yazloysasha.tfcrealworld.util.spawn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.yazloysasha.tfcrealworld.util.geography.GeographyManager;
import net.yazloysasha.tfcrealworld.util.geography.GeographyNode;
import net.yazloysasha.tfcrealworld.util.profile.MapProfile;
import net.yazloysasha.tfcrealworld.util.profile.ProfileManager;
import org.jetbrains.annotations.Nullable;

/** Builds the spawn city list for a map profile from the geography waypoints. */
public final class SpawnCityCatalog {

  private static final double MATCH_EPSILON = 1.0e-4;

  private SpawnCityCatalog() {}

  public static List<SpawnCity> forProfile(
    String profileId,
    String languageCode
  ) {
    MapProfile profile = ProfileManager.getProfile(profileId);
    List<SpawnCity> cities = new ArrayList<>();

    for (GeographyNode node : GeographyManager.allWaypoints()) {
      if (node.longitude() == null || node.latitude() == null) {
        continue;
      }
      double rawLongitude = node.longitude();
      double latitude = node.latitude();
      if (
        !Double.isFinite(rawLongitude) || !Double.isFinite(latitude)
      ) {
        continue;
      }

      Double longitude = fitLongitude(
        rawLongitude,
        profile.westEdgeLongitude(),
        profile.eastEdgeLongitude()
      );
      if (
        longitude == null ||
        latitude < profile.southEdgeLatitude() ||
        latitude > profile.northEdgeLatitude()
      ) {
        continue;
      }

      cities.add(
        new SpawnCity(
          node.ref(),
          node.getTitle(languageCode),
          longitude,
          latitude
        )
      );
    }

    cities.sort(
      Comparator.comparing(
        SpawnCity::name,
        String.CASE_INSENSITIVE_ORDER
      ).thenComparing(SpawnCity::id)
    );
    return cities;
  }

  @Nullable
  public static SpawnCity findMatching(
    List<SpawnCity> cities,
    double longitude,
    double latitude
  ) {
    for (SpawnCity city : cities) {
      if (
        Math.abs(city.longitude() - longitude) <= MATCH_EPSILON &&
        Math.abs(city.latitude() - latitude) <= MATCH_EPSILON
      ) {
        return city;
      }
    }
    return null;
  }

  @Nullable
  private static Double fitLongitude(
    double longitude,
    double west,
    double east
  ) {
    double mid = (west + east) / 2.0;
    Double best = null;
    double bestDist = Double.POSITIVE_INFINITY;

    for (int k = -2; k <= 2; k++) {
      double candidate = longitude + 360.0 * k;
      if (candidate >= west && candidate <= east) {
        double dist = Math.abs(candidate - mid);
        if (dist < bestDist) {
          bestDist = dist;
          best = candidate;
        }
      }
    }
    return best;
  }
}
