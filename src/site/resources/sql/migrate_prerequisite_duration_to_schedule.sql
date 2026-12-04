--
-- Migration of the 'duration' prerequisites to 'schedule' prerequisites.
--
-- The two prerequisites answer the same question : hold an automatic action back until some time has passed since the
-- resource entered the state. 'duration' expresses it as a number of seconds, 'schedule' as a delay in days, hours and
-- minutes counted from the arrival of the resource in the state — its DELAY mode.
--
-- This script is NOT run by the plugin upgrade : the two prerequisites coexist, and replacing one by the other is a
-- decision about a running workflow. Run it by hand, in a transaction, after having read the checks below.
--
-- WHAT IS PRESERVED
--   The prerequisite row keeps its id, its action and its uid : nothing else in the database refers to a prerequisite,
--   so the actions keep their prerequisite and no other table needs touching.
--
-- WHAT CHANGES
--   Precision. 'duration' counts in seconds, 'schedule' stops at minutes. A duration that is not a whole number of
--   minutes is rounded DOWN to the minute, so the action fires up to 59 seconds earlier than before. Check 1 lists the
--   configurations concerned before you decide.
--
--   Nothing else : both count from the moment the resource entered the state, and neither restarts on a new evaluation.
--
-- WHAT IS NOT MIGRATED
--   A duration prerequisite carried by a manual action, or by an automatic reflexive action. A schedule prerequisite
--   refuses those, so migrating them would produce a configuration the administration screens would not let you create.
--   Check 2 lists them : they keep their duration prerequisite, untouched.
--


-- ---------------------------------------------------------------------------
-- Check 1 : the durations that lose their seconds. Run before migrating.
-- ---------------------------------------------------------------------------
SELECT p.id_prerequisite, p.id_action, a.name AS action_name, d.duration AS duration_seconds,
       FLOOR( d.duration / 86400 ) AS days, FLOOR( MOD( d.duration, 86400 ) / 3600 ) AS hours,
       FLOOR( MOD( d.duration, 3600 ) / 60 ) AS minutes, MOD( d.duration, 60 ) AS seconds_lost
FROM workflow_prerequisite_duration_cf d
JOIN workflow_prerequisite p ON p.id_prerequisite = d.id_prerequisite
JOIN workflow_action a ON a.id_action = p.id_action
WHERE p.prerequisite_type = 'workflow.prerequisite.duration'
  AND MOD( d.duration, 60 ) <> 0
ORDER BY p.id_prerequisite;


-- ---------------------------------------------------------------------------
-- Check 2 : the durations that will NOT be migrated, and why. Run before migrating.
-- ---------------------------------------------------------------------------
SELECT p.id_prerequisite, p.id_action, a.name AS action_name, d.duration AS duration_seconds,
       a.is_automatic, a.is_automatic_reflexive_action
FROM workflow_prerequisite_duration_cf d
JOIN workflow_prerequisite p ON p.id_prerequisite = d.id_prerequisite
JOIN workflow_action a ON a.id_action = p.id_action
WHERE p.prerequisite_type = 'workflow.prerequisite.duration'
  AND ( a.is_automatic <> 1 OR a.is_automatic_reflexive_action = 1 )
ORDER BY p.id_prerequisite;


-- ---------------------------------------------------------------------------
-- Migration
-- ---------------------------------------------------------------------------

-- 1. Write a schedule configuration for every duration prerequisite of an eligible action.
--    The DELAY mode counts from the arrival of the resource in the state, which is what the duration did.
INSERT INTO workflow_prerequisite_schedule_cf
    ( id_prerequisite, schedule_mode, delay_days, delay_hours, delay_minutes, execution_time, fixed_date, cycle_days,
      provider, date_marker, time_marker, date_pattern, time_pattern, direction, refresh_on_evaluation )
SELECT d.id_prerequisite, 'DELAY',
       FLOOR( d.duration / 86400 ),
       FLOOR( MOD( d.duration, 86400 ) / 3600 ),
       FLOOR( MOD( d.duration, 3600 ) / 60 ),
       NULL, NULL, 0,
       NULL, NULL, NULL, NULL, NULL, NULL, 0
FROM workflow_prerequisite_duration_cf d
JOIN workflow_prerequisite p ON p.id_prerequisite = d.id_prerequisite
JOIN workflow_action a ON a.id_action = p.id_action
WHERE p.prerequisite_type = 'workflow.prerequisite.duration'
  AND a.is_automatic = 1
  AND a.is_automatic_reflexive_action <> 1
  AND d.id_prerequisite NOT IN ( SELECT id_prerequisite FROM workflow_prerequisite_schedule_cf );

-- 2. Point the prerequisite rows at the schedule service. Only the ones that just got a configuration.
UPDATE workflow_prerequisite
SET prerequisite_type = 'workflow.prerequisite.schedule'
WHERE prerequisite_type = 'workflow.prerequisite.duration'
  AND id_prerequisite IN ( SELECT id_prerequisite FROM workflow_prerequisite_schedule_cf );

-- 3. Drop the duration configurations that have been migrated.
DELETE FROM workflow_prerequisite_duration_cf
WHERE id_prerequisite IN
    ( SELECT id_prerequisite FROM workflow_prerequisite WHERE prerequisite_type = 'workflow.prerequisite.schedule' );


-- ---------------------------------------------------------------------------
-- Check 3 : what is left. Run after migrating.
--   The first count is what still uses the duration prerequisite — the actions of check 2, and nothing else.
--   The second is what the migration produced.
-- ---------------------------------------------------------------------------
SELECT 'duration left' AS state, COUNT( * ) AS total
FROM workflow_prerequisite WHERE prerequisite_type = 'workflow.prerequisite.duration'
UNION ALL
SELECT 'schedule DELAY', COUNT( * )
FROM workflow_prerequisite p
JOIN workflow_prerequisite_schedule_cf s ON s.id_prerequisite = p.id_prerequisite
WHERE p.prerequisite_type = 'workflow.prerequisite.schedule' AND s.schedule_mode = 'DELAY';


-- ---------------------------------------------------------------------------
-- Rollback of a migrated prerequisite, should you need it. Loses the seconds
-- that step 1 rounded away, since they were not stored anywhere.
-- ---------------------------------------------------------------------------
-- INSERT INTO workflow_prerequisite_duration_cf ( id_prerequisite, duration )
-- SELECT s.id_prerequisite, s.delay_days * 86400 + s.delay_hours * 3600 + s.delay_minutes * 60
-- FROM workflow_prerequisite_schedule_cf s
-- JOIN workflow_prerequisite p ON p.id_prerequisite = s.id_prerequisite
-- WHERE p.prerequisite_type = 'workflow.prerequisite.schedule' AND s.schedule_mode = 'DELAY';
--
-- UPDATE workflow_prerequisite SET prerequisite_type = 'workflow.prerequisite.duration'
-- WHERE id_prerequisite IN ( SELECT id_prerequisite FROM workflow_prerequisite_duration_cf );
--
-- DELETE FROM workflow_prerequisite_schedule_cf
-- WHERE id_prerequisite IN ( SELECT id_prerequisite FROM workflow_prerequisite_duration_cf );
