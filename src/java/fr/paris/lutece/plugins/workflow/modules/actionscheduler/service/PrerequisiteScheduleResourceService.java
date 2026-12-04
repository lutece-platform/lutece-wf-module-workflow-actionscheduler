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

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.IPrerequisiteScheduleResourceDAO;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.plugins.workflowcore.service.event.ResourceDeletionStartedEvent;
import fr.paris.lutece.portal.business.event.ResourceEvent;
import fr.paris.lutece.portal.service.event.EventAction;
import fr.paris.lutece.portal.service.event.Type;

/**
 * Access to the planned executions of the schedule prerequisite, through the cache.
 *
 * Observes the events of the resources to keep the planned executions in line with them : the core fires a
 * {@link ResourceEvent} of type {@link EventAction#UPDATE} after each workflow action, and the archiving task of the
 * workflow plugin a {@link ResourceDeletionStartedEvent} before it deletes a resource. An execution planned while the
 * resource was in another state is obsolete and dropped. The execution planned in the current state is kept, triggered
 * or not, so that an action looping on its own state is not performed again until the resource leaves the state. The
 * states changed without such an event are caught up by the
 * {@link fr.paris.lutece.plugins.workflow.modules.actionscheduler.daemon.PrerequisiteScheduleCleanerDaemon}.
 */
@ApplicationScoped
@Named( PrerequisiteScheduleResourceService.BEAN_NAME )
public class PrerequisiteScheduleResourceService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleResourceService";

    @Inject
    private IPrerequisiteScheduleResourceDAO _dao;

    @Inject
    private PrerequisiteScheduleResourceCacheService _cacheService;

    /**
     * Find the planned execution of a prerequisite for a resource
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the planned execution, or null if there is none
     */
    public PrerequisiteScheduleResource findSchedule( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        PrerequisiteScheduleResource resource = _cacheService.get( nIdPrerequisite, nIdResource, strResourceType );

        if ( resource == null )
        {
            resource = _dao.findByPrimaryKey( nIdPrerequisite, nIdResource, strResourceType );

            if ( resource != null )
            {
                _cacheService.put( resource );
            }
        }

        return resource;
    }

    /**
     * Plan an execution
     *
     * @param resource
     *            the planned execution
     */
    public void createSchedule( PrerequisiteScheduleResource resource )
    {
        _dao.insert( resource );
        _cacheService.put( resource );
    }

    /**
     * Plan an execution, unless the resource already has one for the prerequisite : a concurrent evaluation may have
     * planned it in the meantime
     *
     * @param resource
     *            the planned execution
     * @return true if the execution has been planned by this call, false if the resource already had one
     */
    public boolean createScheduleIfAbsent( PrerequisiteScheduleResource resource )
    {
        if ( !_dao.insertIfAbsent( resource ) )
        {
            return false;
        }

        _cacheService.put( resource );

        return true;
    }

    /**
     * Update a planned execution
     *
     * @param resource
     *            the planned execution
     */
    public void updateSchedule( PrerequisiteScheduleResource resource )
    {
        _dao.store( resource );
        _cacheService.put( resource );
    }

    /**
     * Remove a planned execution
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    public void removeSchedule( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        _dao.delete( nIdPrerequisite, nIdResource, strResourceType );
        _cacheService.remove( nIdPrerequisite, nIdResource, strResourceType );
    }

    /**
     * Mark a planned execution as triggered : its prerequisite has been satisfied, and must not let the action through
     * again while the resource stays in the state. The flag is claimed by the update itself, so that of two concurrent
     * evaluations only one lets the action through.
     *
     * @param resource
     *            the planned execution
     * @return true if this call has triggered the planned execution, false if a concurrent evaluation had already
     *         triggered it
     */
    public boolean markAsTriggered( PrerequisiteScheduleResource resource )
    {
        boolean bTriggered = _dao.markAsTriggered( resource.getIdPrerequisite( ), resource.getIdResource( ), resource.getResourceType( ) );
        resource.setTriggered( true );
        _cacheService.put( resource );

        return bTriggered;
    }

    /**
     * Remove the planned executions of the resources that have left the state they were planned in, or the workflow
     */
    public void removeObsoleteSchedules( )
    {
        _dao.deleteObsolete( );
        _cacheService.resetCache( );
    }

    /**
     * Remove every planned execution of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     */
    public void removeSchedulesByPrerequisite( int nIdPrerequisite )
    {
        _dao.deleteByPrerequisite( nIdPrerequisite );
        _cacheService.resetCache( );
    }

    /**
     * Find every planned execution of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @return the list of planned executions
     */
    public List<PrerequisiteScheduleResource> findSchedulesByPrerequisite( int nIdPrerequisite )
    {
        return _dao.selectByPrerequisite( nIdPrerequisite );
    }

    /**
     * Find every planned execution of a resource while it is in a state, whatever the prerequisite. Read from the
     * database rather than from the cache, which is keyed by prerequisite and cannot answer for a whole state.
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @param nIdState
     *            the id of the state
     * @return the list of planned executions
     */
    public List<PrerequisiteScheduleResource> findSchedulesByResourceAndState( int nIdResource, String strResourceType, int nIdWorkflow, int nIdState )
    {
        return _dao.selectByResourceAndState( nIdResource, strResourceType, nIdWorkflow, nIdState );
    }

    /**
     * Drops the executions planned while the resource was in another state, once a workflow action has been performed
     * on it : the delay of an action counts from the moment the resource enters the state, so it starts over on each
     * state change. The executions planned in the current state are kept, triggered ones included, so that an action
     * looping on its own state is not performed on every pass of the daemon.
     *
     * @param event
     *            the event the core fires after a workflow action, and the plugins after an update of their resources
     */
    public void onResourceUpdated( @Observes @Type( EventAction.UPDATE ) ResourceEvent event )
    {
        ResourceEvents.forEachResource( event, ( nIdResource, strResourceType ) -> {
            _dao.deleteObsoleteByResource( nIdResource, strResourceType );
            _cacheService.resetCache( );
        } );
    }

    /**
     * Drops the executions planned for a removed resource
     *
     * @param event
     *            the event a plugin fires when it removes one of its resources
     */
    public void onResourceRemoved( @Observes @Type( EventAction.REMOVE ) ResourceEvent event )
    {
        ResourceEvents.forEachResource( event, this::removeSchedulesOfResource );
    }

    /**
     * Drops the executions planned for a resource the archiving task of the workflow is about to delete
     *
     * @param event
     *            the event fired before the deletion
     */
    public void onResourceDeletionStarted( @Observes ResourceDeletionStartedEvent event )
    {
        ResourceEvents.forEachResource( event, this::removeSchedulesOfResource );
    }

    /**
     * Drop every execution planned for a resource
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    private void removeSchedulesOfResource( int nIdResource, String strResourceType )
    {
        _dao.deleteByResource( nIdResource, strResourceType );
        _cacheService.resetCache( );
    }
}
