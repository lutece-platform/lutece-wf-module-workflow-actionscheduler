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

import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.sql.DAOUtil;
import fr.paris.lutece.util.sql.TransactionManager;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * DAO of the entries of the resources in the retry loops of the retry prerequisite
 */
@ApplicationScoped
public class PrerequisiteRetryResourceDAO implements IPrerequisiteRetryResourceDAO
{
    private static final String TABLE = "workflow_prerequisite_retry_resource";

    /**
     * The entry is still valid : the resource is in its workflow, in a state its prerequisite's action starts from or
     * leads to. Correlated with the table of the entries.
     */
    private static final String SQL_IN_THE_LOOP = " EXISTS ( SELECT 1 FROM workflow_resource_workflow rw, workflow_prerequisite p, workflow_action a"
            + " WHERE p.id_prerequisite = " + TABLE + ".id_prerequisite AND a.id_action = p.id_action"
            + " AND rw.id_resource = " + TABLE + ".id_resource AND rw.resource_type = " + TABLE + ".resource_type AND rw.id_workflow = " + TABLE
            + ".id_workflow"
            + " AND ( a.id_state_after = rw.id_state OR EXISTS ( SELECT 1 FROM workflow_action_state_before sb WHERE sb.id_action = a.id_action AND sb.id_state_before = rw.id_state ) ) )";

    /**
     * The retries of an entry : the lines of the history of the resource for the action of the prerequisite written
     * since it entered the loop. Correlated with the table of the entries.
     */
    private static final String SQL_RETRIES = "( SELECT COUNT(*) FROM workflow_resource_history h, workflow_prerequisite p"
            + " WHERE p.id_prerequisite = " + TABLE + ".id_prerequisite AND h.id_action = p.id_action"
            + " AND h.id_resource = " + TABLE + ".id_resource AND h.resource_type = " + TABLE + ".resource_type AND h.id_workflow = " + TABLE + ".id_workflow"
            + " AND h.id_history > " + TABLE + ".id_history_start )";

    private static final String SQL_QUERY_LOCK_RESOURCE = "SELECT id_resource FROM workflow_resource_workflow WHERE id_resource = ? AND resource_type = ? AND id_workflow = ? FOR UPDATE";
    private static final String SQL_WHERE_PRIMARY_KEY = " WHERE id_prerequisite = ? AND id_resource = ? AND resource_type = ?";
    private static final String SQL_WHERE_RESOURCE = " WHERE resource_type = ? AND id_resource = ?";

    private static final String SQL_QUERY_INSERT = "INSERT INTO " + TABLE
            + " ( id_prerequisite, id_resource, resource_type, id_workflow, id_history_start, loop_start_date ) VALUES ( ?,?,?,?,?,? )";
    private static final String SQL_QUERY_SELECT_BY_PRIMARY_KEY = "SELECT id_prerequisite, id_resource, resource_type, id_workflow, id_history_start, loop_start_date FROM "
            + TABLE + SQL_WHERE_PRIMARY_KEY;
    private static final String SQL_QUERY_COUNT_RETRIES = "SELECT " + SQL_RETRIES + " FROM " + TABLE + SQL_WHERE_PRIMARY_KEY;
    private static final String SQL_QUERY_DELETE_BY_PREREQUISITE = "DELETE FROM " + TABLE + " WHERE id_prerequisite = ?";
    private static final String SQL_QUERY_DELETE_BY_RESOURCE = "DELETE FROM " + TABLE + SQL_WHERE_RESOURCE;
    private static final String SQL_QUERY_DELETE_OUTSIDE_LOOP_BY_RESOURCE = SQL_QUERY_DELETE_BY_RESOURCE + " AND NOT" + SQL_IN_THE_LOOP;
    private static final String SQL_QUERY_DELETE_OBSOLETE = "DELETE FROM " + TABLE + " WHERE NOT" + SQL_IN_THE_LOOP;
    private static final String SQL_QUERY_COUNT_EXHAUSTED = "SELECT COUNT(*) FROM " + TABLE + " WHERE id_prerequisite = ? AND " + SQL_RETRIES + " >= ?";

    /**
     * {@inheritDoc}
     */
    @Override
    public void insert( PrerequisiteRetryResource resource )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, WorkflowUtils.getPlugin( ) ) )
        {
            int nIndex = 1;
            daoUtil.setInt( nIndex++, resource.getIdPrerequisite( ) );
            daoUtil.setInt( nIndex++, resource.getIdResource( ) );
            daoUtil.setString( nIndex++, resource.getResourceType( ) );
            daoUtil.setInt( nIndex++, resource.getIdWorkflow( ) );
            daoUtil.setInt( nIndex++, resource.getIdHistoryStart( ) );
            daoUtil.setTimestamp( nIndex, resource.getLoopStartDate( ) );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean insertIfAbsent( PrerequisiteRetryResource resource )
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

            throw new AppException( "Unable to create the retry entry of the resource " + resource.getIdResource( ) + " of type " + resource.getResourceType( ), e );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PrerequisiteRetryResource findByPrimaryKey( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        PrerequisiteRetryResource resource = null;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_BY_PRIMARY_KEY, WorkflowUtils.getPlugin( ) ) )
        {
            setPrimaryKey( daoUtil, nIdPrerequisite, nIdResource, strResourceType );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                int nIndex = 1;
                resource = new PrerequisiteRetryResource( );
                resource.setIdPrerequisite( daoUtil.getInt( nIndex++ ) );
                resource.setIdResource( daoUtil.getInt( nIndex++ ) );
                resource.setResourceType( daoUtil.getString( nIndex++ ) );
                resource.setIdWorkflow( daoUtil.getInt( nIndex++ ) );
                resource.setIdHistoryStart( daoUtil.getInt( nIndex++ ) );
                resource.setLoopStartDate( daoUtil.getTimestamp( nIndex ) );
            }
        }

        return resource;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int countRetries( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_COUNT_RETRIES, WorkflowUtils.getPlugin( ) ) )
        {
            setPrimaryKey( daoUtil, nIdPrerequisite, nIdResource, strResourceType );
            daoUtil.executeQuery( );

            return daoUtil.next( ) ? daoUtil.getInt( 1 ) : 0;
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
        executeOnResource( SQL_QUERY_DELETE_BY_RESOURCE, nIdResource, strResourceType );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteOutsideLoopByResource( int nIdResource, String strResourceType )
    {
        executeOnResource( SQL_QUERY_DELETE_OUTSIDE_LOOP_BY_RESOURCE, nIdResource, strResourceType );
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
    public int countExhausted( int nIdPrerequisite, int nMaxRetries )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_COUNT_EXHAUSTED, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.setInt( 2, nMaxRetries );
            daoUtil.executeQuery( );

            return daoUtil.next( ) ? daoUtil.getInt( 1 ) : 0;
        }
    }

    /**
     * Set the primary key of an entry on a statement
     *
     * @param daoUtil
     *            the statement
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    private void setPrimaryKey( DAOUtil daoUtil, int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        daoUtil.setInt( 1, nIdPrerequisite );
        daoUtil.setInt( 2, nIdResource );
        daoUtil.setString( 3, strResourceType );
    }

    /**
     * Execute an update whose only parameters are the type and the id of a resource
     *
     * @param strSql
     *            the statement
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    private void executeOnResource( String strSql, int nIdResource, String strResourceType )
    {
        try ( DAOUtil daoUtil = new DAOUtil( strSql, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setString( 1, strResourceType );
            daoUtil.setInt( 2, nIdResource );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * Lock the workflow row of a resource until the end of the current transaction, so that two concurrent evaluations
     * of a prerequisite cannot both create the retry entry of the resource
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
