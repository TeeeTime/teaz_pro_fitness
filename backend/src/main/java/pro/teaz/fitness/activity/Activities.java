package pro.teaz.fitness.activity;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import pro.teaz.fitness.strava.StravaApi;

/** Each user's activities as last synced from Strava (table activity). */
@Repository
public class Activities {

	private static final String SELECT = """
			SELECT id, name, sport_type, start_time, distance_m, moving_time_s, elapsed_time_s,
			  elevation_gain_m, average_heartrate
			FROM activity""";

	/** One activity's day (in the athlete's local time) and size, for weekly totals. */
	public record Day(LocalDate date, double distanceMeters, int movingTimeSeconds) {
	}

	private final JdbcClient jdbc;

	Activities(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/**
	 * Replaces the user's activities that started at or after {@code from} with
	 * {@code activities}, which must be everything Strava has from then on:
	 * activities missing from it were deleted (or changed to an untracked
	 * sport) on Strava.
	 */
	@Transactional
	public void replaceFrom(String userId, Instant from, Collection<StravaApi.Activity> activities) {
		jdbc.sql("DELETE FROM activity WHERE user_id = ? AND start_time >= ?").params(userId, utc(from)).update();
		for (StravaApi.Activity activity : activities) {
			// Its start may have been moved to before "from" since the last sync.
			jdbc.sql("DELETE FROM activity WHERE id = ?").param(activity.id()).update();
			jdbc.sql("""
					INSERT INTO activity (id, user_id, name, sport_type, start_time, start_local, distance_m,
					  moving_time_s, elapsed_time_s, elevation_gain_m, average_heartrate)
					VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
					.params(activity.id(), userId, activity.name(), activity.sportType(), utc(activity.startTime()),
							activity.startLocal(), activity.distanceMeters(), activity.movingTimeSeconds(),
							activity.elapsedTimeSeconds(), activity.elevationGainMeters(), activity.averageHeartrate())
					.update();
		}
	}

	/** The user's most recent activities of any sport, newest first, with times in {@code zone}. */
	public List<Activity> recent(String userId, int limit, ZoneId zone) {
		return jdbc.sql(SELECT + " WHERE user_id = ? ORDER BY start_time DESC LIMIT ?")
				.params(userId, limit)
				.query((rs, i) -> toActivity(rs, zone))
				.list();
	}

	/** The user's most recent activities of one sport, newest first, with times in {@code zone}. */
	public List<Activity> recent(String userId, int limit, ZoneId zone, SportFamily family) {
		return jdbc.sql(SELECT + " WHERE user_id = :userId AND sport_type IN (:sportTypes) ORDER BY start_time DESC LIMIT :limit")
				.param("userId", userId)
				.param("sportTypes", family.sportTypes().keySet())
				.param("limit", limit)
				.query((rs, i) -> toActivity(rs, zone))
				.list();
	}

	/** Every activity of the user, of any sport, that started on or after {@code from} (local time where it happened). */
	public List<Day> daysFrom(String userId, LocalDate from) {
		return jdbc.sql("""
				SELECT start_local, distance_m, moving_time_s FROM activity
				WHERE user_id = ? AND start_local >= ?""")
				.params(userId, from.atStartOfDay())
				.query((rs, i) -> toDay(rs))
				.list();
	}

	/** Every activity of the user, of one sport, that started on or after {@code from} (local time where it happened). */
	public List<Day> daysFrom(String userId, LocalDate from, SportFamily family) {
		return jdbc.sql("""
				SELECT start_local, distance_m, moving_time_s FROM activity
				WHERE user_id = :userId AND start_local >= :from AND sport_type IN (:sportTypes)""")
				.param("userId", userId)
				.param("from", from.atStartOfDay())
				.param("sportTypes", family.sportTypes().keySet())
				.query((rs, i) -> toDay(rs))
				.list();
	}

	public void deleteAll(String userId) {
		jdbc.sql("DELETE FROM activity WHERE user_id = ?").param(userId).update();
	}

	private static Activity toActivity(java.sql.ResultSet rs, ZoneId zone) throws java.sql.SQLException {
		return Activity.of(
				rs.getLong("id"),
				rs.getString("name"),
				rs.getString("sport_type"),
				rs.getObject("start_time", OffsetDateTime.class).atZoneSameInstant(zone).toOffsetDateTime(),
				rs.getDouble("distance_m"),
				rs.getInt("moving_time_s"),
				rs.getInt("elapsed_time_s"),
				rs.getObject("elevation_gain_m", Double.class),
				rs.getObject("average_heartrate", Double.class));
	}

	private static Day toDay(java.sql.ResultSet rs) throws java.sql.SQLException {
		return new Day(
				rs.getObject("start_local", LocalDateTime.class).toLocalDate(),
				rs.getDouble("distance_m"),
				rs.getInt("moving_time_s"));
	}

	private static OffsetDateTime utc(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}
}
