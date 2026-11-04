![](https://dev.lutece.paris.fr/jenkins/buildStatus/icon?job=wf-module-workflow-actionscheduler-deploy)
[![Alerte](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=alert_status)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)
[![Line of code](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=ncloc)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)
[![Coverage](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler&metric=coverage)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-workflow-actionscheduler)

# Module Workflow Action Scheduler

## Introduction

Ce module ajoute aux actions automatiques du workflow Lutece un prérequis d' **exécution planifiée** . L'action est retenue jusqu'à une date calculée pour chaque ressource, puis exécutée une fois par le démon des actions automatiques du plugin workflow.

La date d'exécution peut être calculée à partir :

 
* de l'arrivée de la ressource dans l'état : un délai en jours, heures et minutes ( `DELAY` ), ou un nombre de jours à une heure donnée de la journée ( `DELAY_AT_TIME` ) ;
* d'une date absolue, identique pour toutes les ressources ( `FIXED_DATE` ) ;
* d'une date portée par la ressource elle-même, lue au travers des signets d'un fournisseur (provider) du workflow, un nombre de jours avant ou après celle-ci ( `PROVIDER_DATE` ), éventuellement à une heure donnée de la journée ( `PROVIDER_DATE_AT_TIME` ).

La date d'exécution d'une ressource est calculée une seule fois, à la première évaluation du prérequis, puis enregistrée : les évaluations suivantes se limitent à une lecture en cache et à une comparaison. Une fois sa date passée, une exécution planifiée est marquée comme déclenchée et ne laisse passer l'action qu'une seule fois tant que la ressource reste dans l'état, ce qui sécurise les actions qui bouclent sur leur propre état (relances). Lorsque plusieurs prérequis de planification s'appliquent à une même ressource dans un même état, la date d'exécution la plus proche l'emporte.

Le module nécessite `plugin-workflow` 6.0.10 ou supérieur et `library-workflow-core` 3.0.8 ou supérieur.

## Configuration

 **Base de données** 

Le module crée deux tables : `workflow_prerequisite_schedule_cf` (configuration de chaque prérequis) et `workflow_prerequisite_schedule_resource` (exécutions planifiées). Elles doivent se trouver dans la même base de données que celles du plugin workflow : le nettoyage des exécutions planifiées obsolètes effectue une jointure avec `workflow_resource_workflow` .

 **Propriétés** 

Le fichier `workflow-actionscheduler.properties` contient les propriétés suivantes :

| Clé| Valeur par défaut| Description|
|-----------------|-----------------|-----------------|
|  `daemon.scheduleCleanerDaemon.onstartup` |  `1` | Démarre le démon de nettoyage au lancement de la webapp.|
|  `daemon.scheduleCleanerDaemon.interval` |  `3600` | Intervalle entre deux exécutions du démon de nettoyage, en secondes.|

 **Beans Spring** 

Les beans sont déclarés dans `workflow-actionscheduler_context.xml` :

| Id du bean| Classe| Rôle|
|-----------------|-----------------|-----------------|
|  `workflow-actionscheduler.prerequisiteScheduleService` |  `PrerequisiteScheduleService` | Le prérequis, découvert par le plugin workflow en tant que `IAutomaticActionPrerequisiteService` .|
|  `workflow-actionscheduler.prerequisiteScheduleResourceService` |  `PrerequisiteScheduleResourceService` | Gestion des exécutions planifiées, découvert par le plugin workflow en tant que `IWorkflowResourceListener` .|
|  `workflow-actionscheduler.prerequisiteScheduleProviderService` |  `PrerequisiteScheduleProviderService` | Lit la date de référence d'une ressource au travers des fournisseurs du workflow.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceCacheService` |  `PrerequisiteScheduleResourceCacheService` | Cache des exécutions planifiées.|
|  `workflow-actionscheduler.prerequisiteScheduleConfigDAO` |  `PrerequisiteScheduleConfigDAO` | DAO des configurations du prérequis.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceDAO` |  `PrerequisiteScheduleResourceDAO` | DAO des exécutions planifiées.|

 **Démons** 

| Id du démon| Classe| Description|
|-----------------|-----------------|-----------------|
|  `scheduleCleanerDaemon` |  `PrerequisiteScheduleCleanerDaemon` | Supprime les exécutions planifiées des ressources qui ont quitté l'état dans lequel elles avaient été planifiées. Les exécutions planifiées sont déjà supprimées lorsqu'une action est exécutée ou une ressource supprimée ; ce démon traite les cas restants. Une exécution par heure suffit.|

Le démon des actions automatiques du plugin workflow doit être activé : c'est lui qui évalue le prérequis et exécute l'action. Son intervalle borne la précision de l'exécution.

 **Caches** 

| Nom du cache| Description|
|-----------------|-----------------|
|  `PrerequisiteScheduleResourceCacheService` | Conserve en mémoire les exécutions planifiées, afin que l'évaluation du prérequis à chaque passage du démon n'interroge pas la base de données. Il est vidé lorsqu'une action est exécutée ou une ressource supprimée.|

## Usage

 **Prérequis de workflow** 

Le module doit être installé et activé pour que le prérequis *Exécution planifiée* (type `workflow.prerequisite.schedule` ) soit proposé dans la configuration des actions automatiques. Il n'est proposé ni pour les actions manuelles ni pour les actions automatiques réflexives.

Le formulaire de configuration demande d'abord la base du calcul, puis les paramètres du mode :

| Base| Mode| Paramètres|
|-----------------|-----------------|-----------------|
| Arrivée de la ressource dans l'état|  `DELAY` | Délai en jours, heures et minutes.|
| Arrivée de la ressource dans l'état|  `DELAY_AT_TIME` | Délai en jours, heure d'exécution ( `HH:mm` ).|
| Une date absolue|  `FIXED_DATE` | Date et heure d'exécution.|
| Une date portée par la ressource|  `PROVIDER_DATE` | Avant ou après, délai en jours, fournisseur, signet de la date et son format, signet facultatif de l'heure et son format.|
| Une date portée par la ressource|  `PROVIDER_DATE_AT_TIME` | Comme ci-dessus, avec une heure d'exécution fixe au lieu de l'heure portée par la ressource.|

Les fournisseurs proposés sont ceux déclarés pour le workflow de l'action, les mêmes que dans les tâches de notification. Lorsque le format configuré d'un signet de date ne correspond pas à sa valeur, les notations usuelles ( `dd/MM/yyyy` , `yyyy-MM-dd` , `dd/MM/yy` , avec ou sans heure) sont également essayées. L'option *Suivre les changements de la date de référence* recalcule la date d'exécution à chaque passage du démon, au prix d'une lecture de la ressource par passage.

Lorsqu'une configuration est modifiée, les exécutions déjà planifiées conservent leur date, sauf si l'administrateur demande leur recalcul. Les dates recalculées déjà passées peuvent alors être conservées (l'action est exécutée au prochain passage du démon) ou supprimées (l'exécution est replanifiée comme si la ressource venait d'entrer dans l'état).

 **Services** 

| Classe| Méthodes principales|
|-----------------|-----------------|
|  `PrerequisiteScheduleService` |  `canActionBePerformed` : planifie l'exécution à la première évaluation et laisse passer l'action une fois sa date atteinte. `planExecution` : calcule et enregistre la date d'exécution d'une ressource. `recomputeSchedules` : recalcule les exécutions planifiées d'un prérequis après une modification de sa configuration.|
|  `PrerequisiteScheduleResourceService` |  `findSchedule` , `createSchedule` , `updateSchedule` , `removeSchedule` , `markAsTriggered` : gestion des exécutions planifiées. `removeObsoleteSchedules` : supprime les exécutions des ressources qui ont quitté leur état. `onActionPerformed` , `onResourceRemoved` , `onResourcesRemoved` : écouteurs des ressources du workflow.|
|  `PrerequisiteScheduleProviderService` |  `getReferenceDate` : lit la date de référence d'une ressource à partir des signets configurés. `getProviders` , `getMarkers` : fournisseurs et signets proposés dans le formulaire de configuration.|
|  `ScheduleDateCalculator` |  `computeExecutionDate` : calcule la date d'exécution à partir de la configuration, de la date de première évaluation et de la date de référence.|

 **Migration depuis le prérequis de durée** 

Le script `src/sql/plugins/workflow/modules/actionscheduler/upgrade/migrate_prerequisite_duration_to_schedule.sql` convertit les prérequis `duration` du plugin workflow en exécutions planifiées (mode `DELAY` ). Les durées sont arrondies à la minute inférieure, et les prérequis portés par des actions manuelles ou automatiques réflexives ne sont pas migrés. Il n'est pas exécuté automatiquement : lisez ses vérifications et exécutez-le manuellement, dans une transaction.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-workflow-actionscheduler/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*