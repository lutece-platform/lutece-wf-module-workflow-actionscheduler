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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteRetryConfig;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfig;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IAutomaticActionPrerequisiteService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceWorkflowService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.service.util.AppLogService;
import fr.paris.lutece.util.html.HtmlTemplate;

/**
 * Prerequisite that retries an automatic action after a delay, a limited number of times.
 *
 * It is meant for the action that takes a resource back from an error state to the state that failed — an API call that
 * sends the resource to an alternative state when it fails, for instance. The action is let through once the resource
 * has stayed in the error state for the configured delay, and only as long as it has been performed fewer times than
 * the configured maximum on the resource. Past that, the resource stays in the error state.
 *
 * The delay counts from the arrival of the resource in its state, the date of the last line of its history, as the
 * duration prerequisite of the workflow plugin reads it. It may grow from one retry to the next, by
 * a configured multiplier, so that a remote service down for a while is not called at a steady pace.
 *
 * The retries are the lines of the history of the resource for the action, written since the resource entered the retry
 * loop — the states the action starts from and the state it leads to. The count starts over when the resource leaves
 * the loop : a resource sent again to the API later on is given its full number of attempts.
 */
@ApplicationScoped
@Named( PrerequisiteRetryService.BEAN_NAME )
public class PrerequisiteRetryService implements IAutomaticActionPrerequisiteService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteRetryService";

    /**
     * The i18n key of the title of this prerequisite
     */
    public static final String PREREQUISITE_TITLE_I18N = "module.workflow.actionscheduler.prerequisite_retry_title";

    private static final String TEMPLATE_RETRY_PREREQUISITE_CONFIG = "admin/plugins/workflow/modules/actionscheduler/prerequisite_retry_config.html";
    private static final String PARAMETER_ID_PREREQUISITE = "id_prerequisite";
    private static final String MARK_CONFIG = "config";
    private static final String MARK_EXHAUSTED_COUNT = "exhausted_count";

    @Inject
    private IActionService _actionService;

    @Inject
    private IResourceWorkflowService _resourceWorkflowService;

    @Inject
    private IResourceHistoryService _resourceHistoryService;

    @Inject
    private PrerequisiteRetryResourceService _retryResourceService;

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPrerequisiteType( )
    {
        return PrerequisiteRetryConfig.PREREQUISITE_TYPE;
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
        return new PrerequisiteRetryConfig( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getConfigurationDaoBeanName( )
    {
        return PrerequisiteRetryConfigService.BEAN_NAME;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getConfigHtml( IPrerequisiteConfig config, HttpServletRequest request, Locale locale )
    {
        PrerequisiteRetryConfig retryConfig = config instanceof PrerequisiteRetryConfig ? (PrerequisiteRetryConfig) config : new PrerequisiteRetryConfig( );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_CONFIG, retryConfig );
        model.put( MARK_EXHAUSTED_COUNT, countExhausted( request, retryConfig ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_RETRY_PREREQUISITE_CONFIG, locale, model );

        return template.getHtml( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean canActionBePerformed( int nIdResource, String strResourceType, IPrerequisiteConfig config, int nIdAction )
    {
        if ( !( config instanceof PrerequisiteRetryConfig ) )
        {
            AppLogService.error( "Retry prerequisite : unexpected configuration for action {}", nIdAction );

            return false;
        }

        PrerequisiteRetryConfig retryConfig = (PrerequisiteRetryConfig) config;
        Action action = _actionService.findByPrimaryKeyWithoutIcon( nIdAction );

        if ( action == null || action.getWorkflow( ) == null )
        {
            AppLogService.error( "Retry prerequisite : no workflow found for action {}", nIdAction );

            return false;
        }

        int nIdWorkflow = action.getWorkflow( ).getId( );
        ResourceWorkflow resourceWorkflow = _resourceWorkflowService.findByPrimaryKey( nIdResource, strResourceType, nIdWorkflow );

        if ( resourceWorkflow == null || resourceWorkflow.getState( ) == null )
        {
            return false;
        }

        int nRetryCount = _retryResourceService.getRetryCount( retryConfig.getIdPrerequisite( ), nIdResource, strResourceType, nIdWorkflow );

        if ( !RetryPolicy.hasRetriesLeft( nRetryCount, retryConfig.getMaxRetries( ) ) )
        {
            AppLogService.debug( "Retry prerequisite {} : the {} retries of the resource {} of type {} are used up", retryConfig.getIdPrerequisite( ),
                    nRetryCount, nIdResource, strResourceType );

            return false;
        }

        ResourceHistory lastHistory = _resourceHistoryService.getLastHistoryResource( nIdResource, strResourceType, nIdWorkflow );
        Timestamp arrivalDate = lastHistory == null ? null : lastHistory.getCreationDate( );
        Duration delay = RetryPolicy.computeDelay( retryConfig.getDelay( ), retryConfig.getDelayMultiplier( ), nRetryCount );

        return RetryPolicy.isDelayElapsed( arrivalDate == null ? null : arrivalDate.toLocalDateTime( ), delay, LocalDateTime.now( ) );
    }

    /**
     * Called by {@link PrerequisiteRetryConfigService} once the configuration of a prerequisite has been updated.
     *
     * Resets the counters of the resources when the administrator asked for it, so that the resources whose retries are
     * used up are retried again — once the remote service is repaired, for instance.
     *
     * @param config
     *            the configuration just stored
     */
    public void onConfigurationUpdated( IPrerequisiteConfig config )
    {
        if ( config instanceof PrerequisiteRetryConfig && ( (PrerequisiteRetryConfig) config ).isResetCounters( ) )
        {
            _retryResourceService.removeEntriesByPrerequisite( config.getIdPrerequisite( ) );
            AppLogService.info( "Retry prerequisite {} : the counters of the resources have been reset", config.getIdPrerequisite( ) );
        }
    }

    /**
     * Called by {@link PrerequisiteRetryConfigService} once the configuration of a prerequisite has been removed : drops
     * the entries of the resources in its loop.
     *
     * @param nIdPrerequisite
     *            the id of the removed prerequisite
     */
    public void onConfigurationRemoved( int nIdPrerequisite )
    {
        _retryResourceService.removeEntriesByPrerequisite( nIdPrerequisite );
    }

    /**
     * Count the resources that have used up the retries of the prerequisite being configured. Zero when the
     * prerequisite is being created.
     *
     * @param request
     *            the request of the configuration form
     * @param config
     *            the configuration being edited
     * @return the number of resources whose retries are used up
     */
    private int countExhausted( HttpServletRequest request, PrerequisiteRetryConfig config )
    {
        String strIdPrerequisite = request == null ? null : request.getParameter( PARAMETER_ID_PREREQUISITE );

        if ( !StringUtils.isNumeric( strIdPrerequisite ) )
        {
            return 0;
        }

        return _retryResourceService.countExhausted( Integer.parseInt( strIdPrerequisite ), config.getMaxRetries( ) );
    }
}
