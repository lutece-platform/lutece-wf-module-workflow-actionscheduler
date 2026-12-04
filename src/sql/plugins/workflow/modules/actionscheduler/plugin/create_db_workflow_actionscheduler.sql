-- liquibase formatted sql
-- changeset workflow-actionscheduler:create_db_workflow_actionscheduler.sql
-- preconditions onFail:MARK_RAN onError:WARN
-- precondition-sql-check expectedResult:1 SELECT COUNT(*) FROM workflow_prerequisite_schedule_cf WHERE 1 = 0

DROP TABLE IF EXISTS workflow_prerequisite_schedule_cf;
DROP TABLE IF EXISTS workflow_prerequisite_schedule_resource;
DROP TABLE IF EXISTS workflow_prerequisite_retry_cf;
DROP TABLE IF EXISTS workflow_prerequisite_retry_resource;

-- --------------------------------------------------------------------------
-- Table structure for table workflow_prerequisite_schedule_cf             --
-- Configuration of the schedule prerequisite : how the execution date of  --
-- the action is computed.                                                 --
-- --------------------------------------------------------------------------
CREATE TABLE workflow_prerequisite_schedule_cf
(
	id_prerequisite INT NOT NULL,
	schedule_mode VARCHAR(50) NOT NULL,
	delay_days INT DEFAULT 0,
	delay_hours INT DEFAULT 0,
	delay_minutes INT DEFAULT 0,
	execution_time VARCHAR(5),
	fixed_date VARCHAR(10),
	cycle_days INT DEFAULT 0,
	provider VARCHAR(255),
	date_marker VARCHAR(255),
	time_marker VARCHAR(255),
	date_pattern VARCHAR(50),
	time_pattern VARCHAR(50),
	direction VARCHAR(10),
	refresh_on_evaluation SMALLINT DEFAULT 0,
	PRIMARY KEY (id_prerequisite)
);

-- --------------------------------------------------------------------------
-- Table structure for table workflow_prerequisite_schedule_resource       --
-- Planned executions of the actions delayed by a schedule prerequisite.   --
-- --------------------------------------------------------------------------
CREATE TABLE workflow_prerequisite_schedule_resource
(
	id_prerequisite INT NOT NULL,
	id_resource INT NOT NULL,
	resource_type VARCHAR(255) NOT NULL,
	id_workflow INT NOT NULL,
	id_state INT NOT NULL,
	first_test_date TIMESTAMP NOT NULL,
	scheduled_date TIMESTAMP NOT NULL,
	triggered SMALLINT DEFAULT 0 NOT NULL,
	PRIMARY KEY (id_prerequisite, id_resource, resource_type)
);
CREATE INDEX workflow_prerequisite_schedule_resource_res ON workflow_prerequisite_schedule_resource (id_resource, resource_type, id_workflow);

-- --------------------------------------------------------------------------
-- Table structure for table workflow_prerequisite_retry_cf                --
-- Configuration of the retry prerequisite : delay before the first retry, --
-- factor it grows by from one retry to the next, and maximum number of    --
-- retries.                                                                --
-- --------------------------------------------------------------------------
CREATE TABLE workflow_prerequisite_retry_cf
(
	id_prerequisite INT NOT NULL,
	delay_days INT DEFAULT 0,
	delay_hours INT DEFAULT 0,
	delay_minutes INT DEFAULT 0,
	max_retries INT DEFAULT 3 NOT NULL,
	delay_multiplier INT DEFAULT 1 NOT NULL,
	PRIMARY KEY (id_prerequisite)
);

-- --------------------------------------------------------------------------
-- Table structure for table workflow_prerequisite_retry_resource          --
-- Entry of a resource in the retry loop of a prerequisite : the retries   --
-- are the lines of the history of the resource for the action of the      --
-- prerequisite after id_history_start.                                    --
-- --------------------------------------------------------------------------
CREATE TABLE workflow_prerequisite_retry_resource
(
	id_prerequisite INT NOT NULL,
	id_resource INT NOT NULL,
	resource_type VARCHAR(255) NOT NULL,
	id_workflow INT NOT NULL,
	id_history_start INT DEFAULT 0 NOT NULL,
	loop_start_date TIMESTAMP NULL,
	PRIMARY KEY (id_prerequisite, id_resource, resource_type)
);
CREATE INDEX workflow_prerequisite_retry_resource_res ON workflow_prerequisite_retry_resource (id_resource, resource_type, id_workflow);
