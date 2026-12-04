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
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.util.sql.DAOUtil;
import jakarta.inject.Inject;

/**
 * Tests of the configuration and of the entries of the retry prerequisite. The retries are counted from the history of
 * the resource : the tests build a small workflow (a sending state, an error state, a retry action from the error state
 * back to the sending state) and write the history lines the workflow would write.
 */
public class PrerequisiteRetryDaoTest extends LuteceTestCase
{
    private static final int ID_WORKFLOW = 9011;
    private static final int ID_STATE_SENDING = 9021;
    private static final int ID_STATE_ERROR = 9022;
    private static final int ID_STATE_DONE = 9023;
    private static final int ID_ACTION_RETRY = 9031;
    private static final int ID_ACTION_OTHER = 9032;
    private static final int ID_PREREQUISITE = 9041;
    private static final int ID_HISTORY_START = 990010;
    private static final int ID_RESOURCE = 1;
    private static final int ID_OTHER_RESOURCE = 2;
    private static final String RESOURCE_TYPE = "RETRY_TEST_RESOURCE";

    @Inject
    private IPrerequisiteRetryResourceDAO _dao;

    @Inject
    private PrerequisiteRetryConfigDAO _configDao;

    /**
     * Build the retry loop of the tested workflow
     */
    @BeforeEach
    protected void createWorkflow( )
    {
        execute( "INSERT INTO workflow_workflow ( id_workflow, name, is_enabled ) VALUES ( " + ID_WORKFLOW + ", 'retry test', 1 )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_STATE_SENDING + ", 'sending', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_STATE_ERROR + ", 'error', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_STATE_DONE + ", 'done', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_action ( id_action, name, id_workflow, id_state_after, is_automatic ) VALUES ( " + ID_ACTION_RETRY + ", 'retry', "
                + ID_WORKFLOW + ", " + ID_STATE_SENDING + ", 1 )" );
        execute( "INSERT INTO workflow_action ( id_action, name, id_workflow, id_state_after, is_automatic ) VALUES ( " + ID_ACTION_OTHER + ", 'other', "
                + ID_WORKFLOW + ", " + ID_STATE_DONE + ", 0 )" );
        execute( "INSERT INTO workflow_action_state_before ( id_action, id_state_before ) VALUES ( " + ID_ACTION_RETRY + ", " + ID_STATE_ERROR + " )" );
        execute( "INSERT INTO workflow_prerequisite ( id_prerequisite, id_action, prerequisite_type ) VALUES ( " + ID_PREREQUISITE + ", " + ID_ACTION_RETRY
                + ", '" + PrerequisiteRetryConfig.PREREQUISITE_TYPE + "' )" );
    }

    /**
     * Remove the entries, the configuration and the tested workflow
     *
     * @throws Exception
     *             if the parent tear down fails
     */
    @AfterEach
    @Override
    protected void tearDown( ) throws Exception
    {
        _dao.deleteByPrerequisite( ID_PREREQUISITE );
        _configDao.removeConfig( ID_PREREQUISITE );
        execute( "DELETE FROM workflow_resource_history WHERE id_workflow = " + ID_WORKFLOW );
        execute( "DELETE FROM workflow_resource_workflow WHERE id_workflow = " + ID_WORKFLOW );
        execute( "DELETE FROM workflow_prerequisite WHERE id_prerequisite = " + ID_PREREQUISITE );
        execute( "DELETE FROM workflow_action_state_before WHERE id_action = " + ID_ACTION_RETRY );
        execute( "DELETE FROM workflow_action WHERE id_workflow = " + ID_WORKFLOW );
        execute( "DELETE FROM workflow_state WHERE id_workflow = " + ID_WORKFLOW );
        execute( "DELETE FROM workflow_workflow WHERE id_workflow = " + ID_WORKFLOW );
        super.tearDown( );
    }

    /**
     * The configuration is created, read, updated and removed
     */
    @Test
    public void testConfigCRUD( )
    {
        PrerequisiteRetryConfig config = new PrerequisiteRetryConfig( );
        config.setIdPrerequisite( ID_PREREQUISITE );
        config.setDelayHours( 2 );
        config.setDelayMinutes( 15 );
        config.setMaxRetries( 5 );
        config.setDelayMultiplier( 2 );
        _configDao.createConfig( config );

        PrerequisiteRetryConfig load = (PrerequisiteRetryConfig) _configDao.findByPrimaryKey( ID_PREREQUISITE );
        assertEquals( 0, load.getDelayDays( ) );
        assertEquals( 2, load.getDelayHours( ) );
        assertEquals( 15, load.getDelayMinutes( ) );
        assertEquals( 5, load.getMaxRetries( ) );
        assertEquals( 2, load.getDelayMultiplier( ) );

        load.setDelayDays( 1 );
        load.setMaxRetries( 2 );
        load.setDelayMultiplier( 3 );
        _configDao.updateConfig( load );

        load = (PrerequisiteRetryConfig) _configDao.findByPrimaryKey( ID_PREREQUISITE );
        assertEquals( 1, load.getDelayDays( ) );
        assertEquals( 2, load.getMaxRetries( ) );
        assertEquals( 3, load.getDelayMultiplier( ) );

        _configDao.removeConfig( ID_PREREQUISITE );
        assertNull( _configDao.findByPrimaryKey( ID_PREREQUISITE ) );
    }

    /**
     * An entry is created, read and removed with its resource
     */
    @Test
    public void testEntryCRUD( )
    {
        Timestamp now = Timestamp.valueOf( LocalDateTime.now( ).withNano( 0 ) );
        _dao.insert( newEntry( ID_RESOURCE, now ) );

        PrerequisiteRetryResource load = _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        assertNotNull( load );
        assertEquals( ID_WORKFLOW, load.getIdWorkflow( ) );
        assertEquals( ID_HISTORY_START, load.getIdHistoryStart( ) );
        assertEquals( now, load.getLoopStartDate( ) );

        _dao.deleteByResource( ID_RESOURCE, RESOURCE_TYPE );
        assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * The entry of a resource in the loop is recorded only once : the first one is kept
     */
    @Test
    public void testEntryIsCreatedOnlyOnce( )
    {
        PrerequisiteRetryResource first = newEntry( ID_RESOURCE, null );
        PrerequisiteRetryResource second = newEntry( ID_RESOURCE, null );
        second.setIdHistoryStart( ID_HISTORY_START + 100 );

        assertTrue( _dao.insertIfAbsent( first ) );
        assertFalse( _dao.insertIfAbsent( second ) );
        assertEquals( ID_HISTORY_START, _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getIdHistoryStart( ) );
    }

    /**
     * Only the retry action performed since the resource entered the loop counts
     */
    @Test
    public void testRetriesAreCountedFromTheHistory( )
    {
        _dao.insert( newEntry( ID_RESOURCE, null ) );
        _dao.insert( newEntry( ID_OTHER_RESOURCE, null ) );

        insertHistory( ID_HISTORY_START - 5, ID_RESOURCE, ID_ACTION_RETRY );
        insertHistory( ID_HISTORY_START + 1, ID_RESOURCE, ID_ACTION_RETRY );
        insertHistory( ID_HISTORY_START + 2, ID_RESOURCE, ID_ACTION_OTHER );
        insertHistory( ID_HISTORY_START + 3, ID_RESOURCE, ID_ACTION_RETRY );
        insertHistory( ID_HISTORY_START + 4, ID_OTHER_RESOURCE, ID_ACTION_RETRY );

        assertEquals( 2, _dao.countRetries( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertEquals( 1, _dao.countRetries( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );

        assertEquals( 1, _dao.countExhausted( ID_PREREQUISITE, 2 ) );
        assertEquals( 2, _dao.countExhausted( ID_PREREQUISITE, 1 ) );
        assertEquals( 0, _dao.countExhausted( ID_PREREQUISITE, 3 ) );
    }

    /**
     * The entry is kept while the resource goes back and forth in the loop, and dropped once it leaves it
     */
    @Test
    public void testTheEntryLivesAsLongAsTheResourceStaysInTheLoop( )
    {
        execute( "INSERT INTO workflow_resource_workflow ( id_resource, resource_type, id_state, id_workflow ) VALUES ( " + ID_RESOURCE + ", '"
                + RESOURCE_TYPE + "', " + ID_STATE_ERROR + ", " + ID_WORKFLOW + " )" );

        _dao.insert( newEntry( ID_RESOURCE, null ) );
        _dao.insert( newEntry( ID_OTHER_RESOURCE, null ) );

        _dao.deleteOutsideLoopByResource( ID_RESOURCE, RESOURCE_TYPE );
        assertNotNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );

        moveResource( ID_STATE_SENDING );
        _dao.deleteOutsideLoopByResource( ID_RESOURCE, RESOURCE_TYPE );
        assertNotNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );

        _dao.deleteObsolete( );
        assertNotNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );

        moveResource( ID_STATE_DONE );
        _dao.deleteOutsideLoopByResource( ID_RESOURCE, RESOURCE_TYPE );
        assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * Build an entry of the tested prerequisite
     *
     * @param nIdResource
     *            the id of the resource
     * @param loopStartDate
     *            the date the resource entered the loop
     * @return the entry
     */
    private PrerequisiteRetryResource newEntry( int nIdResource, Timestamp loopStartDate )
    {
        PrerequisiteRetryResource entry = new PrerequisiteRetryResource( ID_PREREQUISITE, nIdResource, RESOURCE_TYPE, ID_WORKFLOW );
        entry.setIdHistoryStart( ID_HISTORY_START );
        entry.setLoopStartDate( loopStartDate );

        return entry;
    }

    /**
     * Write the history line of an action performed on a resource of the tested workflow
     *
     * @param nIdHistory
     *            the id of the history line
     * @param nIdResource
     *            the id of the resource
     * @param nIdAction
     *            the id of the action
     */
    private void insertHistory( int nIdHistory, int nIdResource, int nIdAction )
    {
        execute( "INSERT INTO workflow_resource_history ( id_history, id_resource, resource_type, id_workflow, id_action ) VALUES ( " + nIdHistory + ", "
                + nIdResource + ", '" + RESOURCE_TYPE + "', " + ID_WORKFLOW + ", " + nIdAction + " )" );
    }

    /**
     * Move the tested resource to a state
     *
     * @param nIdState
     *            the id of the state
     */
    private void moveResource( int nIdState )
    {
        execute( "UPDATE workflow_resource_workflow SET id_state = " + nIdState + " WHERE id_resource = " + ID_RESOURCE + " AND resource_type = '"
                + RESOURCE_TYPE + "' AND id_workflow = " + ID_WORKFLOW );
    }

    /**
     * Execute an SQL statement on the pool of the workflow plugin
     *
     * @param strSQL
     *            the statement
     */
    private void execute( String strSQL )
    {
        try ( DAOUtil daoUtil = new DAOUtil( strSQL, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.executeUpdate( );
        }
    }
}
