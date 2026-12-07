package pro.teaz.fitness.activity;

import java.time.OffsetDateTime;

/**
 * One activity, as the API returns it.
 *
 * @param sportType        Strava's own value, e.g. Run, Ride, RockClimbing
 * @param sportFamily       which {@link SportFamily} sportType belongs to; null if Fitness
 *                          doesn't track that sport (shouldn't happen for a stored activity,
 *                          since storing one already requires a known family)
 * @param paceSecondsPerKm  average over the moving time; null without distance (e.g. a treadmill
 *                          run without a sensor, or a sport with no useful distance)
 * @param elevationGainMeters null if Strava has none
 * @param averageHeartrate  beats per minute; null without a heart rate monitor
 */
public record Activity(
		long id,
		String name,
		String sportType,
		String sportFamily,
		OffsetDateTime startTime,
		double distanceKm,
		int movingTimeSeconds,
		int elapsedTimeSeconds,
		Integer paceSecondsPerKm,
		Double elevationGainMeters,
		Double averageHeartrate,
		String stravaUrl) {

	static Activity of(long id, String name, String sportType, OffsetDateTime startTime, double distanceMeters,
			int movingTimeSeconds, int elapsedTimeSeconds, Double elevationGainMeters, Double averageHeartrate) {
		Integer pace = distanceMeters >= 10 ? (int) Math.round(movingTimeSeconds / (distanceMeters / 1000)) : null;
		String family = SportFamily.of(sportType).map(SportFamily::id).orElse(null);
		return new Activity(id, name, sportType, family, startTime, kilometers(distanceMeters), movingTimeSeconds,
				elapsedTimeSeconds, pace, elevationGainMeters,
				averageHeartrate == null ? null : Math.round(averageHeartrate * 10) / 10.0,
				"https://www.strava.com/activities/" + id);
	}

	/** Meters as kilometers with two decimals. */
	static double kilometers(double meters) {
		return Math.round(meters / 10) / 100.0;
	}
}
