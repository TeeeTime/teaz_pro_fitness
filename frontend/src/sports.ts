// The sports Fitness tracks, from the backend's registry (see activity/SportFamily.java):
// the single source of truth, so this app never hand-duplicates the sport list.
import { api } from '@/api'
import type { SportFamily } from '@/types'

let cache: Promise<SportFamily[]> | null = null

/** Fetched once and cached: the set of sports doesn't change while the app is open. */
export function loadSports(): Promise<SportFamily[]> {
  return (cache ??= api.get<SportFamily[]>('/api/activities/sports'))
}

/** The family a Strava sportType belongs to, if any (it always should for a stored activity). */
export function familyOf(sports: SportFamily[], sportType: string): SportFamily | undefined {
  return sports.find((family) => family.sportTypes.some((t) => t.type === sportType))
}

/** The display label for a Strava sportType, e.g. "TrailRun" -> "Trail run". */
export function labelOf(sports: SportFamily[], sportType: string): string {
  return familyOf(sports, sportType)?.sportTypes.find((t) => t.type === sportType)?.label ?? sportType
}
