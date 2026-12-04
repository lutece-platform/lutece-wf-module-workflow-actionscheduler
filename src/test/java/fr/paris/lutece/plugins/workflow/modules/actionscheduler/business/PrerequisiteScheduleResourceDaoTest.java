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

import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import fr.paris.lutece.util.sql.DAOUtil;

public class PrerequisiteScheduleResourceDaoTest extends LuteceTestCase
{
    private static final int ID_PREREQUISITE = 9001;
    private static final int ID_RESOURCE = 1;
    private static final int ID_OTHER_RESOURCE = 2;
    private static final String RESOURCE_TYPE = "SCHEDULE_TEST_RESOURCE";
    private static final int ID_WORKFLOW = 11;
    private static final int ID_STATE = 22;
    private static final int ID_OTHER_STATE = 23;

    private PrerequisiteScheduleResourceDAO _dao = new PrerequisiteScheduleResourceDAO( );

    @AfterEach
    @Override
    protected void tearDown( ) throws Exception
    {
        _dao.deleteByPrerequisite( ID_PREREQUISITE );
        _dao.deleteByPrerequisite( ID_PREREQUISITE + 1 );
        super.tearDown( );
    }

    /**
     * A planned execution is created only once, and triggered only once
     */
    @Test
    public void testCreateIfAbsentAndTriggerOnce( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        assertTrue( _dao.insertIfAbsent( newResource( ID_RESOURCE, now, now.plusHours( 1 ) ) ) );
        assertFalse( _dao.insertIfAbsent( newResource( ID_RESOURCE, now, now.plusHours( 2 ) ) ) );
        assertEquals( Timestamp.valueOf( now.plusHours( 1 ) ), _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );

        assertTrue( _dao.markAsTriggered( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertFalse( _dao.markAsTriggered( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertTrue( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).isTriggered( ) );
        assertFalse( _dao.markAsTriggered( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );
    }

    @Test
    public void testCRUD( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );
        PrerequisiteScheduleResource resource = newResource( ID_RESOURCE, now, now.plusHours( 1 ) );

        _dao.insert( resource );

        PrerequisiteScheduleResource load = _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        assertNotNull( load );
        assertEquals( ID_PREREQUISITE, load.getIdPrerequisite( ) );
        assertEquals( ID_RESOURCE, load.getIdResource( ) );
        assertEquals( RESOURCE_TYPE, load.getResourceType( ) );
        assertEquals( ID_WORKFLOW, load.getIdWorkflow( ) );
        assertEquals( ID_STATE, load.getIdState( ) );
        assertEquals( Timestamp.valueOf( now ), load.getFirstTestDate( ) );
        assertEquals( Timestamp.valueOf( now.plusHours( 1 ) ), load.getScheduleDate( ) );
        assertFalse( load.isTriggered( ) );

        load.setScheduleDate( Timestamp.valueOf( now.plusDays( 2 ) ) );
        load.setTriggered( true );
        _dao.store( load );

        load = _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        assertEquals( Timestamp.valueOf( now.plusDays( 2 ) ), load.getScheduleDate( ) );
        assertEquals( Timestamp.valueOf( now ), load.getFirstTestDate( ) );
        assertTrue( load.isTriggered( ) );

        _dao.delete( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    @Test
    public void testSelectAndDeleteByPrerequisite( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _dao.insert( newResource( ID_RESOURCE, now, now.plusHours( 1 ) ) );
        _dao.insert( newResource( ID_OTHER_RESOURCE, now, now.plusHours( 2 ) ) );

        assertEquals( 2, _dao.selectByPrerequisite( ID_PREREQUISITE ).size( ) );

        _dao.deleteByPrerequisite( ID_PREREQUISITE );

        assertTrue( _dao.selectByPrerequisite( ID_PREREQUISITE ).isEmpty( ) );
    }

    @Test
    public void testDeleteObsoleteKeepsOnlyTheSchedulesOfTheCurrentState( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        execute( "INSERT INTO workflow_workflow ( id_workflow, name, is_enabled ) VALUES ( " + ID_WORKFLOW + ", 'schedule cleaner test', 1 )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_STATE + ", 'current', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_OTHER_STATE + ", 'left', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_resource_workflow ( id_resource, resource_type, id_state, id_workflow ) VALUES ( " + ID_RESOURCE + ", '"
                + RESOURCE_TYPE + "', " + ID_STATE + ", " + ID_WORKFLOW + " )" );

        try
        {
            _dao.insert( newResource( ID_RESOURCE, now, now.plusHours( 1 ) ) );
            _dao.insert( newResource( ID_OTHER_RESOURCE, now, now.plusHours( 1 ) ) );

            PrerequisiteScheduleResource leftState = newResource( ID_RESOURCE, now, now.plusHours( 1 ) );
            leftState.setIdPrerequisite( ID_PREREQUISITE + 1 );
            leftState.setIdState( ID_OTHER_STATE );
            _dao.insert( leftState );

            _dao.deleteObsolete( );

            assertNotNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
            assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );
            assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE + 1, ID_RESOURCE, RESOURCE_TYPE ) );
        }
        finally
        {
            execute( "DELETE FROM workflow_resource_workflow WHERE id_workflow = " + ID_WORKFLOW + " AND resource_type = '" + RESOURCE_TYPE + "'" );
            execute( "DELETE FROM workflow_state WHERE id_workflow = " + ID_WORKFLOW );
            execute( "DELETE FROM workflow_workflow WHERE id_workflow = " + ID_WORKFLOW );
        }
    }

    /**
     * Run a statement of the fixture. The resource and its parent rows are created by hand : only their existence
     * matters to the purge of the obsolete schedules.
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

    /**
     * Build a planned execution of the tested prerequisite
     *
     * @param nIdResource
     *            the id of the resource
     * @param firstTestDate
     *            the date of the first evaluation
     * @param scheduleDate
     *            the planned execution date
     * @return the planned execution
     */
    private PrerequisiteScheduleResource newResource( int nIdResource, LocalDateTime firstTestDate, LocalDateTime scheduleDate )
    {
        PrerequisiteScheduleResource resource = new PrerequisiteScheduleResource( ID_PREREQUISITE, nIdResource, RESOURCE_TYPE );
        resource.setIdWorkflow( ID_WORKFLOW );
        resource.setIdState( ID_STATE );
        resource.setFirstTestDate( Timestamp.valueOf( firstTestDate ) );
        resource.setScheduleDate( Timestamp.valueOf( scheduleDate ) );

        return resource;
    }
}
