<script setup lang="ts">
import { computed } from 'vue'
import { Icon } from '@teeetime/teaz-pro-ui'
import { dayTime, duration, km, pace } from '@/format'
import { familyOf, labelOf } from '@/sports'
import type { Activity, SportFamily } from '@/types'

const props = defineProps<{ activities: Activity[]; sports: SportFamily[]; sport: string }>()

/** When scoped to one sport, its family drives which columns show at all. */
const selectedFamily = computed(() =>
  props.sport === 'all' ? null : props.sports.find((f) => f.id === props.sport) ?? null,
)

function family(activity: Activity): SportFamily | undefined {
  return familyOf(props.sports, activity.sportType)
}
</script>

<template>
  <div class="activities">
    <table v-if="activities.length" class="activities__table">
      <thead>
        <tr>
          <th scope="col">Date</th>
          <th scope="col">Activity</th>
          <th v-if="selectedFamily === null || selectedFamily.stats.distance" scope="col" class="num">Distance</th>
          <th
            v-if="selectedFamily === null || selectedFamily.stats.distance"
            scope="col"
            class="num activities__optional"
          >
            Time
          </th>
          <th v-if="selectedFamily === null || selectedFamily.stats.pace" scope="col" class="num">Pace</th>
          <th
            v-if="selectedFamily === null || selectedFamily.stats.elevation"
            scope="col"
            class="num activities__wide"
          >
            Elevation
          </th>
          <th
            v-if="selectedFamily === null || selectedFamily.stats.heartrate"
            scope="col"
            class="num activities__wide"
          >
            Heart rate
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="activity in activities" :key="activity.id">
          <td class="activities__date">{{ dayTime(activity.startTime) }}</td>
          <td class="activities__name">
            <a :href="activity.stravaUrl" target="_blank" rel="noopener" title="View on Strava">{{
              activity.name
            }}</a>
            <span class="activities__sport">
              <Icon :name="family(activity)?.icon ?? 'run'" class="activities__sport-icon" />
              {{ labelOf(sports, activity.sportType) }}
            </span>
          </td>
          <td v-if="selectedFamily === null || selectedFamily.stats.distance" class="num">
            {{ family(activity)?.stats.distance ? `${km(activity.distanceKm)} km` : '–' }}
          </td>
          <td v-if="selectedFamily === null || selectedFamily.stats.distance" class="num activities__optional">
            {{ duration(activity.movingTimeSeconds) }}
          </td>
          <td v-if="selectedFamily === null || selectedFamily.stats.pace" class="num">
            {{ family(activity)?.stats.pace ? pace(activity.paceSecondsPerKm) : '–' }}
          </td>
          <td v-if="selectedFamily === null || selectedFamily.stats.elevation" class="num activities__wide">
            {{
              family(activity)?.stats.elevation && activity.elevationGainMeters !== null
                ? `${Math.round(activity.elevationGainMeters)} m`
                : '–'
            }}
          </td>
          <td v-if="selectedFamily === null || selectedFamily.stats.heartrate" class="num activities__wide">
            {{
              family(activity)?.stats.heartrate && activity.averageHeartrate !== null
                ? `${Math.round(activity.averageHeartrate)} bpm`
                : '–'
            }}
          </td>
        </tr>
      </tbody>
    </table>
    <p v-else class="activities__empty">No activity synced yet.</p>
  </div>
</template>

<style scoped>
.activities {
  container-type: inline-size;
  background-color: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}

.activities__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.9rem;
}

.activities__table th,
.activities__table td {
  padding: 10px 12px;
  text-align: left;
  vertical-align: top;
  border-bottom: 1px solid var(--color-border);
}

.activities__table tbody tr:last-child td {
  border-bottom: none;
}

.activities__table th {
  font-size: 0.72rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: var(--color-text-secondary);
}

.activities__table .num {
  text-align: right;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.activities__date {
  white-space: nowrap;
  color: var(--color-text-secondary);
}

.activities__name a {
  font-weight: 500;
  color: var(--color-text-primary);
  text-decoration: none;
  overflow-wrap: anywhere;
}

.activities__name a:hover {
  color: var(--color-accent);
  text-decoration: underline;
}

.activities__sport {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.8rem;
  color: var(--color-text-secondary);
}

.activities__sport-icon {
  width: 12px;
  height: 12px;
}

.activities__empty {
  padding: 16px;
  color: var(--color-text-secondary);
}

@container (max-width: 720px) {
  .activities__wide {
    display: none;
  }
}

/* Phones: date above the name, distance and pace only. */
@container (max-width: 480px) {
  .activities__optional,
  .activities__table thead {
    display: none;
  }

  .activities__table th,
  .activities__table td {
    padding: 8px;
  }

  .activities__table tbody tr {
    display: grid;
    grid-template-columns: 1fr auto auto;
    column-gap: 12px;
    border-bottom: 1px solid var(--color-border);
  }

  .activities__table tbody tr:last-child {
    border-bottom: none;
  }

  .activities__table tbody td {
    border-bottom: none;
  }

  .activities__table tbody .activities__date {
    grid-column: 1 / -1;
    padding-bottom: 0;
    font-size: 0.8rem;
  }
}
</style>
