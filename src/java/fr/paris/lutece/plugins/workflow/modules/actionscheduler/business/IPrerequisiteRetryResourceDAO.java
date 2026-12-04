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

/**
 * DAO of the entries of the resources in the retry loops of the retry prerequisite
 */
public interface IPrerequisiteRetryResourceDAO
{
    /**
     * Insert an entry
     *
     * @param resource
     *            the entry
     */
    void insert( PrerequisiteRetryResource resource );

    /**
     * Insert an entry, unless the resource already has one for the prerequisite. The workflow row of the resource is
     * locked first, so that two concurrent evaluations cannot both record the entry.
     *
     * @param resource
     *            the entry
     * @return true if the entry has been inserted, false if the resource already had one
     */
    boolean insertIfAbsent( PrerequisiteRetryResource resource );

    /**
     * Find the entry of a resource in the loop of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the entry, or null if the resource is not in the loop
     */
    PrerequisiteRetryResource findByPrimaryKey( int nIdPrerequisite, int nIdResource, String strResourceType );

    /**
     * Count the retries of a resource : the lines of its history for the action of the prerequisite written since it
     * entered the loop
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the number of retries, 0 when the resource is not in the loop
     */
    int countRetries( int nIdPrerequisite, int nIdResource, String strResourceType );

    /**
     * Delete every entry of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     */
    void deleteByPrerequisite( int nIdPrerequisite );

    /**
     * Delete every entry of a resource, whatever the prerequisite and the workflow
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    void deleteByResource( int nIdResource, String strResourceType );

    /**
     * Delete the entries of a resource whose loop it has left : the entries of the prerequisites whose action neither
     * starts from nor leads to the state the resource is now in, and the entries of a resource that has left its workflow
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    void deleteOutsideLoopByResource( int nIdResource, String strResourceType );

    /**
     * Delete the entries of every resource that has left its loop or its workflow, and the entries of the prerequisites
     * that no longer exist
     */
    void deleteObsolete( );

    /**
     * Count the resources that have used up the retries of a prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nMaxRetries
     *            the maximum number of retries
     * @return the number of resources whose retries reach the maximum
     */
    int countExhausted( int nIdPrerequisite, int nMaxRetries );
}
