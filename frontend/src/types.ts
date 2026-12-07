// Shapes of the backend's JSON responses (see the records in backend/.../activity and strava).

export interface Activity {
  /** Strava activity id */
  id: number
  name: string
  /** Strava's own value, e.g. "Run", "Ride", "RockClimbing". */
  sportType: string
  /** Which SportFamily.id it belongs to, e.g. "running"; see sports.ts. */
  sportFamily: string
  /** ISO 8601 with offset, e.g. 2026-10-20T07:00:00+02:00 */
  startTime: string
  distanceKm: number
  movingTimeSeconds: number
  elapsedTimeSeconds: number
  /** Null without distance, or for a sport with no useful distance. */
  paceSecondsPerKm: number | null
  elevationGainMeters: number | null
  averageHeartrate: number | null
  stravaUrl: string
}

export interface ActivityList {
  connected: boolean
  syncedAt: string | null
  activities: Activity[]
  attribution: string
}

export interface Week {
  /** The week's Monday, e.g. 2026-10-19 */
  weekStart: string
  movingTimeSeconds: number
  count: number
  /** Null when the totals' primaryMetric is "duration". */
  distanceKm: number | null
}

export interface WeeklyTotals {
  connected: boolean
  syncedAt: string | null
  /** "distance" when scoped to a sport that tracks it, "duration" otherwise. */
  primaryMetric: 'distance' | 'duration'
  /** Oldest first; the last one is the current week so far. */
  weeks: Week[]
  thisWeekSeconds: number
  lastWeekSeconds: number
  averageSeconds: number | null
  /** These three are null when primaryMetric is "duration". */
  thisWeekKm: number | null
  lastWeekKm: number | null
  averageKm: number | null
  attribution: string
}

export interface SportStats {
  distance: boolean
  pace: boolean
  elevation: boolean
  heartrate: boolean
}

export interface SportType {
  /** Strava's own value, e.g. "TrailRun". */
  type: string
  label: string
}

/** One sport Fitness tracks; see /api/activities/sports. */
export interface SportFamily {
  /** e.g. "running"; the path segment for /api/activities/{id}/... */
  id: string
  label: string
  /** An Icon name from @teeetime/teaz-pro-ui. */
  icon: string
  stats: SportStats
  sportTypes: SportType[]
}

export interface StravaStatus {
  connected: boolean
  /** Made-up runs, no real Strava (local dev). */
  sample: boolean
  athleteName: string | null
  connectedAt: string | null
  syncedAt: string | null
  syncing: boolean
  syncError: string | null
}
