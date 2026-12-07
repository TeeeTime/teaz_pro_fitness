package pro.teaz.fitness.activity;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import pro.teaz.fitness.FitnessProperties;
import pro.teaz.fitness.security.CurrentUser;
import pro.teaz.fitness.strava.StravaConnections;
import pro.teaz.fitness.strava.StravaConnections.Connection;

/**
 * The logged-in user's activities, for any sport Fitness tracks ({@code
 * /api/activities/sports} lists them) or scoped to one ({@code
 * /api/activities/{sport}/...}). {@code /api/activities/running/latest} and
 * {@code /api/activities/running/weekly} are the API for other apps (Portal
 * tiles); see README.
 */
@RestController
@RequestMapping("/api/activities")
class ActivityController {

	static final String ATTRIBUTION = "Powered by Strava";
	static final int MAX_LIMIT = 100;
	static final int MAX_WEEKS = 52;

	/** @param connected false: no Strava account linked yet, everything else is empty */
	record ActivityList(boolean connected, OffsetDateTime syncedAt, List<Activity> activities, String attribution) {
	}

	record LatestActivity(boolean connected, OffsetDateTime syncedAt, Activity activity, String attribution) {
	}

	/** @param weekStart the week's Monday; distanceKm is null when primaryMetric is "duration" */
	record Week(LocalDate weekStart, int movingTimeSeconds, int count, Double distanceKm) {
	}

	/**
	 * @param primaryMetric "distance" when scoped to one distance-tracking sport, "duration"
	 *                      otherwise (mixed sports, or a sport with no useful distance)
	 * @param weeks         oldest first; the last one is the current week, so far
	 * @param averageSeconds mean moving time of the completed weeks (all but the current one); null for weeks=1
	 * @param averageKm     same, in km; null unless primaryMetric is "distance"
	 */
	record WeeklyTotals(boolean connected, OffsetDateTime syncedAt, String primaryMetric, List<Week> weeks,
			int thisWeekSeconds, int lastWeekSeconds, Integer averageSeconds,
			Double thisWeekKm, Double lastWeekKm, Double averageKm, String attribution) {
	}

	record SportType(String type, String label) {
	}

	record Sport(String id, String label, String icon, SportFamily.Stats stats, List<SportType> sportTypes) {
	}

	private final Activities activities;
	private final StravaConnections connections;
	private final CurrentUser currentUser;
	private final FitnessProperties properties;
	private final Clock clock;

	ActivityController(Activities activities, StravaConnections connections, CurrentUser currentUser,
			FitnessProperties properties, Clock clock) {
		this.activities = activities;
		this.connections = connections;
		this.currentUser = currentUser;
		this.properties = properties;
		this.clock = clock;
	}

	@GetMapping
	ActivityList recent(@RequestParam(defaultValue = "20") int limit) {
		return recent(limit, null);
	}

	@GetMapping("/{family}")
	ActivityList recentForFamily(@PathVariable String family, @RequestParam(defaultValue = "20") int limit) {
		return recent(limit, sportFamily(family));
	}

	@GetMapping("/latest")
	LatestActivity latest() {
		return latest(null);
	}

	@GetMapping("/{family}/latest")
	LatestActivity latestForFamily(@PathVariable String family) {
		return latest(sportFamily(family));
	}

	@GetMapping("/weekly")
	WeeklyTotals weekly(@RequestParam(defaultValue = "12") int weeks) {
		return weekly(weeks, null);
	}

	@GetMapping("/{family}/weekly")
	WeeklyTotals weeklyForFamily(@PathVariable String family, @RequestParam(defaultValue = "12") int weeks) {
		return weekly(weeks, sportFamily(family));
	}

	/** The sports Fitness tracks, and which Strava sport types and stats belong to each. */
	@GetMapping("/sports")
	List<Sport> sports() {
		return Arrays.stream(SportFamily.values())
				.map(f -> new Sport(f.id(), f.label(), f.icon(), f.stats(),
						f.sportTypes().entrySet().stream().map(e -> new SportType(e.getKey(), e.getValue())).toList()))
				.toList();
	}

	private ActivityList recent(int limit, SportFamily family) {
		String user = currentUser.id();
		Optional<Connection> connection = connections.find(user);
		int clamped = Math.clamp(limit, 1, MAX_LIMIT);
		List<Activity> list = family == null
				? activities.recent(user, clamped, properties.timezone())
				: activities.recent(user, clamped, properties.timezone(), family);
		return new ActivityList(connection.isPresent(), syncedAt(connection), list, ATTRIBUTION);
	}

	private LatestActivity latest(SportFamily family) {
		String user = currentUser.id();
		Optional<Connection> connection = connections.find(user);
		List<Activity> list = family == null
				? activities.recent(user, 1, properties.timezone())
				: activities.recent(user, 1, properties.timezone(), family);
		Activity activity = list.stream().findFirst().orElse(null);
		return new LatestActivity(connection.isPresent(), syncedAt(connection), activity, ATTRIBUTION);
	}

	private WeeklyTotals weekly(int weeks, SportFamily family) {
		String user = currentUser.id();
		int count = Math.clamp(weeks, 1, MAX_WEEKS);
		LocalDate thisMonday = LocalDate.now(clock.withZone(properties.timezone()))
				.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		LocalDate firstMonday = thisMonday.minusWeeks(count - 1);

		double[] meters = new double[count];
		int[] counts = new int[count];
		int[] seconds = new int[count];
		List<Activities.Day> days = family == null
				? activities.daysFrom(user, firstMonday)
				: activities.daysFrom(user, firstMonday, family);
		for (Activities.Day day : days) {
			int week = (int) ChronoUnit.WEEKS.between(firstMonday, day.date());
			// Activities dated after this week (a far-east time zone around midnight) belong to no bar.
			if (week >= count) continue;
			meters[week] += day.distanceMeters();
			counts[week]++;
			seconds[week] += day.movingTimeSeconds();
		}

		boolean primaryIsDistance = family != null && family.stats().distance();
		String primaryMetric = primaryIsDistance ? "distance" : "duration";

		List<Week> result = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			Double km = primaryIsDistance ? Activity.kilometers(meters[i]) : null;
			result.add(new Week(firstMonday.plusWeeks(i), seconds[i], counts[i], km));
		}

		Integer averageSeconds = null;
		Double averageKm = null;
		if (count > 1) {
			int completedSeconds = 0;
			double completedMeters = 0;
			for (int i = 0; i < count - 1; i++) {
				completedSeconds += seconds[i];
				completedMeters += meters[i];
			}
			averageSeconds = (int) Math.round(completedSeconds / (double) (count - 1));
			if (primaryIsDistance) averageKm = Activity.kilometers(completedMeters / (count - 1));
		}

		Week last = result.get(count - 1);
		Week secondLast = count > 1 ? result.get(count - 2) : null;
		Optional<Connection> connection = connections.find(user);
		return new WeeklyTotals(connection.isPresent(), syncedAt(connection), primaryMetric, result,
				last.movingTimeSeconds(), secondLast != null ? secondLast.movingTimeSeconds() : 0, averageSeconds,
				primaryIsDistance ? last.distanceKm() : null,
				primaryIsDistance ? (secondLast != null ? secondLast.distanceKm() : 0.0) : null,
				averageKm, ATTRIBUTION);
	}

	private SportFamily sportFamily(String id) {
		return SportFamily.byId(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown sport: " + id));
	}

	private OffsetDateTime syncedAt(Optional<Connection> connection) {
		return connection
				.map(Connection::syncedAt)
				.map(t -> t.atZone(properties.timezone()).toOffsetDateTime())
				.orElse(null);
	}
}
