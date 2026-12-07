<script setup lang="ts">
import { computed } from 'vue'
import { Icon } from '@teeetime/teaz-pro-ui'
import { dayTime, duration, km, pace } from '@/format'
import { familyOf, labelOf } from '@/sports'
import type { Activity, SportFamily } from '@/types'

const props = defineProps<{ activity: Activity | null; sports: SportFamily[] }>()

const family = computed(() => (props.activity ? familyOf(props.sports, props.activity.sportType) : undefined))
</script>

<template>
  <div v-if="activity" class="latest">
    <p class="latest__name">{{ activity.name }}</p>
    <p class="latest__when">
      {{ dayTime(activity.startTime) }} · <Icon :name="family?.icon ?? 'run'" class="latest__sport-icon" />
      {{ labelOf(sports, activity.sportType) }}
    </p>

    <p class="latest__distance">
      <template v-if="family?.stats.distance">{{ km(activity.distanceKm) }} <span class="latest__unit">km</span></template>
      <template v-else>{{ duration(activity.movingTimeSeconds) }}</template>
    </p>

    <dl class="latest__stats">
      <div v-if="family?.stats.distance">
        <dt class="section-label">Time</dt>
        <dd>{{ duration(activity.movingTimeSeconds) }}</dd>
      </div>
      <div v-if="family?.stats.pace">
        <dt class="section-label">Pace</dt>
        <dd>{{ pace(activity.paceSecondsPerKm) }}</dd>
      </div>
      <div v-if="family?.stats.elevation && activity.elevationGainMeters !== null">
        <dt class="section-label">Elevation</dt>
        <dd>{{ Math.round(activity.elevationGainMeters) }} m</dd>
      </div>
      <div v-if="family?.stats.heartrate && activity.averageHeartrate !== null">
        <dt class="section-label">Heart rate</dt>
        <dd>{{ Math.round(activity.averageHeartrate) }} bpm</dd>
      </div>
    </dl>

    <a class="latest__link" :href="activity.stravaUrl" target="_blank" rel="noopener">
      View on Strava
      <Icon name="external" class="latest__link-icon" />
    </a>
  </div>
  <p v-else class="latest__empty">No activity yet. Your next workout on Strava shows up here.</p>
</template>

<style scoped>
.latest__name {
  margin-top: 8px;
  font-size: 1.05rem;
  font-weight: 600;
  overflow-wrap: anywhere;
}

.latest__when {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.85rem;
  color: var(--color-text-secondary);
}

.latest__sport-icon {
  width: 14px;
  height: 14px;
}

.latest__distance {
  margin-top: 12px;
  font-size: 3rem;
  font-weight: 600;
  line-height: 1.1;
}

.latest__unit {
  font-size: 1.25rem;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.latest__stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
  margin-top: 16px;
}

.latest__stats dd {
  margin: 0;
  font-weight: 500;
}

.latest__link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 16px;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--color-accent);
}

.latest__link-icon {
  width: 14px;
  height: 14px;
}

.latest__link:hover {
  color: var(--color-accent-hover);
}

.latest__empty {
  margin-top: 8px;
  color: var(--color-text-secondary);
}
</style>
