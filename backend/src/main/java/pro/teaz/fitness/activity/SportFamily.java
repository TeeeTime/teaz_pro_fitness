package pro.teaz.fitness.activity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The sports Fitness supports, grouping Strava's own {@code sport_type}
 * values (e.g. {@code TrailRun}, {@code GravelRide}) into one family each.
 * This is the single place that knows which Strava types belong to a sport
 * and which stats make sense for it (climbing has no useful distance/pace);
 * {@link pro.teaz.fitness.strava.StravaSync} and {@link ActivityController}
 * both read it instead of hardcoding sport lists. Adding a sport later is one
 * more constant here.
 */
public enum SportFamily {

	RUNNING("running", "Running", "run",
			new Stats(true, true, true, true),
			orderedMap("Run", "Run", "TrailRun", "Trail run", "VirtualRun", "Virtual run")),

	CYCLING("cycling", "Cycling", "bike",
			new Stats(true, true, true, true),
			orderedMap("Ride", "Ride", "GravelRide", "Gravel ride", "MountainBikeRide", "Mountain bike",
					"EBikeRide", "E-bike ride", "VirtualRide", "Virtual ride")),

	CLIMBING("climbing", "Climbing", "stone",
			new Stats(false, false, false, true),
			orderedMap("RockClimbing", "Climbing"));

	/** Which stats are meaningful for a family; the UI shows only these. */
	public record Stats(boolean distance, boolean pace, boolean elevation, boolean heartrate) {
	}

	private final String id;
	private final String label;
	private final String icon;
	private final Stats stats;
	private final Map<String, String> sportTypes;

	SportFamily(String id, String label, String icon, Stats stats, Map<String, String> sportTypes) {
		this.id = id;
		this.label = label;
		this.icon = icon;
		this.stats = stats;
		this.sportTypes = sportTypes;
	}

	public String id() {
		return id;
	}

	public String label() {
		return label;
	}

	public String icon() {
		return icon;
	}

	public Stats stats() {
		return stats;
	}

	/** Strava {@code sport_type} -> display label, for every type this family covers. */
	public Map<String, String> sportTypes() {
		return sportTypes;
	}

	/** The family a Strava {@code sport_type} belongs to, if Fitness tracks it. */
	public static Optional<SportFamily> of(String stravaSportType) {
		for (SportFamily family : values()) {
			if (family.sportTypes.containsKey(stravaSportType)) return Optional.of(family);
		}
		return Optional.empty();
	}

	/** The family for a path/query id such as {@code "running"}. */
	public static Optional<SportFamily> byId(String id) {
		for (SportFamily family : values()) {
			if (family.id.equals(id)) return Optional.of(family);
		}
		return Optional.empty();
	}

	private static Map<String, String> orderedMap(String... typeLabelPairs) {
		Map<String, String> map = new LinkedHashMap<>();
		for (int i = 0; i < typeLabelPairs.length; i += 2) {
			map.put(typeLabelPairs[i], typeLabelPairs[i + 1]);
		}
		return Map.copyOf(map);
	}
}
