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
 * The planned execution of an action on a resource, for a given schedule prerequisite.
 */
public class PrerequisiteScheduleResource implements Serializable
{
    private static final long serialVersionUID = 7940081517098908001L;

    private int _nIdPrerequisite;
    private int _nIdResource;
    private String _strResourceType;
    private int _nIdWorkflow;
    private int _nIdState;
    private Timestamp _firstTestDate;
    private Timestamp _scheduleDate;
    private boolean _bTriggered;

    /**
     * Default constructor
     */
    public PrerequisiteScheduleResource( )
    {
        // Default constructor, needed by the DAO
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
     */
    public PrerequisiteScheduleResource( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        _nIdPrerequisite = nIdPrerequisite;
        _nIdResource = nIdResource;
        _strResourceType = strResourceType;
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
     * Get the id of the state the resource was in when the execution was planned
     *
     * @return the id of the state
     */
    public int getIdState( )
    {
        return _nIdState;
    }

    /**
     * Set the id of the state the resource was in when the execution was planned
     *
     * @param nIdState
     *            the id of the state
     */
    public void setIdState( int nIdState )
    {
        _nIdState = nIdState;
    }

    /**
     * Get the date of the first evaluation of the prerequisite for this resource
     *
     * @return the date of the first evaluation
     */
    public Timestamp getFirstTestDate( )
    {
        return _firstTestDate;
    }

    /**
     * Set the date of the first evaluation of the prerequisite for this resource
     *
     * @param firstTestDate
     *            the date of the first evaluation
     */
    public void setFirstTestDate( Timestamp firstTestDate )
    {
        _firstTestDate = firstTestDate;
    }

    /**
     * Get the planned execution date
     *
     * @return the planned execution date
     */
    public Timestamp getScheduleDate( )
    {
        return _scheduleDate;
    }

    /**
     * Set the planned execution date
     *
     * @param scheduleDate
     *            the planned execution date
     */
    public void setScheduleDate( Timestamp scheduleDate )
    {
        _scheduleDate = scheduleDate;
    }

    /**
     * Whether the prerequisite has already been satisfied for this resource in this state, so that the action is not
     * performed again
     *
     * @return true if the prerequisite has already been satisfied
     */
    public boolean isTriggered( )
    {
        return _bTriggered;
    }

    /**
     * Set whether the prerequisite has already been satisfied for this resource in this state
     *
     * @param bTriggered
     *            true if the prerequisite has already been satisfied
     */
    public void setTriggered( boolean bTriggered )
    {
        _bTriggered = bTriggered;
    }
}
