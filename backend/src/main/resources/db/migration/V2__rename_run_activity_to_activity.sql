-- Fitness now tracks more than running; the table and its indexes follow.
ALTER TABLE run_activity RENAME TO activity;
ALTER INDEX run_activity_user_start RENAME TO activity_user_start;
ALTER INDEX run_activity_user_local RENAME TO activity_user_local;
