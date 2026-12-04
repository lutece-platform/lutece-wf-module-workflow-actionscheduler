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
package fr.paris.lutece.plugins.workflow.modules.actionscheduler.business;

import java.util.List;

/**
 * DAO of the planned executions of the schedule prerequisite
 */
public interface IPrerequisiteScheduleResourceDAO
{
    /**
     * Insert a planned execution
     *
     * @param resource
     *            the planned execution
     */
    void insert( PrerequisiteScheduleResource resource );

    /**
     * Insert a planned execution, unless the resource already has one for the prerequisite. The workflow row of the
     * resource is locked first, so that two concurrent evaluations cannot both plan the execution.
     *
     * @param resource
     *            the planned execution
     * @return true if the planned execution has been inserted, false if the resource already had one
     */
    boolean insertIfAbsent( PrerequisiteScheduleResource resource );

    /**
     * Mark a planned execution as triggered, unless it already is
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return true if this call has triggered the planned execution, false if it was already triggered or does not
     *         exist
     */
    boolean markAsTriggered( int nIdPrerequisite, int nIdResource, String strResourceType );

    /**
     * Update the planned execution date and the triggered flag of a planned execution
     *
     * @param resource
     *            the planned execution
     */
    void store( PrerequisiteScheduleResource resource );

    /**
     * Delete a planned execution
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    void delete( int nIdPrerequisite, int nIdResource, String strResourceType );

    /**
     * Delete every planned execution of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     */
    void deleteByPrerequisite( int nIdPrerequisite );

    /**
     * Delete every planned execution of a resource, whatever the prerequisite and the workflow
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    void deleteByResource( int nIdResource, String strResourceType );

    /**
     * Delete the planned executions of a resource that no longer match it : the resource has left the state the
     * execution was planned in, or has left the workflow
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    void deleteObsoleteByResource( int nIdResource, String strResourceType );

    /**
     * Delete the planned executions that no longer match the resource they belong to : the resource has left the state
     * the execution was planned in, or has left the workflow
     */
    void deleteObsolete( );

    /**
     * Find a planned execution
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the planned execution, or null if the execution of this prerequisite is not planned for this resource
     */
    PrerequisiteScheduleResource findByPrimaryKey( int nIdPrerequisite, int nIdResource, String strResourceType );

    /**
     * Find every planned execution of a resource while it is in a state, whatever the prerequisite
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
    List<PrerequisiteScheduleResource> selectByResourceAndState( int nIdResource, String strResourceType, int nIdWorkflow, int nIdState );

    /**
     * Find every planned execution of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @return the list of planned executions
     */
    List<PrerequisiteScheduleResource> selectByPrerequisite( int nIdPrerequisite );
}
