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

The module requires Lutece 8 ( `lutece-core` 8.1.0 or later) and `plugin-workflow` 7.1.0 or later.

## Configuration

 **Database** 

The module creates four tables: `workflow_prerequisite_schedule_cf` (configuration of each schedule prerequisite), `workflow_prerequisite_schedule_resource` (planned executions), `workflow_prerequisite_retry_cf` (configuration of each retry prerequisite) and `workflow_prerequisite_retry_resource` (the resources in a retry loop). They must live in the same database as the tables of the workflow plugin: the cleaning of the obsolete entries joins them with `workflow_resource_workflow` , and the retries are counted in `workflow_resource_history` .

 **Properties** 

The file `workflow-actionscheduler.properties` holds the following properties:

| Key| Default value| Description|
|-----------------|-----------------|-----------------|
|  `daemon.scheduleCleanerDaemon.onstartup` |  `1` | Starts the cleaning daemon when the webapp starts.|
|  `daemon.scheduleCleanerDaemon.interval` |  `3600` | Interval between two runs of the cleaning daemon, in seconds.|

 **CDI beans** 

Every bean is a CDI bean ( `@ApplicationScoped` ), discovered through `META-INF/beans.xml` ; the module has no Spring context file. The workflow plugin discovers the two prerequisites as `IAutomaticActionPrerequisiteService` beans, and resolves their configuration DAO by bean name:

| Bean name| Class| Role|
|-----------------|-----------------|-----------------|
|  `workflow-actionscheduler.prerequisiteScheduleService` |  `PrerequisiteScheduleService` | The schedule prerequisite.|
|  `workflow-actionscheduler.prerequisiteScheduleConfigService` |  `PrerequisiteScheduleConfigService` | Configuration DAO of the schedule prerequisite, as the workflow plugin sees it: it stores the configuration, then recomputes the planned executions when the administrator asks for it.|
|  `workflow-actionscheduler.prerequisiteRetryService` |  `PrerequisiteRetryService` | The retry prerequisite.|
|  `workflow-actionscheduler.prerequisiteRetryConfigService` |  `PrerequisiteRetryConfigService` | Configuration DAO of the retry prerequisite, as the workflow plugin sees it: it stores the configuration, then resets the retries when the administrator asks for it.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceService` |  `PrerequisiteScheduleResourceService` | Management of the planned executions; observes the events of the resources.|
|  `workflow-actionscheduler.prerequisiteRetryResourceService` |  `PrerequisiteRetryResourceService` | Management of the resources in a retry loop; observes the events of the resources.|
|  `workflow-actionscheduler.prerequisiteScheduleProviderService` |  `PrerequisiteScheduleProviderService` | Reads the reference date of a resource through the providers of the workflow.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceCacheService` |  `PrerequisiteScheduleResourceCacheService` | Cache of the planned executions.|

 **CDI events** 

The module observes the events Lutece fires on the resources, and has nothing to declare for it:

| Event| Fired by| Effect|
|-----------------|-----------------|-----------------|
|  `ResourceEvent` qualified `@Type( EventAction.UPDATE )` | The core, after each workflow action| Drops the executions planned in a state the resource has left, and the retry entry of a resource that has left the retry loop.|
|  `ResourceEvent` qualified `@Type( EventAction.REMOVE )` | A plugin removing one of its resources| Drops every planned execution and retry entry of the resource.|
|  `ResourceDeletionStartedEvent` | The archiving task of the workflow plugin, before it deletes a resource| Same as above.|

An observer never lets a failure of the cleanup break the action that fired the event: it logs it, and the daemon catches up.

 **Daemons** 

| Daemon id| Class| Description|
|-----------------|-----------------|-----------------|
|  `scheduleCleanerDaemon` |  `PrerequisiteScheduleCleanerDaemon` | Removes the planned executions of the resources that have left the state they were planned in, and the retry entries of the resources that have left the retry loop. Both are already dropped on the CDI events of the resources; this daemon catches the states changed without such an event. An hourly run is enough.|

The automatic action daemon of the workflow plugin must be enabled: it is the one that evaluates the prerequisite and performs the action. Its interval bounds the precision of the execution.

 **Caches** 

| Cache name| Description|
|-----------------|-----------------|
|  `PrerequisiteScheduleResourceCacheService` | Keeps the planned executions in memory so that the evaluation of the prerequisite on each pass of the daemon does not query the database. It is reset on the CDI events of the resources.|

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

 **Retry prerequisite** 

The *Retry after a delay* prerequisite (type `workflow.prerequisite.retry` ) retries an automatic action after a delay, a limited number of times. It goes on the automatic action that takes a resource back from an error state to the state that failed. For instance, an *API call* action leaves the *To send to an API* state and leads, when its task fails, to the alternative state *API call failed* . An automatic action *Reset the API call* then takes the resource back from *API call failed* to *To send to an API* : that action carries the retry prerequisite.

The configuration asks for the delay before a retry, in days, hours and minutes, for its growth from one retry to the next and for the maximum number of retries. The delay counts from the arrival of the resource in the error state. It is multiplied by the growth factor after each retry: with 10 minutes and a factor of 2, the retries wait 10, 20, 40, 80 minutes; a factor of 1 keeps the same delay. A growing delay is capped at 3650 days. Once the maximum is reached, the action is no longer performed and the resource stays in the error state.

The retries are counted in the history of the resource: each time the action is performed, the workflow writes a history line, whereas an evaluation of the prerequisite writes nothing, since another prerequisite of the action may still hold it back. On its first evaluation for a resource, the prerequisite records where the history of the resource stands; only the retries performed since then count. The record is kept while the resource stays in the retry loop, that is in the states the action starts from or leads to. It is dropped as soon as the resource leaves the loop, for instance to the final state after a successful call: if the resource comes back to the loop later on, it is given its full number of retries again. The arrival in the error state is the date of the last history line of the resource. The configuration form shows how many resources have used up their retries, and can reset them once the cause of the failures is repaired.

 **Services** 

| Class| Key methods|
|-----------------|-----------------|
|  `PrerequisiteScheduleService` |  `canActionBePerformed` : plans the execution on the first evaluation and lets the action through once its date has passed. `planExecution` : computes and stores the execution date of a resource. `recomputeSchedules` : recomputes the planned executions of a prerequisite after a change of its configuration.|
|  `PrerequisiteScheduleResourceService` |  `findSchedule` , `createSchedule` , `updateSchedule` , `removeSchedule` , `markAsTriggered` : management of the planned executions. `removeObsoleteSchedules` : removes the executions of the resources that left their state. `onResourceUpdated` , `onResourceRemoved` , `onResourceDeletionStarted` : observers of the CDI events of the resources.|
|  `PrerequisiteScheduleProviderService` |  `getReferenceDate` : reads the reference date of a resource from the configured markers. `getProviders` , `getMarkers` : the providers and markers offered in the configuration form.|
|  `PrerequisiteRetryService` |  `canActionBePerformed` : lets the action through once the delay since the arrival in the state has elapsed and retries are left. `onConfigurationUpdated` : resets the retries when the administrator asks for it.|
|  `PrerequisiteRetryResourceService` |  `getRetryCount` : counts the retries of a resource in its history, and records its entry in the loop on the first evaluation. `countExhausted` : counts the resources whose retries are used up. `removeObsoleteEntries` : removes the entries of the resources that have left the retry loop. `onResourceUpdated` , `onResourceRemoved` , `onResourceDeletionStarted` : observers of the CDI events of the resources.|
|  `ScheduleDateCalculator` |  `computeExecutionDate` : computes the execution date from the configuration, the date of the first evaluation and the reference date.|

 **Migration from the duration prerequisite** 

The script `src/site/resources/sql/migrate_prerequisite_duration_to_schedule.sql` converts the `duration` prerequisites of the workflow plugin into scheduled executions ( `DELAY` mode). Durations are rounded down to the minute, and the prerequisites carried by manual or automatic reflexive actions are not migrated. It is not run automatically: read its checks and run it by hand, in a transaction.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-workflow-actionscheduler/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*