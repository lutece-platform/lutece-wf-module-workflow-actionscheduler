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

Le module requiert Lutece 8 ( `lutece-core` 8.1.0 ou supérieur) et `plugin-workflow` 7.1.0 ou supérieur.

## Configuration

 **Base de données** 

Le module crée quatre tables : `workflow_prerequisite_schedule_cf` (configuration de chaque prérequis de planification), `workflow_prerequisite_schedule_resource` (exécutions planifiées), `workflow_prerequisite_retry_cf` (configuration de chaque prérequis de rejeu) et `workflow_prerequisite_retry_resource` (ressources dans une boucle de rejeu). Elles doivent se trouver dans la même base de données que celles du plugin workflow : le nettoyage des entrées obsolètes effectue une jointure avec `workflow_resource_workflow` , et les rejeux sont comptés dans `workflow_resource_history` .

 **Propriétés** 

Le fichier `workflow-actionscheduler.properties` contient les propriétés suivantes :

| Clé| Valeur par défaut| Description|
|-----------------|-----------------|-----------------|
|  `daemon.scheduleCleanerDaemon.onstartup` |  `1` | Démarre le démon de nettoyage au lancement de la webapp.|
|  `daemon.scheduleCleanerDaemon.interval` |  `3600` | Intervalle entre deux exécutions du démon de nettoyage, en secondes.|

 **Beans CDI** 

Tous les beans sont des beans CDI ( `@ApplicationScoped` ), découverts grâce à `META-INF/beans.xml` ; le module n'a pas de fichier de contexte Spring. Le plugin workflow découvre les deux prérequis en tant que beans `IAutomaticActionPrerequisiteService` , et retrouve le DAO de leur configuration par le nom du bean :

| Nom du bean| Classe| Rôle|
|-----------------|-----------------|-----------------|
|  `workflow-actionscheduler.prerequisiteScheduleService` |  `PrerequisiteScheduleService` | Le prérequis de planification.|
|  `workflow-actionscheduler.prerequisiteScheduleConfigService` |  `PrerequisiteScheduleConfigService` | DAO de la configuration du prérequis de planification, tel que le voit le plugin workflow : il enregistre la configuration, puis recalcule les exécutions planifiées à la demande de l'administrateur.|
|  `workflow-actionscheduler.prerequisiteRetryService` |  `PrerequisiteRetryService` | Le prérequis de rejeu.|
|  `workflow-actionscheduler.prerequisiteRetryConfigService` |  `PrerequisiteRetryConfigService` | DAO de la configuration du prérequis de rejeu, tel que le voit le plugin workflow : il enregistre la configuration, puis remet les rejeux à zéro à la demande de l'administrateur.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceService` |  `PrerequisiteScheduleResourceService` | Gestion des exécutions planifiées ; observe les événements des ressources.|
|  `workflow-actionscheduler.prerequisiteRetryResourceService` |  `PrerequisiteRetryResourceService` | Gestion des ressources dans une boucle de rejeu ; observe les événements des ressources.|
|  `workflow-actionscheduler.prerequisiteScheduleProviderService` |  `PrerequisiteScheduleProviderService` | Lit la date de référence d'une ressource au moyen des fournisseurs du workflow.|
|  `workflow-actionscheduler.prerequisiteScheduleResourceCacheService` |  `PrerequisiteScheduleResourceCacheService` | Cache des exécutions planifiées.|

 **Événements CDI** 

Le module observe les événements que Lutece émet sur les ressources, sans rien avoir à déclarer :

| Événement| Émis par| Effet|
|-----------------|-----------------|-----------------|
|  `ResourceEvent` qualifié `@Type( EventAction.UPDATE )` | Le core, après chaque action de workflow| Supprime les exécutions planifiées dans un état que la ressource a quitté, et l'entrée de rejeu d'une ressource sortie de la boucle de rejeu.|
|  `ResourceEvent` qualifié `@Type( EventAction.REMOVE )` | Un plugin qui supprime l'une de ses ressources| Supprime toutes les exécutions planifiées et entrées de rejeu de la ressource.|
|  `ResourceDeletionStartedEvent` | La tâche d'archivage du plugin workflow, avant la suppression d'une ressource| Idem.|

Un observateur ne laisse jamais un échec du nettoyage interrompre l'action qui a émis l'événement : il le journalise, et le démon rattrape.

 **Démons** 

| Id du démon| Classe| Description|
|-----------------|-----------------|-----------------|
|  `scheduleCleanerDaemon` |  `PrerequisiteScheduleCleanerDaemon` | Supprime les exécutions planifiées des ressources qui ont quitté l'état dans lequel elles avaient été planifiées. Supprime aussi les entrées de rejeu des ressources sorties de la boucle de rejeu. Les unes et les autres sont déjà supprimées sur les événements CDI des ressources ; ce démon traite les changements d'état survenus sans un tel événement. Une exécution par heure suffit.|

Le démon des actions automatiques du plugin workflow doit être activé : c'est lui qui évalue le prérequis et exécute l'action. Son intervalle borne la précision de l'exécution.

 **Caches** 

| Nom du cache| Description|
|-----------------|-----------------|
|  `PrerequisiteScheduleResourceCacheService` | Conserve en mémoire les exécutions planifiées, afin que l'évaluation du prérequis à chaque passage du démon n'interroge pas la base de données. Il est vidé sur les événements CDI des ressources.|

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

 **Prérequis de rejeu** 

Le prérequis *Rejeu après un délai* (type `workflow.prerequisite.retry` ) rejoue une action automatique après un délai, un nombre limité de fois. Il se place sur l'action automatique qui ramène une ressource d'un état d'erreur vers l'état qui a échoué. Par exemple, une action *envoi API* part de l'état *A envoyer à une API* et mène, en cas d'échec de sa tâche, vers l'état alternatif *Retour API KO* . Une action automatique *Réinitialiser l'envoi API* ramène alors la ressource de *Retour API KO* vers *A envoyer à une API* : c'est elle qui porte le prérequis de rejeu.

La configuration demande le délai avant un rejeu, en jours, heures et minutes, son augmentation d'un rejeu à l'autre et le nombre maximum de rejeux. Le délai est compté depuis l'arrivée de la ressource dans l'état d'erreur. Il est multiplié par le facteur d'augmentation après chaque rejeu : avec 10 minutes et un facteur 2, les rejeux attendent 10, 20, 40, 80 minutes ; un facteur 1 garde le même délai. Un délai croissant est plafonné à 3650 jours. Une fois le maximum atteint, l'action n'est plus exécutée et la ressource reste dans l'état d'erreur.

Les rejeux sont comptés dans l'historique de la ressource : chaque exécution de l'action écrit une ligne d'historique, alors qu'une évaluation du prérequis n'écrit rien, car un autre prérequis de l'action peut encore la retenir. À sa première évaluation pour une ressource, le prérequis note où en est l'historique de la ressource ; seuls les rejeux exécutés depuis comptent. Cette entrée est conservée tant que la ressource reste dans la boucle de rejeu, c'est-à-dire dans les états de départ ou d'arrivée de l'action. Elle est supprimée dès que la ressource en sort, par exemple vers l'état final après un envoi réussi : si la ressource revient plus tard dans la boucle, elle dispose de nouveau de tous ses rejeux. L'arrivée dans l'état d'erreur est la date de la dernière ligne d'historique de la ressource. Le formulaire de configuration indique combien de ressources ont épuisé leurs rejeux, et permet de les remettre à zéro une fois la cause des échecs corrigée.

 **Services** 

| Classe| Méthodes principales|
|-----------------|-----------------|
|  `PrerequisiteScheduleService` |  `canActionBePerformed` : planifie l'exécution à la première évaluation et laisse passer l'action une fois sa date atteinte. `planExecution` : calcule et enregistre la date d'exécution d'une ressource. `recomputeSchedules` : recalcule les exécutions planifiées d'un prérequis après une modification de sa configuration.|
|  `PrerequisiteScheduleResourceService` |  `findSchedule` , `createSchedule` , `updateSchedule` , `removeSchedule` , `markAsTriggered` : gestion des exécutions planifiées. `removeObsoleteSchedules` : supprime les exécutions des ressources qui ont quitté leur état. `onResourceUpdated` , `onResourceRemoved` , `onResourceDeletionStarted` : observateurs des événements CDI des ressources.|
|  `PrerequisiteScheduleProviderService` |  `getReferenceDate` : lit la date de référence d'une ressource à partir des signets configurés. `getProviders` , `getMarkers` : fournisseurs et signets proposés dans le formulaire de configuration.|
|  `PrerequisiteRetryService` |  `canActionBePerformed` : laisse passer l'action quand le délai depuis l'arrivée dans l'état est écoulé et qu'il reste des rejeux. `onConfigurationUpdated` : remet les rejeux à zéro à la demande de l'administrateur.|
|  `PrerequisiteRetryResourceService` |  `getRetryCount` : compte les rejeux d'une ressource dans son historique, et note son entrée dans la boucle à la première évaluation. `countExhausted` : compte les ressources dont les rejeux sont épuisés. `removeObsoleteEntries` : supprime les entrées des ressources sorties de la boucle de rejeu. `onResourceUpdated` , `onResourceRemoved` , `onResourceDeletionStarted` : observateurs des événements CDI des ressources.|
|  `ScheduleDateCalculator` |  `computeExecutionDate` : calcule la date d'exécution à partir de la configuration, de la date de première évaluation et de la date de référence.|

 **Migration depuis le prérequis de durée** 

Le script `src/site/resources/sql/migrate_prerequisite_duration_to_schedule.sql` convertit les prérequis `duration` du plugin workflow en exécutions planifiées (mode `DELAY` ). Les durées sont arrondies à la minute inférieure, et les prérequis portés par des actions manuelles ou automatiques réflexives ne sont pas migrés. Il n'est pas exécuté automatiquement : lisez ses vérifications et exécutez-le manuellement, dans une transaction.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-workflow-actionscheduler/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*