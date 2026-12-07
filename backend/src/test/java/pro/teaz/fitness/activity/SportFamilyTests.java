package pro.teaz.fitness.activity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SportFamilyTests {

	@Test
	void ofGroupsStravasSportTypesIntoFamilies() {
		assertThat(SportFamily.of("Run")).hasValue(SportFamily.RUNNING);
		assertThat(SportFamily.of("TrailRun")).hasValue(SportFamily.RUNNING);
		assertThat(SportFamily.of("VirtualRun")).hasValue(SportFamily.RUNNING);
		assertThat(SportFamily.of("Ride")).hasValue(SportFamily.CYCLING);
		assertThat(SportFamily.of("GravelRide")).hasValue(SportFamily.CYCLING);
		assertThat(SportFamily.of("RockClimbing")).hasValue(SportFamily.CLIMBING);
	}

	@Test
	void ofIsEmptyForAnUntrackedSport() {
		assertThat(SportFamily.of("Swim")).isEmpty();
		assertThat(SportFamily.of("WeightTraining")).isEmpty();
	}

	@Test
	void byIdLooksUpByThePathSegmentKey() {
		assertThat(SportFamily.byId("running")).hasValue(SportFamily.RUNNING);
		assertThat(SportFamily.byId("cycling")).hasValue(SportFamily.CYCLING);
		assertThat(SportFamily.byId("climbing")).hasValue(SportFamily.CLIMBING);
		assertThat(SportFamily.byId("swimming")).isEmpty();
	}

	@Test
	void climbingHasNoUsefulDistanceOrPaceButKeepsHeartrate() {
		SportFamily.Stats stats = SportFamily.CLIMBING.stats();
		assertThat(stats.distance()).isFalse();
		assertThat(stats.pace()).isFalse();
		assertThat(stats.elevation()).isFalse();
		assertThat(stats.heartrate()).isTrue();
	}
}
