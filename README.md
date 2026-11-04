![](https://dev.lutece.paris.fr/jenkins/buildStatus/icon?job=wf-module-workflow-actionscheduler-deploy)
[![Alerte](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=alert_status)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)
[![Line of code](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=ncloc)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)
[![Coverage](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=coverage)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)

# Module Workflow Action Scheduler

## Introduction

This module adds a **scheduled execution** prerequisite to the automatic actions of the Lutece workflow. The action is held back until a date computed for each resource, then performed once by the automatic action daemon of the workflow plugin.

The execution date can be computed from:

 
* the arrival of the resource in the state: a delay in days, hours and minutes ( `DELAY` ), or a number of days at a given time of the day ( `DELAY_AT_TIME` );
* an absolute date, the same for every resource ( `FIXED_DATE` );
* a date held by the resource itself, read through the markers of a workflow provider, a number of days before or after it ( `PROVIDER_DATE` ), possibly at a given time of the day ( `PROVIDER_DATE_AT_TIME` ).

The execution date of a resource is computed once, on the first evaluation of the prerequisite, and persisted: the following evaluations are a cached read and a comparison. Once its date has passed, a planned execution is marked as triggered and lets the action through only once while the resource stays in the state, which makes actions looping on their own state (reminders) safe. When several schedule prerequisites apply to the same resource in the same state, the earliest execution date wins.

The module requires `plugin-workflow` 6.0.10 or later and `library-workflow-core` 3.0.8 or later.

## Configuration

 **Database** 

The module creates two tables: `workflow_prerequisite_schedule_cf` (configuration of each prerequisite) and `workflow_prerequisite_schedule_resource` (planned executions). They must live in the same database as the tables of the workflow plugin: the cleaning of the obsolete planned executions joins them with `workflow_resource_workflow` .

 **Properties** 

The file `workflow-actionscheduler.properties` holds the following properties:

| Key| Default value| Description|
|-----------------|-----------------|-----------------|
|  `daemon.scheduleCleanerDaemon.onstartup` |  `1` | Starts the cleaning daemon when the webapp starts.|
|  `daemon.scheduleCleanerDaemon.interval` |  `3600` | Interval between two runs of the cleaning daemon, in seconds.|

 **Spring Beans** 

The beans are declared in `workflow-actionscheduler_context.xml` :

| Bean id| Class| Role|
|-----------------|-----------------|-----------------|
|  `workflow-actionscheduler.prerequisiteScheduleService` |  `PrerequisiteScheduleService` | The prerequisite, discovered by the workflow plugin as an `IAutomaticActionPrerequisiteService` .|
|  `workflow-actionscheduler.prerequisiteScheduleResourceService` |  `PrerequisiteScheduleResourceService` | Management of the planned executions, discovered by the workflow plugin as an `IWorkflowResourceListener` .|
|  `workflow-actionscheduler.prerequisiteScheduleProviderService` |  `PrerequisiteScheduleProviderService` | Reads the reference date of a resource through the providers of the workflow.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceCacheService` |  `PrerequisiteScheduleResourceCacheService` | Cache of the planned executions.|
|  `workflow-actionscheduler.prerequisiteScheduleConfigDAO` |  `PrerequisiteScheduleConfigDAO` | DAO of the prerequisite configurations.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceDAO` |  `PrerequisiteScheduleResourceDAO` | DAO of the planned executions.|

 **Daemons** 

| Daemon id| Class| Description|
|-----------------|-----------------|-----------------|
|  `scheduleCleanerDaemon` |  `PrerequisiteScheduleCleanerDaemon` | Removes the planned executions of the resources that have left the state they were planned in. The planned executions are already dropped when an action is performed or a resource removed; this daemon catches the remaining ones. An hourly run is enough.|

The automatic action daemon of the workflow plugin must be enabled: it is the one that evaluates the prerequisite and performs the action. Its interval bounds the precision of the execution.

 **Caches** 

| Cache name| Description|
|-----------------|-----------------|
|  `PrerequisiteScheduleResourceCacheService` | Keeps the planned executions in memory so that the evaluation of the prerequisite on each pass of the daemon does not query the database. It is reset when an action is performed or a resource removed.|

## Usage

 **Workflow prerequisite** 

The module must be installed and enabled for the *Scheduled execution* prerequisite (type `workflow.prerequisite.schedule` ) to be offered in the configuration of the automatic actions. It is not offered for the manual actions nor for the automatic reflexive actions.

The configuration form first asks for the basis of the computation, then for the parameters of the mode:

| Basis| Mode| Parameters|
|-----------------|-----------------|-----------------|
| Arrival of the resource in the state|  `DELAY` | Delay in days, hours and minutes.|
| Arrival of the resource in the state|  `DELAY_AT_TIME` | Delay in days, time of the execution ( `HH:mm` ).|
| An absolute date|  `FIXED_DATE` | Execution date and time.|
| A date held by the resource|  `PROVIDER_DATE` | Before or after, delay in days, provider, marker of the date and its format, optional marker of the time and its format.|
| A date held by the resource|  `PROVIDER_DATE_AT_TIME` | Same as above, with a fixed time of the execution instead of the time of the resource.|

The providers offered are the ones declared for the workflow of the action, the same as in the notification tasks. When the configured format of a date marker does not match its value, the usual notations ( `dd/MM/yyyy` , `yyyy-MM-dd` , `dd/MM/yy` , with or without a time) are tried as well. The option *Follow the changes of the reference date* recomputes the execution date on every pass of the daemon, at the cost of one read of the resource per pass.

When a configuration is modified, the executions already planned keep their date, unless the administrator asks for their recomputation. The recomputed dates that are already past can then either be kept (the action is performed on the next pass of the daemon) or dropped (the execution is planned again as if the resource had just entered the state).

 **Services** 

| Class| Key methods|
|-----------------|-----------------|
|  `PrerequisiteScheduleService` |  `canActionBePerformed` : plans the execution on the first evaluation and lets the action through once its date has passed. `planExecution` : computes and stores the execution date of a resource. `recomputeSchedules` : recomputes the planned executions of a prerequisite after a change of its configuration.|
|  `PrerequisiteScheduleResourceService` |  `findSchedule` , `createSchedule` , `updateSchedule` , `removeSchedule` , `markAsTriggered` : management of the planned executions. `removeObsoleteSchedules` : removes the executions of the resources that left their state. `onActionPerformed` , `onResourceRemoved` , `onResourcesRemoved` : listeners of the workflow resources.|
|  `PrerequisiteScheduleProviderService` |  `getReferenceDate` : reads the reference date of a resource from the configured markers. `getProviders` , `getMarkers` : the providers and markers offered in the configuration form.|
|  `ScheduleDateCalculator` |  `computeExecutionDate` : computes the execution date from the configuration, the date of the first evaluation and the reference date.|

 **Migration from the duration prerequisite** 

The script `src/sql/plugins/workflow/modules/actionscheduler/upgrade/migrate_prerequisite_duration_to_schedule.sql` converts the `duration` prerequisites of the workflow plugin into scheduled executions ( `DELAY` mode). Durations are rounded down to the minute, and the prerequisites carried by manual or automatic reflexive actions are not migrated. It is not run automatically: read its checks and run it by hand, in a transaction.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-workflow-actionscheduler/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*