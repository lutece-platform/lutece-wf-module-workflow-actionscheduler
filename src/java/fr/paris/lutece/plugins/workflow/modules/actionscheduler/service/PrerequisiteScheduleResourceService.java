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

import javax.inject.Inject;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.IPrerequisiteScheduleResourceDAO;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.plugins.workflow.service.resource.IWorkflowResourceListener;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceWorkflowService;

/**
 * Access to the planned executions of the schedule prerequisite, through the cache.
 *
 * As a {@link IWorkflowResourceListener}, keeps the planned executions in line with what happens to the resources :
 * an execution planned while the resource was in another state is obsolete and dropped. The execution planned for the
 * action that has just been performed is kept, marked as triggered, so that an action looping on its own state is not
 * performed again until the resource leaves the state. The states changed without performing an action are caught up
 * by the {@link fr.paris.lutece.plugins.workflow.modules.actionscheduler.daemon.PrerequisiteScheduleCleanerDaemon}.
 */
public class PrerequisiteScheduleResourceService implements IWorkflowResourceListener
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleResourceService";

    @Inject
    private IPrerequisiteScheduleResourceDAO _dao;

    @Inject
    private PrerequisiteScheduleResourceCacheService _cacheService;

    @Inject
    private IResourceWorkflowService _resourceWorkflowService;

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
     * again while the resource stays in the state
     *
     * @param resource
     *            the planned execution
     */
    public void markAsTriggered( PrerequisiteScheduleResource resource )
    {
        resource.setTriggered( true );
        updateSchedule( resource );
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
     * {@inheritDoc}
     *
     * Drops the executions planned while the resource was in another state : the delay of an action counts from the
     * moment the resource enters the state, so it starts over on each state change. The executions planned in the
     * current state are kept, triggered ones included, so that an action looping on its own state is not performed on
     * every pass of the daemon.
     */
    @Override
    public void onActionPerformed( int nIdResource, String strResourceType, int nIdWorkflow, int nIdAction )
    {
        ResourceWorkflow resourceWorkflow = _resourceWorkflowService.findByPrimaryKey( nIdResource, strResourceType, nIdWorkflow );

        if ( resourceWorkflow != null && resourceWorkflow.getState( ) != null )
        {
            _dao.deleteByResourceAndStateNot( nIdResource, strResourceType, nIdWorkflow, resourceWorkflow.getState( ).getId( ) );
        }

        _cacheService.resetCache( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onResourceRemoved( int nIdResource, String strResourceType, int nIdWorkflow )
    {
        _dao.deleteByResource( nIdResource, strResourceType, nIdWorkflow );
        _cacheService.resetCache( );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onResourcesRemoved( List<Integer> listIdResource, String strResourceType, int nIdWorkflow )
    {
        _dao.deleteByResourceList( listIdResource, strResourceType, nIdWorkflow );
        _cacheService.resetCache( );
    }
}
