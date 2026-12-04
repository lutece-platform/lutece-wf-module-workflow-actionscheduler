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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.service.provider.ProviderManagerUtil;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.provider.IProvider;
import fr.paris.lutece.plugins.workflowcore.service.provider.IProviderManager;
import fr.paris.lutece.plugins.workflowcore.service.provider.InfoMarker;
import fr.paris.lutece.plugins.workflowcore.service.provider.ProviderDescription;
import fr.paris.lutece.portal.service.util.AppLogService;

/**
 * Reads the reference date of the PROVIDER_DATE mode from the resource followed by the workflow, through the markers of
 * a provider.
 *
 * The providers of the workflow are the ones the notification tasks already use : a provider manager is a bean of type
 * {@link IProviderManager}, it describes one provider per resource collection it knows of — one per form for the
 * forms provider manager — and each provider exposes the data of a resource as a collection of named
 * {@link InfoMarker}, the markers the administrators call "signets".
 *
 * Two impedance mismatches are absorbed here :
 * <ul>
 * <li>the provider managers list their providers for a task, when a prerequisite has none : the action of the
 * prerequisite is carried to them by a {@link ActionAsTaskAdapter} ;</li>
 * <li>a provider is created for a {@link ResourceHistory}, when the evaluation of a prerequisite only knows the
 * resource : an unpersisted history is built to carry the resource, which is what the providers read from it.</li>
 * </ul>
 */
@ApplicationScoped
@Named( PrerequisiteScheduleProviderService.BEAN_NAME )
public class PrerequisiteScheduleProviderService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleProviderService";

    @Inject
    @Any
    private Instance<IProviderManager> _providerManagers;

    /**
     * Read the reference date of a resource, as the value of the configured date marker of the configured provider. The
     * time of the day comes from the configured time marker when there is one, and defaults to midnight.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the reference date, or null when the provider, the marker or its value cannot be read
     */
    public LocalDateTime getReferenceDate( PrerequisiteScheduleConfig config, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        Map<String, String> mapMarkerValues = getMarkerValues( config, nIdResource, strResourceType, nIdWorkflow );

        if ( mapMarkerValues.isEmpty( ) )
        {
            return null;
        }

        String strDateValue = mapMarkerValues.get( config.getDateMarker( ) );
        LocalDateTime dateAndTime = parseDateAndTime( config, strDateValue );

        if ( dateAndTime != null )
        {
            return dateAndTime;
        }

        LocalDate date = parseDate( config, strDateValue );

        if ( date == null )
        {
            return null;
        }

        LocalTime time = parseTime( config, mapMarkerValues.get( config.getTimeMarker( ) ) );

        return date.atTime( time == null ? LocalTime.MIDNIGHT : time );
    }

    /**
     * Give the providers that can supply a reference date for the action of a prerequisite, as a map of the complete id
     * of each provider to its label. The providers of every provider manager of the context are listed, restricted by
     * each manager to the workflow of the action.
     *
     * @param action
     *            the action the prerequisite belongs to
     * @return the providers, keyed by their complete id, in the order the managers gave them
     */
    public Map<String, String> getProviders( Action action )
    {
        Map<String, String> mapProviders = new LinkedHashMap<>( );

        if ( action == null )
        {
            return mapProviders;
        }

        ActionAsTaskAdapter task = new ActionAsTaskAdapter( action );

        for ( IProviderManager manager : _providerManagers )
        {
            for ( ProviderDescription description : getProviderDescriptions( manager, task ) )
            {
                mapProviders.put( ProviderManagerUtil.buildCompleteProviderId( manager.getId( ), description.getId( ) ), description.getLabel( ) );
            }
        }

        return mapProviders;
    }

    /**
     * Give the markers a provider exposes, as a map of the name of each marker to its description. These are the
     * markers an administrator chooses the reference date from.
     *
     * @param strCompleteProviderId
     *            the complete id of the provider
     * @return the markers, keyed by their name, in the order the provider gave them
     */
    public Map<String, String> getMarkers( String strCompleteProviderId )
    {
        Map<String, String> mapMarkers = new LinkedHashMap<>( );
        ProviderDescription description = getProviderDescription( strCompleteProviderId );

        if ( description == null || description.getMarkerDescriptions( ) == null )
        {
            return mapMarkers;
        }

        for ( InfoMarker marker : description.getMarkerDescriptions( ) )
        {
            mapMarkers.put( marker.getMarker( ), StringUtils.defaultIfBlank( marker.getDescription( ), marker.getMarker( ) ) );
        }

        return mapMarkers;
    }

    /**
     * Give the label of a provider, from its complete id. Answers for any existing provider, including the ones a
     * manager does not offer to this action anymore.
     *
     * @param strCompleteProviderId
     *            the complete id of the provider
     * @return the label, or null when the provider cannot be found
     */
    public String getProviderLabel( String strCompleteProviderId )
    {
        ProviderDescription description = getProviderDescription( strCompleteProviderId );

        return description == null ? null : description.getLabel( );
    }

    /**
     * Give the description of a provider, from its complete id
     *
     * @param strCompleteProviderId
     *            the complete id of the provider
     * @return the description, or null when the provider cannot be found
     */
    private ProviderDescription getProviderDescription( String strCompleteProviderId )
    {
        if ( StringUtils.isBlank( strCompleteProviderId ) )
        {
            return null;
        }

        IProviderManager manager = ProviderManagerUtil.retrieveProviderManager( ProviderManagerUtil.fetchProviderManagerId( strCompleteProviderId ) );

        if ( manager == null )
        {
            return null;
        }

        try
        {
            return manager.getProviderDescription( ProviderManagerUtil.fetchProviderId( strCompleteProviderId ) );
        }
        catch( Exception e )
        {
            AppLogService.error( "Schedule prerequisite : the provider {} could not be described", strCompleteProviderId, e );

            return null;
        }
    }

    /**
     * Give the providers of one provider manager, tolerating a manager that cannot answer for a prerequisite. A manager
     * that needs more of the task than its action throws : it then contributes no provider instead of breaking the
     * listing of the others.
     *
     * @param manager
     *            the provider manager
     * @param task
     *            the task carrying the action of the prerequisite
     * @return the provider descriptions, empty when the manager cannot answer
     */
    private Collection<ProviderDescription> getProviderDescriptions( IProviderManager manager, ActionAsTaskAdapter task )
    {
        try
        {
            Collection<ProviderDescription> collectionDescriptions = manager.getAllProviderDescriptions( task );

            return collectionDescriptions == null ? Collections.emptyList( ) : collectionDescriptions;
        }
        catch( Exception e )
        {
            AppLogService.info( "Schedule prerequisite : the provider manager {} offers no provider to a prerequisite ({})", manager.getId( ),
                    e.getMessage( ) );

            return Collections.emptyList( );
        }
    }

    /**
     * Read every marker of the configured provider for a resource, as a map of the name of each marker to its value
     *
     * @param config
     *            the configuration of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the values of the markers, keyed by the name of the marker, empty when the provider cannot be created
     */
    private Map<String, String> getMarkerValues( PrerequisiteScheduleConfig config, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        String strCompleteProviderId = config.getProviderValue( );

        if ( strCompleteProviderId == null )
        {
            return Collections.emptyMap( );
        }

        IProviderManager manager = ProviderManagerUtil.retrieveProviderManager( ProviderManagerUtil.fetchProviderManagerId( strCompleteProviderId ) );

        if ( manager == null )
        {
            AppLogService.error( "Schedule prerequisite {} : the provider manager of {} was not found", config.getIdPrerequisite( ), strCompleteProviderId );

            return Collections.emptyMap( );
        }

        Collection<InfoMarker> collectionMarkers = getProvidedMarkers( manager, config, nIdResource, strResourceType, nIdWorkflow );
        Map<String, String> mapMarkerValues = new LinkedHashMap<>( );

        for ( InfoMarker marker : collectionMarkers )
        {
            mapMarkerValues.put( marker.getMarker( ), marker.getValue( ) );
        }

        return mapMarkerValues;
    }

    /**
     * Create the provider for a resource and read its markers. A provider that cannot be created for the resource — the
     * resource has been removed from the collection the provider reads, or the provider needs a configuration that is
     * missing — yields no marker.
     *
     * @param manager
     *            the provider manager
     * @param config
     *            the configuration of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the markers of the resource, empty when the provider cannot be created
     */
    private Collection<InfoMarker> getProvidedMarkers( IProviderManager manager, PrerequisiteScheduleConfig config, int nIdResource,
            String strResourceType, int nIdWorkflow )
    {
        try
        {
            IProvider provider = manager.createProvider( ProviderManagerUtil.fetchProviderId( config.getProviderValue( ) ),
                    buildResourceHistory( nIdResource, strResourceType, nIdWorkflow ), null );

            if ( provider == null )
            {
                return Collections.emptyList( );
            }

            Collection<InfoMarker> collectionMarkers = provider.provideMarkerValues( );

            return collectionMarkers == null ? new ArrayList<>( ) : collectionMarkers;
        }
        catch( Exception e )
        {
            AppLogService.error( "Schedule prerequisite {} : the provider {} could not read the resource {} of type {}", config.getIdPrerequisite( ),
                    config.getProviderValue( ), nIdResource, strResourceType, e );

            return Collections.emptyList( );
        }
    }

    /**
     * Build the history carrying the resource to a provider. It is never persisted : the providers read the resource it
     * points at, not the history itself, so only the identity of the resource is filled.
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the history
     */
    private ResourceHistory buildResourceHistory( int nIdResource, String strResourceType, int nIdWorkflow )
    {
        Workflow workflow = new Workflow( );
        workflow.setId( nIdWorkflow );

        ResourceHistory resourceHistory = new ResourceHistory( );
        resourceHistory.setIdResource( nIdResource );
        resourceHistory.setResourceType( strResourceType );
        resourceHistory.setWorkFlow( workflow );

        return resourceHistory;
    }

    /**
     * Read the value of the date marker as a date and a time of the day, for the markers that carry both. The time held
     * by the date marker wins over the time marker : it comes from the same value, so it cannot disagree with the date.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param strValue
     *            the value of the date marker
     * @return the date and the time, or null when the value carries no time of the day
     */
    private LocalDateTime parseDateAndTime( PrerequisiteScheduleConfig config, String strValue )
    {
        String strPattern = ScheduleMarkerParser.findDateTimePattern( strValue, config.getDatePattern( ) );

        if ( strPattern == null )
        {
            return null;
        }

        if ( StringUtils.isNotBlank( config.getTimeMarker( ) ) )
        {
            AppLogService.info( "Schedule prerequisite {} : the marker {} carries its own time of the day, the marker {} is ignored",
                    config.getIdPrerequisite( ), config.getDateMarker( ), config.getTimeMarker( ) );
        }

        return ScheduleMarkerParser.parseDateTime( strValue, strPattern );
    }

    /**
     * Read the value of the date marker, with the configured pattern when it matches and with one of the usual
     * notations otherwise. A value read with a fallback notation is reported, so that the configured pattern can be
     * corrected instead of being relied on by accident.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param strValue
     *            the value of the date marker
     * @return the date, or null when the marker has no value or no notation reads it
     */
    private LocalDate parseDate( PrerequisiteScheduleConfig config, String strValue )
    {
        if ( StringUtils.isBlank( strValue ) )
        {
            AppLogService.info( "Schedule prerequisite {} : the marker {} has no value for this resource", config.getIdPrerequisite( ),
                    config.getDateMarker( ) );

            return null;
        }

        String strConfiguredPattern = config.getDatePattern( );
        String strPattern = ScheduleMarkerParser.findDatePattern( strValue, strConfiguredPattern );

        if ( strPattern == null )
        {
            AppLogService.error( "Schedule prerequisite {} : the value {} of the marker {} matches neither the configured pattern {} nor the usual notations {}",
                    config.getIdPrerequisite( ), strValue, config.getDateMarker( ), strConfiguredPattern, ScheduleMarkerParser.FALLBACK_DATE_PATTERNS );

            return null;
        }

        if ( !strPattern.equals( StringUtils.trimToNull( strConfiguredPattern ) ) )
        {
            AppLogService.info( "Schedule prerequisite {} : the value {} of the marker {} was read with {}, not with the configured pattern {}",
                    config.getIdPrerequisite( ), strValue, config.getDateMarker( ), strPattern, strConfiguredPattern );
        }

        return ScheduleMarkerParser.parseDate( strValue, strPattern );
    }

    /**
     * Read the value of the time marker, when one is configured. The value is tried against the usual notations of a
     * time of the day rather than against a configured pattern : a time is short enough for the guess to be safe, and
     * it spares the administrator a second pattern to fill.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param strValue
     *            the value of the time marker
     * @return the time of the day, or null when no time marker is configured or its value cannot be read
     */
    private LocalTime parseTime( PrerequisiteScheduleConfig config, String strValue )
    {
        if ( StringUtils.isBlank( config.getTimeMarker( ) ) || StringUtils.isBlank( strValue ) )
        {
            return null;
        }

        LocalTime time = ScheduleMarkerParser.parseTime( strValue, config.getTimePattern( ) );

        if ( time == null )
        {
            AppLogService.error( "Schedule prerequisite {} : the value {} of the marker {} could not be read as a time of the day",
                    config.getIdPrerequisite( ), strValue, config.getTimeMarker( ) );
        }

        return time;
    }
}
