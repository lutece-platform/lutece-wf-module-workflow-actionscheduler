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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.IPrerequisiteRetryResourceDAO;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteRetryResource;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.service.event.ResourceDeletionStartedEvent;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.portal.business.event.ResourceEvent;
import fr.paris.lutece.portal.service.event.EventAction;
import fr.paris.lutece.portal.service.event.Type;

/**
 * Management of the entries of the resources in the retry loops of the retry prerequisite.
 *
 * The workflow fires no event naming the action it has performed, so the retries are not counted as they happen : they
 * are read from the history of the resource, as the lines of the action of the prerequisite written since the resource
 * entered the loop. The entry recording that moment is created on the first evaluation of the prerequisite, and dropped
 * when the resource leaves the loop : the core fires a {@link ResourceEvent} of type {@link EventAction#UPDATE} after
 * each workflow action, observed here. The loops left without such an event are caught up by the
 * {@link fr.paris.lutece.plugins.workflow.modules.actionscheduler.daemon.PrerequisiteScheduleCleanerDaemon}.
 */
@ApplicationScoped
@Named( PrerequisiteRetryResourceService.BEAN_NAME )
public class PrerequisiteRetryResourceService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteRetryResourceService";

    @Inject
    private IPrerequisiteRetryResourceDAO _dao;

    @Inject
    private IResourceHistoryService _resourceHistoryService;

    /**
     * Get the number of times the action of a prerequisite has been performed on a resource since it entered the retry
     * loop. The first call for a resource in the loop records its entry, from the last line of its history.
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     * @return the number of retries
     */
    public int getRetryCount( int nIdPrerequisite, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        if ( _dao.findByPrimaryKey( nIdPrerequisite, nIdResource, strResourceType ) == null )
        {
            enterLoop( nIdPrerequisite, nIdResource, strResourceType, nIdWorkflow );

            return 0;
        }

        return _dao.countRetries( nIdPrerequisite, nIdResource, strResourceType );
    }

    /**
     * Record the entry of a resource in the retry loop of a prerequisite. A concurrent evaluation may have recorded it
     * already : its entry is then the right one, and is kept.
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     */
    private void enterLoop( int nIdPrerequisite, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        ResourceHistory lastHistory = _resourceHistoryService.getLastHistoryResource( nIdResource, strResourceType, nIdWorkflow );
        PrerequisiteRetryResource entry = new PrerequisiteRetryResource( nIdPrerequisite, nIdResource, strResourceType, nIdWorkflow );
        entry.setIdHistoryStart( lastHistory == null ? 0 : lastHistory.getId( ) );
        entry.setLoopStartDate( new Timestamp( System.currentTimeMillis( ) ) );

        _dao.insertIfAbsent( entry );
    }

    /**
     * Count the resources that have used up the retries of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nMaxRetries
     *            the maximum number of retries of the prerequisite
     * @return the number of resources whose retries reach the maximum
     */
    public int countExhausted( int nIdPrerequisite, int nMaxRetries )
    {
        return _dao.countExhausted( nIdPrerequisite, nMaxRetries );
    }

    /**
     * Remove the entries of every resource in the loop of a prerequisite : each one is given its full number of retries
     * again, counted from its next evaluation
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     */
    public void removeEntriesByPrerequisite( int nIdPrerequisite )
    {
        _dao.deleteByPrerequisite( nIdPrerequisite );
    }

    /**
     * Remove the entries of the resources that have left their workflow or their retry loop
     */
    public void removeObsoleteEntries( )
    {
        _dao.deleteObsolete( );
    }

    /**
     * Drops the entries of the loops a resource has left, once a workflow action has been performed on it
     *
     * @param event
     *            the event the core fires after a workflow action, and the plugins after an update of their resources
     */
    public void onResourceUpdated( @Observes @Type( EventAction.UPDATE ) ResourceEvent event )
    {
        ResourceEvents.forEachResource( event, _dao::deleteOutsideLoopByResource );
    }

    /**
     * Drops the entries of a removed resource
     *
     * @param event
     *            the event a plugin fires when it removes one of its resources
     */
    public void onResourceRemoved( @Observes @Type( EventAction.REMOVE ) ResourceEvent event )
    {
        ResourceEvents.forEachResource( event, _dao::deleteByResource );
    }

    /**
     * Drops the entries of a resource the archiving task of the workflow is about to delete
     *
     * @param event
     *            the event fired before the deletion
     */
    public void onResourceDeletionStarted( @Observes ResourceDeletionStartedEvent event )
    {
        ResourceEvents.forEachResource( event, _dao::deleteByResource );
    }
}
