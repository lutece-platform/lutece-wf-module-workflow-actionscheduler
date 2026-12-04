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

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.sql.DAOUtil;
import fr.paris.lutece.util.sql.TransactionManager;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * DAO of the planned executions of the schedule prerequisite
 */
@ApplicationScoped
public class PrerequisiteScheduleResourceDAO implements IPrerequisiteScheduleResourceDAO
{
    private static final String SQL_QUERY_SELECT_ALL = "SELECT id_prerequisite, id_resource, resource_type, id_workflow, id_state, first_test_date, scheduled_date, triggered FROM workflow_prerequisite_schedule_resource ";
    private static final String SQL_QUERY_INSERT = "INSERT INTO workflow_prerequisite_schedule_resource ( id_prerequisite, id_resource, resource_type, id_workflow, id_state, first_test_date, scheduled_date, triggered ) VALUES ( ?,?,?,?,?,?,?,? )";
    private static final String SQL_QUERY_UPDATE = "UPDATE workflow_prerequisite_schedule_resource SET scheduled_date = ?, triggered = ? WHERE id_prerequisite = ? AND id_resource = ? AND resource_type = ?";
    private static final String SQL_QUERY_DELETE = "DELETE FROM workflow_prerequisite_schedule_resource WHERE id_prerequisite = ? AND id_resource = ? AND resource_type = ?";
    private static final String SQL_QUERY_MARK_AS_TRIGGERED = "UPDATE workflow_prerequisite_schedule_resource SET triggered = 1 WHERE id_prerequisite = ? AND id_resource = ? AND resource_type = ? AND triggered = 0";
    private static final String SQL_QUERY_LOCK_RESOURCE = "SELECT id_resource FROM workflow_resource_workflow WHERE id_resource = ? AND resource_type = ? AND id_workflow = ? FOR UPDATE";
    private static final String SQL_QUERY_DELETE_BY_PREREQUISITE = "DELETE FROM workflow_prerequisite_schedule_resource WHERE id_prerequisite = ?";
    private static final String SQL_QUERY_DELETE_BY_RESOURCE = "DELETE FROM workflow_prerequisite_schedule_resource WHERE resource_type = ? AND id_resource = ?";
    private static final String SQL_WHERE_OBSOLETE = " NOT EXISTS ( SELECT 1 FROM workflow_resource_workflow rw"
            + " WHERE rw.id_resource = workflow_prerequisite_schedule_resource.id_resource AND rw.resource_type = workflow_prerequisite_schedule_resource.resource_type"
            + " AND rw.id_workflow = workflow_prerequisite_schedule_resource.id_workflow AND rw.id_state = workflow_prerequisite_schedule_resource.id_state )";
    private static final String SQL_QUERY_DELETE_OBSOLETE = "DELETE FROM workflow_prerequisite_schedule_resource WHERE" + SQL_WHERE_OBSOLETE;
    private static final String SQL_QUERY_DELETE_OBSOLETE_BY_RESOURCE = SQL_QUERY_DELETE_BY_RESOURCE + " AND" + SQL_WHERE_OBSOLETE;
    private static final String SQL_QUERY_SELECT_BY_PRIMARY_KEY = SQL_QUERY_SELECT_ALL
            + " WHERE id_prerequisite = ? AND id_resource = ? AND resource_type = ?";
    private static final String SQL_QUERY_SELECT_BY_PREREQUISITE = SQL_QUERY_SELECT_ALL + " WHERE id_prerequisite = ?";
    private static final String SQL_QUERY_SELECT_BY_RESOURCE_AND_STATE = SQL_QUERY_SELECT_ALL
            + " WHERE id_workflow = ? AND resource_type = ? AND id_resource = ? AND id_state = ?";

    /**
     * {@inheritDoc}
     */
    @Override
    public void insert( PrerequisiteScheduleResource resource )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, WorkflowUtils.getPlugin( ) ) )
        {
            int nIndex = 1;
            daoUtil.setInt( nIndex++, resource.getIdPrerequisite( ) );
            daoUtil.setInt( nIndex++, resource.getIdResource( ) );
            daoUtil.setString( nIndex++, resource.getResourceType( ) );
            daoUtil.setInt( nIndex++, resource.getIdWorkflow( ) );
            daoUtil.setInt( nIndex++, resource.getIdState( ) );
            daoUtil.setTimestamp( nIndex++, resource.getFirstTestDate( ) );
            daoUtil.setTimestamp( nIndex++, resource.getScheduleDate( ) );
            daoUtil.setBoolean( nIndex, resource.isTriggered( ) );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean insertIfAbsent( PrerequisiteScheduleResource resource )
    {
        TransactionManager.beginTransaction( WorkflowUtils.getPlugin( ) );

        try
        {
            lockResource( resource.getIdResource( ), resource.getResourceType( ), resource.getIdWorkflow( ) );

            boolean bCreated = findByPrimaryKey( resource.getIdPrerequisite( ), resource.getIdResource( ), resource.getResourceType( ) ) == null;

            if ( bCreated )
            {
                insert( resource );
            }

            TransactionManager.commitTransaction( WorkflowUtils.getPlugin( ) );

            return bCreated;
        }
        catch( RuntimeException e )
        {
            TransactionManager.rollBack( WorkflowUtils.getPlugin( ) );

            throw new AppException( "Unable to create the planned execution of the resource " + resource.getIdResource( ) + " of type " + resource.getResourceType( ), e );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean markAsTriggered( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_MARK_AS_TRIGGERED, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.setString( 3, strResourceType );
            daoUtil.executeUpdate( );

            return daoUtil.getReturnedRowCount( ) > 0;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void store( PrerequisiteScheduleResource resource )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_UPDATE, WorkflowUtils.getPlugin( ) ) )
        {
            int nIndex = 1;
            daoUtil.setTimestamp( nIndex++, resource.getScheduleDate( ) );
            daoUtil.setBoolean( nIndex++, resource.isTriggered( ) );
            daoUtil.setInt( nIndex++, resource.getIdPrerequisite( ) );
            daoUtil.setInt( nIndex++, resource.getIdResource( ) );
            daoUtil.setString( nIndex, resource.getResourceType( ) );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void delete( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.setString( 3, strResourceType );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteByPrerequisite( int nIdPrerequisite )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE_BY_PREREQUISITE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteByResource( int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE_BY_RESOURCE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setString( 1, strResourceType );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteObsoleteByResource( int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE_OBSOLETE_BY_RESOURCE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setString( 1, strResourceType );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteObsolete( )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE_OBSOLETE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PrerequisiteScheduleResource findByPrimaryKey( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        PrerequisiteScheduleResource resource = null;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_BY_PRIMARY_KEY, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.setString( 3, strResourceType );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                resource = dataToResource( daoUtil );
            }
        }

        return resource;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrerequisiteScheduleResource> selectByPrerequisite( int nIdPrerequisite )
    {
        List<PrerequisiteScheduleResource> listResources = new ArrayList<>( );

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_BY_PREREQUISITE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                listResources.add( dataToResource( daoUtil ) );
            }
        }

        return listResources;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PrerequisiteScheduleResource> selectByResourceAndState( int nIdResource, String strResourceType, int nIdWorkflow, int nIdState )
    {
        List<PrerequisiteScheduleResource> listResources = new ArrayList<>( );

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_BY_RESOURCE_AND_STATE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdWorkflow );
            daoUtil.setString( 2, strResourceType );
            daoUtil.setInt( 3, nIdResource );
            daoUtil.setInt( 4, nIdState );
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                listResources.add( dataToResource( daoUtil ) );
            }
        }

        return listResources;
    }

    /**
     * Build a planned execution from the current row of the statement
     *
     * @param daoUtil
     *            the statement
     * @return the planned execution
     */
    private PrerequisiteScheduleResource dataToResource( DAOUtil daoUtil )
    {
        int nIndex = 1;
        PrerequisiteScheduleResource resource = new PrerequisiteScheduleResource( );
        resource.setIdPrerequisite( daoUtil.getInt( nIndex++ ) );
        resource.setIdResource( daoUtil.getInt( nIndex++ ) );
        resource.setResourceType( daoUtil.getString( nIndex++ ) );
        resource.setIdWorkflow( daoUtil.getInt( nIndex++ ) );
        resource.setIdState( daoUtil.getInt( nIndex++ ) );
        resource.setFirstTestDate( daoUtil.getTimestamp( nIndex++ ) );
        resource.setScheduleDate( daoUtil.getTimestamp( nIndex++ ) );
        resource.setTriggered( daoUtil.getBoolean( nIndex ) );

        return resource;
    }

    /**
     * Lock the workflow row of a resource until the end of the current transaction, so that two concurrent evaluations
     * of a prerequisite cannot both create the planned execution of the resource
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param nIdWorkflow
     *            the id of the workflow
     */
    private void lockResource( int nIdResource, String strResourceType, int nIdWorkflow )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_LOCK_RESOURCE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdResource );
            daoUtil.setString( 2, strResourceType );
            daoUtil.setInt( 3, nIdWorkflow );
            daoUtil.executeQuery( );
            daoUtil.next( );
        }
    }
}
