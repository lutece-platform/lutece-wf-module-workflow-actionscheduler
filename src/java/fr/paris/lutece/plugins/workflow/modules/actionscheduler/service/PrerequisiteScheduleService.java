/*
 * Copyright (c) 2002-2025, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.modules.actionscheduler.service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleBase;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleDirection;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleMode;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfig;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IAutomaticActionPrerequisiteService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceWorkflowService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.service.util.AppLogService;
import fr.paris.lutece.util.ReferenceList;
import fr.paris.lutece.util.html.HtmlTemplate;

/**
 * Prerequisite that delays the execution of an action until a computed date.
 *
 * The execution date of a resource is computed once, on the first evaluation of the prerequisite, and persisted : the
 * following evaluations — one per resource on each pass of the
 * {@link fr.paris.lutece.plugins.workflow.service.prerequisite.AutomaticActionDaemon} — are a cached read and a
 * comparison, with no query at all.
 *
 * Once satisfied, a planned execution is marked as triggered and never lets the action through again : an action
 * looping on its own state is thereby performed once per stay of the resource in the state. A planned execution stops
 * being valid when the resource changes state : it is then dropped by {@link PrerequisiteScheduleResourceService}, which
 * observes the events the workflow fires after each action, or by the
 * {@link fr.paris.lutece.plugins.workflow.modules.actionscheduler.daemon.PrerequisiteScheduleCleanerDaemon}.
 */
@ApplicationScoped
@Named( PrerequisiteScheduleService.BEAN_NAME )
public class PrerequisiteScheduleService implements IAutomaticActionPrerequisiteService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleService";

    /**
     * The i18n key of the title of this prerequisite
     */
    public static final String PREREQUISITE_TITLE_I18N = "module.workflow.actionscheduler.prerequisite_title";

    /**
     * The name of the bean the workflow plugin stores the configuration through
     */
    public static final String PREREQUISITE_CONFIG_DAO_BEAN_NAME = PrerequisiteScheduleConfigService.BEAN_NAME;

    private static final String TEMPLATE_SCHEDULE_PREREQUISITE_CONFIG = "admin/plugins/workflow/modules/actionscheduler/prerequisite_schedule_config.html";
    private static final String PARAMETER_ID_PREREQUISITE = "id_prerequisite";
    private static final String PARAMETER_ID_ACTION = "id_action";
    private static final String MARK_CONFIG = "config";
    private static final String MARK_MODES_LIST = "modes_list";
    private static final String MARK_BASES_LIST = "bases_list";
    private static final String MARK_MODES_BY_BASE = "modes_by_base";
    private static final String MARK_SELECTED_BASE = "selected_base";
    private static final String MARK_DIRECTIONS_LIST = "directions_list";
    private static final String MARK_PROVIDERS_LIST = "providers_list";
    private static final String MARK_MARKERS_BY_PROVIDER = "markers_by_provider";
    private static final String MARK_SCHEDULED_COUNT = "scheduled_count";

    @Inject
    private IActionService _actionService;

    @Inject
    private IResourceWorkflowService _resourceWorkflowService;

    @Inject
    private IResourceHistoryService _resourceHistoryService;

    @Inject
    private PrerequisiteScheduleResourceService _scheduleResourceService;

    @Inject
    private PrerequisiteScheduleProviderService _providerService;

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPrerequisiteType( )
    {
        return PrerequisiteScheduleConfig.PREREQUISITE_TYPE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTitleI18nKey( )
    {
        return PREREQUISITE_TITLE_I18N;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasConfiguration( )
    {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IPrerequisiteConfig getEmptyConfiguration( )
    {
        return new PrerequisiteScheduleConfig( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getConfigurationDaoBeanName( )
    {
        return PREREQUISITE_CONFIG_DAO_BEAN_NAME;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getConfigHtml( IPrerequisiteConfig config, HttpServletRequest request, Locale locale )
    {
        PrerequisiteScheduleConfig scheduleConfig = config instanceof PrerequisiteScheduleConfig ? (PrerequisiteScheduleConfig) config
                : new PrerequisiteScheduleConfig( );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_CONFIG, scheduleConfig );
        model.put( MARK_MODES_LIST, getModesReferenceList( locale ) );
        model.put( MARK_BASES_LIST, getBasesReferenceList( locale ) );
        model.put( MARK_MODES_BY_BASE, getModesByBase( locale ) );
        model.put( MARK_SELECTED_BASE, ScheduleBase.fromMode( scheduleConfig.getScheduleModeValue( ) ).name( ) );
        model.put( MARK_DIRECTIONS_LIST, getDirectionsReferenceList( locale ) );
        model.put( MARK_SCHEDULED_COUNT, countPlannedExecutions( request ) );

        Map<String, String> mapProviders = _providerService.getProviders( getConfiguredAction( request ) );
        keepConfiguredProvider( mapProviders, scheduleConfig );
        model.put( MARK_PROVIDERS_LIST, getProvidersReferenceList( mapProviders ) );
        model.put( MARK_MARKERS_BY_PROVIDER, getMarkersByProvider( mapProviders ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_SCHEDULE_PREREQUISITE_CONFIG, locale, model );

        return template.getHtml( );
    }

    /**
     * Add the provider of an existing configuration to the offered providers when the managers no longer list it — a
     * form detached from the workflow, for instance.
     *
     * Without this the form would show no provider and no marker for a configuration that holds both, and saving it
     * would silently drop them.
     *
     * @param mapProviders
     *            the providers offered by the managers, completed in place
     * @param config
     *            the configuration being edited
     */
    private void keepConfiguredProvider( Map<String, String> mapProviders, PrerequisiteScheduleConfig config )
    {
        String strCompleteProviderId = config.getProviderValue( );

        if ( strCompleteProviderId == null || mapProviders.containsKey( strCompleteProviderId ) )
        {
            return;
        }

        String strLabel = _providerService.getProviderLabel( strCompleteProviderId );

        if ( strLabel != null )
        {
            mapProviders.put( strCompleteProviderId, strLabel );
        }
    }

    /**
     * Find the action the prerequisite being configured belongs to. The configuration form always carries the id of the
     * action, whether the prerequisite is being created or modified.
     *
     * @param request
     *            the request of the configuration form
     * @return the action, or null when the request does not name one
     */
    private Action getConfiguredAction( HttpServletRequest request )
    {
        String strIdAction = request == null ? null : request.getParameter( PARAMETER_ID_ACTION );

        if ( !StringUtils.isNumeric( strIdAction ) )
        {
            return null;
        }

        return _actionService.findByPrimaryKeyWithoutIcon( Integer.parseInt( strIdAction ) );
    }

    /**
     * Build the list of the providers that can supply a reference date, for the selection in the configuration form.
     *
     * The list opens on an empty entry, so that "no provider chosen" is a value the select can hold : without it the
     * select would show its first provider as chosen while the configuration holds none, and the markers — which follow
     * the provider of the configuration — would look empty for no reason.
     *
     * Without any provider the list is empty, not reduced to that empty entry : the form then tells the administrator
     * that no provider is declared instead of offering a mandatory choice with nothing to choose.
     *
     * @param mapProviders
     *            the providers, keyed by their complete id
     * @return the list of providers, empty when there is none
     */
    private ReferenceList getProvidersReferenceList( Map<String, String> mapProviders )
    {
        ReferenceList listProviders = new ReferenceList( );

        if ( mapProviders.isEmpty( ) )
        {
            return listProviders;
        }

        listProviders.addItem( StringUtils.EMPTY, StringUtils.EMPTY );

        for ( Map.Entry<String, String> entry : mapProviders.entrySet( ) )
        {
            listProviders.addItem( entry.getKey( ), entry.getValue( ) );
        }

        return listProviders;
    }

    /**
     * Build the markers of every available provider, keyed by the complete id of the provider.
     *
     * The markers of all the providers are sent to the form at once, so that changing the provider updates the list of
     * markers without a round trip to the server — the configuration of a prerequisite is embedded in a larger form,
     * which a reload would discard.
     *
     * @param mapProviders
     *            the providers, keyed by their complete id
     * @return the markers of each provider, keyed by the complete id of the provider
     */
    private Map<String, ReferenceList> getMarkersByProvider( Map<String, String> mapProviders )
    {
        Map<String, ReferenceList> mapMarkers = new HashMap<>( );

        for ( String strCompleteProviderId : mapProviders.keySet( ) )
        {
            ReferenceList listMarkers = new ReferenceList( );
            listMarkers.addItem( StringUtils.EMPTY, StringUtils.EMPTY );

            for ( Map.Entry<String, String> entry : _providerService.getMarkers( strCompleteProviderId ).entrySet( ) )
            {
                listMarkers.addItem( entry.getKey( ), entry.getValue( ) );
            }

            mapMarkers.put( strCompleteProviderId, listMarkers );
        }

        return mapMarkers;
    }

    /**
     * Build the list of the bases the execution date can be computed from, for the selection in the configuration form
     *
     * @param locale
     *            the locale of the labels
     * @return the list of bases
     */
    private ReferenceList getBasesReferenceList( Locale locale )
    {
        ReferenceList listBases = new ReferenceList( );

        for ( ScheduleBase base : ScheduleBase.values( ) )
        {
            if ( !base.getModes( ).isEmpty( ) )
            {
                listBases.addItem( base.name( ), I18nService.getLocalizedString( base.getTitleI18nKey( ), locale ) );
            }
        }

        return listBases;
    }

    /**
     * Build the modes of every base, keyed by the name of the base.
     *
     * The modes of all the bases are sent to the form at once, so that changing the base narrows the modes offered
     * without a round trip to the server.
     *
     * @param locale
     *            the locale of the labels
     * @return the modes of each base, keyed by the name of the base
     */
    private Map<String, ReferenceList> getModesByBase( Locale locale )
    {
        Map<String, ReferenceList> mapModes = new HashMap<>( );

        for ( ScheduleBase base : ScheduleBase.values( ) )
        {
            ReferenceList listModes = new ReferenceList( );

            for ( ScheduleMode mode : base.getModes( ) )
            {
                listModes.addItem( mode.name( ), I18nService.getLocalizedString( mode.getTitleI18nKey( ), locale ) );
            }

            mapModes.put( base.name( ), listModes );
        }

        return mapModes;
    }

    /**
     * Build the list of the directions of the delay, for the selection in the configuration form
     *
     * @param locale
     *            the locale of the labels
     * @return the list of directions
     */
    private ReferenceList getDirectionsReferenceList( Locale locale )
    {
        ReferenceList listDirections = new ReferenceList( );

        for ( ScheduleDirection direction : ScheduleDirection.values( ) )
        {
            listDirections.addItem( direction.name( ), I18nService.getLocalizedString( direction.getTitleI18nKey( ), locale ) );
        }

        return listDirections;
    }

    /**
     * {@inheritDoc}
     *
     * On the first evaluation of the prerequisite for a resource, the execution is planned and the action waits for it;
     * nothing is let through when the configuration produces no date, or when a concurrent evaluation has already planned
     * and triggered the execution. Once its date has passed, the planned execution is claimed as triggered : only the
     * evaluation that wins the claim lets the action through.
     */
    @Override
    public boolean canActionBePerformed( int nIdResource, String strResourceType, IPrerequisiteConfig config, int nIdAction )
    {
        if ( !( config instanceof PrerequisiteScheduleConfig ) )
        {
            AppLogService.error( "Schedule prerequisite : unexpected configuration for action {}", nIdAction );

            return false;
        }

        PrerequisiteScheduleConfig scheduleConfig = (PrerequisiteScheduleConfig) config;
        Action action = _actionService.findByPrimaryKeyWithoutIcon( nIdAction );

        if ( action == null || action.getWorkflow( ) == null )
        {
            AppLogService.error( "Schedule prerequisite : no workflow found for action {}", nIdAction );

            return false;
        }

        int nIdWorkflow = action.getWorkflow( ).getId( );
        PrerequisiteScheduleResource schedule = _scheduleResourceService.findSchedule( scheduleConfig.getIdPrerequisite( ), nIdResource, strResourceType );

        if ( schedule != null && schedule.isTriggered( ) )
        {
            return false;
        }

        if ( schedule == null )
        {
            schedule = planExecution( scheduleConfig, nIdResource, strResourceType, nIdWorkflow );

            if ( schedule == null || schedule.isTriggered( ) )
            {
                return false;
            }
        }
        else
        {
            refreshScheduleDate( scheduleConfig, schedule );
        }

        if ( schedule.getScheduleDate( ).after( new Timestamp( System.currentTimeMillis( ) ) ) )
        {
            return false;
        }

        return _scheduleResourceService.markAsTriggered( schedule );
    }

    /**
     * Recompute the execution date of a planned execution from the current reference date of the resource, when the
     * configuration asks for it. Only the PROVIDER_DATE mode has a reference date that can move : the other modes
     * compute from the date of the first evaluation, which never changes, so their planned date is left alone.
     *
     * A reference date that has become unreadable leaves the planned date untouched : the execution keeps the date it
     * was given rather than being silently postponed for ever.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param schedule
     *            the planned execution, updated in place when its date has moved
     */
    private void refreshScheduleDate( PrerequisiteScheduleConfig config, PrerequisiteScheduleResource schedule )
    {
        if ( config.getScheduleModeValue( ) != ScheduleMode.PROVIDER_DATE || !config.isRefreshOnEvaluation( ) )
        {
            return;
        }

        LocalDateTime referenceDate = getReferenceDate( config, schedule.getIdResource( ), schedule.getResourceType( ), schedule.getIdWorkflow( ) );
        LocalDateTime executionDate = ScheduleDateCalculator.computeExecutionDate( config, schedule.getFirstTestDate( ).toLocalDateTime( ), referenceDate );

        if ( executionDate == null )
        {
            return;
        }

        Timestamp scheduleDate = Timestamp.valueOf( executionDate );

        if ( !scheduleDate.equals( schedule.getScheduleDate( ) ) )
        {
            schedule.setScheduleDate( scheduleDate );
            _scheduleResourceService.updateSchedule( schedule );
        }
    }

    /**
     * Whether the execution date of a configuration is computed from a date held by the resource. Only those modes are
     * arbitrated : a delay counted from the arrival in the state is planned once and fires once, whereas a date read
     * from the resource is recomputed on every pass and would fire again and again.
     *
     * @param config
     *            the configuration of the prerequisite
     * @return true if the mode reads a date from the resource
     */
    private boolean isBasedOnAResourceDate( PrerequisiteScheduleConfig config )
    {
        ScheduleMode mode = config.getScheduleModeValue( );

        return mode == ScheduleMode.PROVIDER_DATE || mode == ScheduleMode.PROVIDER_DATE_AT_TIME;
    }

    /**
     * Decide whether an execution may be planned, given what is already planned for the resource in this state, and
     * clear what it supersedes.
     *
     * Several actions leading back to the state they leave — a reminder two hours before an appointment, another one
     * hour before — each carry their own schedule. Only one execution is kept pending at a time, the earliest, and a
     * date already behind is never planned : that is what keeps an action that returns to its own state from firing on
     * every pass of the daemon once its moment has passed.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param resourceWorkflow
     *            the resource, in the state the action leaves
     * @param executionDate
     *            the computed execution date
     * @return true if the execution may be planned
     */
    private boolean arbitrate( PrerequisiteScheduleConfig config, ResourceWorkflow resourceWorkflow, LocalDateTime executionDate )
    {
        if ( ScheduleArbitration.isBehind( executionDate, LocalDateTime.now( ) ) )
        {
            AppLogService.debug( "Schedule prerequisite {} : the execution date {} of the resource {} is behind, nothing is planned",
                    config.getIdPrerequisite( ), executionDate, resourceWorkflow.getIdResource( ) );

            return false;
        }

        int nIdState = resourceWorkflow.getState( ).getId( );
        List<PrerequisiteScheduleResource> listPlanned = _scheduleResourceService.findSchedulesByResourceAndState( resourceWorkflow.getIdResource( ),
                resourceWorkflow.getResourceType( ), resourceWorkflow.getWorkflow( ).getId( ), nIdState );

        for ( PrerequisiteScheduleResource superseded : ScheduleArbitration.getSupersededSchedules( executionDate, listPlanned ) )
        {
            _scheduleResourceService.removeSchedule( superseded.getIdPrerequisite( ), superseded.getIdResource( ), superseded.getResourceType( ) );
        }

        return !ScheduleArbitration.isCoveredByAnEarlierSchedule( executionDate, listPlanned );
    }

    /**
     * The moment the resource entered the state the action leaves, which the delays count from.
     *
     * It is the date of the last line of the history of the resource : the action that brought the resource into its
     * state, as the duration prerequisite of the workflow plugin reads it. A resource with no history has not left its
     * initial state through an action : the delay then counts from now, which is the first moment the prerequisite
     * could observe it.
     *
     * Counting from this date rather than from the first observation matters : the prerequisites are evaluated by a
     * daemon, so a first observation lands anywhere within its interval after the arrival, and every delay would be
     * stretched by that much.
     *
     * @param resourceWorkflow
     *            the resource, already loaded
     * @return the date the resource entered its state
     */
    private LocalDateTime getStateArrivalDate( ResourceWorkflow resourceWorkflow )
    {
        ResourceHistory lastHistory = _resourceHistoryService.getLastHistoryResource( resourceWorkflow.getIdResource( ), resourceWorkflow.getResourceType( ),
                resourceWorkflow.getWorkflow( ).getId( ) );

        return lastHistory == null || lastHistory.getCreationDate( ) == null ? LocalDateTime.now( ) : lastHistory.getCreationDate( ).toLocalDateTime( );
    }

    /**
     * Read the reference date of a resource, for the only mode that has one. The other modes never call the provider :
     * their execution date is a function of the date of the first evaluation alone.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the reference date, or null when the mode has none or the resource gives none
     */
    private LocalDateTime getReferenceDate( PrerequisiteScheduleConfig config, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        if ( config.getScheduleModeValue( ) != ScheduleMode.PROVIDER_DATE && config.getScheduleModeValue( ) != ScheduleMode.PROVIDER_DATE_AT_TIME )
        {
            return null;
        }

        return _providerService.getReferenceDate( config, nIdResource, strResourceType, nIdWorkflow );
    }

    /**
     * Plan the execution of the action on a resource, from the current date. Does nothing when the resource is not in
     * the workflow yet, or when the configuration cannot produce an execution date.
     *
     * The prerequisite may be evaluated at the same time by the daemon and by a request : the execution planned by the
     * evaluation that came first is then kept, and returned.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the planned execution, or null if the execution could not be planned
     */
    public PrerequisiteScheduleResource planExecution( PrerequisiteScheduleConfig config, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        ResourceWorkflow resourceWorkflow = _resourceWorkflowService.findByPrimaryKey( nIdResource, strResourceType, nIdWorkflow );

        if ( resourceWorkflow == null || resourceWorkflow.getState( ) == null )
        {
            return null;
        }

        LocalDateTime firstTestDate = getStateArrivalDate( resourceWorkflow );
        LocalDateTime referenceDate = getReferenceDate( config, nIdResource, strResourceType, nIdWorkflow );
        LocalDateTime executionDate = ScheduleDateCalculator.computeExecutionDate( config, firstTestDate, referenceDate );

        if ( executionDate == null )
        {
            AppLogService.error( "Schedule prerequisite {} : the configuration does not produce any execution date", config.getIdPrerequisite( ) );

            return null;
        }

        if ( isBasedOnAResourceDate( config ) && !arbitrate( config, resourceWorkflow, executionDate ) )
        {
            return null;
        }

        PrerequisiteScheduleResource schedule = new PrerequisiteScheduleResource( config.getIdPrerequisite( ), nIdResource, strResourceType );
        schedule.setIdWorkflow( nIdWorkflow );
        schedule.setIdState( resourceWorkflow.getState( ).getId( ) );
        schedule.setFirstTestDate( Timestamp.valueOf( firstTestDate ) );
        schedule.setScheduleDate( Timestamp.valueOf( executionDate ) );

        if ( !_scheduleResourceService.createScheduleIfAbsent( schedule ) )
        {
            return _scheduleResourceService.findSchedule( config.getIdPrerequisite( ), nIdResource, strResourceType );
        }

        return schedule;
    }

    /**
     * Called by {@link PrerequisiteScheduleConfigService} once the configuration of a prerequisite has been updated.
     *
     * The executions already planned keep the date computed with the previous configuration, unless the administrator
     * asked for their recomputation in the configuration form.
     *
     * @param config
     *            the configuration just stored
     */
    public void onConfigurationUpdated( IPrerequisiteConfig config )
    {
        if ( !( config instanceof PrerequisiteScheduleConfig ) )
        {
            return;
        }

        PrerequisiteScheduleConfig scheduleConfig = (PrerequisiteScheduleConfig) config;

        if ( scheduleConfig.isRecomputeSchedules( ) )
        {
            recomputeSchedules( scheduleConfig, scheduleConfig.isDeleteExpiredSchedules( ) );
        }
    }

    /**
     * Called by {@link PrerequisiteScheduleConfigService} once the configuration of a prerequisite has been removed :
     * drops the executions planned for it.
     *
     * @param nIdPrerequisite
     *            the id of the removed prerequisite
     */
    public void onConfigurationRemoved( int nIdPrerequisite )
    {
        _scheduleResourceService.removeSchedulesByPrerequisite( nIdPrerequisite );
    }

    /**
     * Recompute the execution date of every execution already planned for a prerequisite, from the date of the first
     * evaluation of the prerequisite for each resource. The executions already triggered are left alone : the action
     * has been performed, and recomputing their date would let it through again.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param bDeleteExpired
     *            when true, the planned executions whose recomputed date is already past are dropped instead of being
     *            stored : they are planned again from scratch by the daemon, as if the resource had just entered the
     *            state. When false they are kept, and the action is performed on the next pass of the daemon.
     * @return the number of planned executions updated and the number of planned executions dropped
     */
    public int [ ] recomputeSchedules( PrerequisiteScheduleConfig config, boolean bDeleteExpired )
    {
        int nUpdated = 0;
        int nDeleted = 0;
        Timestamp now = new Timestamp( System.currentTimeMillis( ) );

        for ( PrerequisiteScheduleResource schedule : _scheduleResourceService.findSchedulesByPrerequisite( config.getIdPrerequisite( ) ) )
        {
            if ( schedule.getFirstTestDate( ) == null || schedule.isTriggered( ) )
            {
                continue;
            }

            LocalDateTime referenceDate = getReferenceDate( config, schedule.getIdResource( ), schedule.getResourceType( ), schedule.getIdWorkflow( ) );
            LocalDateTime executionDate = ScheduleDateCalculator.computeExecutionDate( config, schedule.getFirstTestDate( ).toLocalDateTime( ), referenceDate );

            if ( executionDate == null )
            {
                AppLogService.error( "Schedule prerequisite {} : no execution date could be recomputed for the resource {} of type {}",
                        config.getIdPrerequisite( ), schedule.getIdResource( ), schedule.getResourceType( ) );

                continue;
            }

            Timestamp scheduleDate = Timestamp.valueOf( executionDate );

            if ( bDeleteExpired && scheduleDate.before( now ) )
            {
                _scheduleResourceService.removeSchedule( schedule.getIdPrerequisite( ), schedule.getIdResource( ), schedule.getResourceType( ) );
                nDeleted++;
            }
            else
                if ( !scheduleDate.equals( schedule.getScheduleDate( ) ) )
                {
                    schedule.setScheduleDate( scheduleDate );
                    _scheduleResourceService.updateSchedule( schedule );
                    nUpdated++;
                }
        }

        AppLogService.info( "Schedule prerequisite {} : {} planned execution(s) recomputed, {} dropped", config.getIdPrerequisite( ), nUpdated, nDeleted );

        return new int [ ] {
                nUpdated, nDeleted
        };
    }

    /**
     * Count the executions already planned for the prerequisite being configured. Zero when the prerequisite is being
     * created : nothing is planned yet, and the form has no reason to offer the recomputation of the planned
     * executions.
     *
     * @param request
     *            the request of the configuration form
     * @return the number of planned executions
     */
    private int countPlannedExecutions( HttpServletRequest request )
    {
        String strIdPrerequisite = request == null ? null : request.getParameter( PARAMETER_ID_PREREQUISITE );

        if ( !StringUtils.isNumeric( strIdPrerequisite ) )
        {
            return 0;
        }

        return _scheduleResourceService.findSchedulesByPrerequisite( Integer.parseInt( strIdPrerequisite ) ).size( );
    }

    /**
     * Build the list of the schedule modes that can be selected in the configuration form
     *
     * @param locale
     *            the locale
     * @return the list of modes
     */
    private ReferenceList getModesReferenceList( Locale locale )
    {
        ReferenceList refList = new ReferenceList( );

        for ( ScheduleMode mode : ScheduleMode.getImplementedModes( ) )
        {
            refList.addItem( mode.name( ), I18nService.getLocalizedString( mode.getTitleI18nKey( ), locale ) );
        }

        return refList;
    }
}
