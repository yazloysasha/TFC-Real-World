package net.yazloysasha.tfcrealworld.util.spawn;

/** A named geographic location that can be picked as a world's spawn center. */
public record SpawnCity(
  String id,
  String name,
  double longitude,
  double latitude
) {}
