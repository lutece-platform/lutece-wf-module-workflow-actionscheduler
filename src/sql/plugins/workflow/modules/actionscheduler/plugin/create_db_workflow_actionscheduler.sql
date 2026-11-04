-- liquibase formatted sql
-- changeset workflow-actionscheduler:create_db_workflow_actionscheduler.sql
-- preconditions onFail:MARK_RAN onError:WARN

DROP TABLE IF EXISTS workflow_prerequisite_schedule_cf;
DROP TABLE IF EXISTS workflow_prerequisite_schedule_resource;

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
