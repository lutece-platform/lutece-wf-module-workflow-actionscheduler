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

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * The entry of a resource in the retry loop of a retry prerequisite.
 *
 * The retries are not counted here : they are the lines of the history of the resource for the action of the
 * prerequisite written after {@link #getIdHistoryStart( )}, the last line of the history when the resource entered the
 * loop. Counting from the history needs no notice of the performed actions, which the workflow does not give with the
 * action they concern.
 *
 * Unlike a planned execution of the schedule prerequisite, an entry survives the state changes of the resource : the
 * retry loop takes the resource back and forth between the state the action leaves and the state it leads to. It is
 * dropped only when the resource leaves the loop, so that a resource entering it again is given its full number of
 * retries.
 */
public class PrerequisiteRetryResource implements Serializable
{
    private static final long serialVersionUID = 4319874236471245117L;

    private int _nIdPrerequisite;
    private int _nIdResource;
    private String _strResourceType;
    private int _nIdWorkflow;
    private int _nIdHistoryStart;
    private Timestamp _loopStartDate;

    /**
     * Default constructor, needed by the DAO
     */
    public PrerequisiteRetryResource( )
    {
    }

    /**
     * Constructor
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
    public PrerequisiteRetryResource( int nIdPrerequisite, int nIdResource, String strResourceType, int nIdWorkflow )
    {
        _nIdPrerequisite = nIdPrerequisite;
        _nIdResource = nIdResource;
        _strResourceType = strResourceType;
        _nIdWorkflow = nIdWorkflow;
    }

    /**
     * Get the id of the prerequisite
     *
     * @return the id of the prerequisite
     */
    public int getIdPrerequisite( )
    {
        return _nIdPrerequisite;
    }

    /**
     * Set the id of the prerequisite
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     */
    public void setIdPrerequisite( int nIdPrerequisite )
    {
        _nIdPrerequisite = nIdPrerequisite;
    }

    /**
     * Get the id of the resource
     *
     * @return the id of the resource
     */
    public int getIdResource( )
    {
        return _nIdResource;
    }

    /**
     * Set the id of the resource
     *
     * @param nIdResource
     *            the id of the resource
     */
    public void setIdResource( int nIdResource )
    {
        _nIdResource = nIdResource;
    }

    /**
     * Get the type of the resource
     *
     * @return the type of the resource
     */
    public String getResourceType( )
    {
        return _strResourceType;
    }

    /**
     * Set the type of the resource
     *
     * @param strResourceType
     *            the type of the resource
     */
    public void setResourceType( String strResourceType )
    {
        _strResourceType = strResourceType;
    }

    /**
     * Get the id of the workflow
     *
     * @return the id of the workflow
     */
    public int getIdWorkflow( )
    {
        return _nIdWorkflow;
    }

    /**
     * Set the id of the workflow
     *
     * @param nIdWorkflow
     *            the id of the workflow
     */
    public void setIdWorkflow( int nIdWorkflow )
    {
        _nIdWorkflow = nIdWorkflow;
    }

    /**
     * Get the id of the last line of the history of the resource when it entered the loop : the retries are the lines
     * written after it
     *
     * @return the id of the line of history, 0 when the resource had no history
     */
    public int getIdHistoryStart( )
    {
        return _nIdHistoryStart;
    }

    /**
     * Set the id of the last line of the history of the resource when it entered the loop
     *
     * @param nIdHistoryStart
     *            the id of the line of history, 0 when the resource had no history
     */
    public void setIdHistoryStart( int nIdHistoryStart )
    {
        _nIdHistoryStart = nIdHistoryStart;
    }

    /**
     * Get the date the resource entered the loop
     *
     * @return the date the resource entered the loop
     */
    public Timestamp getLoopStartDate( )
    {
        return _loopStartDate;
    }

    /**
     * Set the date the resource entered the loop
     *
     * @param loopStartDate
     *            the date the resource entered the loop
     */
    public void setLoopStartDate( Timestamp loopStartDate )
    {
        _loopStartDate = loopStartDate;
    }
}
