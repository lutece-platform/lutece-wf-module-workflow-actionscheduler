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
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteRetryConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleMode;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfigDAO;
import fr.paris.lutece.plugins.workflowcore.service.event.ResourceDeletionStartedEvent;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IAutomaticActionPrerequisiteService;
import fr.paris.lutece.portal.business.event.ResourceEvent;
import fr.paris.lutece.portal.service.event.EventAction;
import fr.paris.lutece.portal.service.event.Type.TypeQualifier;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.util.sql.DAOUtil;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.literal.NamedLiteral;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;

/**
 * Tests of the planned executions of the schedule prerequisite : their life through the cache, their recomputation, and
 * their cleanup on the CDI events the core and the workflow plugin fire on the resources.
 */
public class PrerequisiteScheduleResourceServiceTest extends LuteceTestCase
{
    private static final int ID_PREREQUISITE = 9002;
    private static final int ID_RESOURCE = 3;
    private static final int ID_OTHER_RESOURCE = 4;
    private static final int ID_WORKFLOW = 9012;
    private static final int ID_STATE = 9024;
    private static final String RESOURCE_TYPE = "SCHEDULE_TEST_RESOURCE";

    @Inject
    private PrerequisiteScheduleResourceService _service;

    @Inject
    private PrerequisiteScheduleService _prerequisiteService;

    @Inject
    private Event<ResourceEvent> _resourceEvent;

    @Inject
    private Event<ResourceDeletionStartedEvent> _deletionStartedEvent;

    /**
     * Build the tested workflow and its two states
     */
    @BeforeEach
    protected void createWorkflow( )
    {
        execute( "INSERT INTO workflow_workflow ( id_workflow, name, is_enabled ) VALUES ( " + ID_WORKFLOW + ", 'schedule test', 1 )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ID_STATE + ", 'first', " + ID_WORKFLOW + " )" );
        execute( "INSERT INTO workflow_state ( id_state, name, id_workflow ) VALUES ( " + ( ID_STATE + 1 ) + ", 'second', " + ID_WORKFLOW + " )" );
    }

    /**
     * Remove the planned executions, the workflow state of the tested resources and the tested workflow
     *
     * @throws Exception
     *             if the parent tear down fails
     */
    @AfterEach
    @Override
    protected void tearDown( ) throws Exception
    {
        _service.removeSchedulesByPrerequisite( ID_PREREQUISITE );
        execute( "DELETE FROM workflow_resource_workflow WHERE resource_type = '" + RESOURCE_TYPE + "'" );
        execute( "DELETE FROM workflow_state WHERE id_workflow = " + ID_WORKFLOW );
        execute( "DELETE FROM workflow_workflow WHERE id_workflow = " + ID_WORKFLOW );
        super.tearDown( );
    }

    /**
     * The workflow plugin discovers both prerequisites through CDI, and resolves their configuration by bean name
     */
    @Test
    public void testPrerequisiteServicesAreDiscovered( )
    {
        List<String> listTypes = CDI.current( ).select( IAutomaticActionPrerequisiteService.class ).stream( )
                .map( IAutomaticActionPrerequisiteService::getPrerequisiteType ).collect( Collectors.toList( ) );

        assertTrue( listTypes.contains( PrerequisiteScheduleConfig.PREREQUISITE_TYPE ) );
        assertTrue( listTypes.contains( PrerequisiteRetryConfig.PREREQUISITE_TYPE ) );

        assertTrue( _prerequisiteService.hasConfiguration( ) );
        assertTrue( _prerequisiteService.getEmptyConfiguration( ) instanceof PrerequisiteScheduleConfig );
        assertEquals( PrerequisiteScheduleConfig.PREREQUISITE_TYPE, _prerequisiteService.getEmptyConfiguration( ).getPrerequisiteType( ) );

        assertTrue( findConfigDao( _prerequisiteService.getConfigurationDaoBeanName( ) ) instanceof PrerequisiteScheduleConfigService );
        assertTrue( findConfigDao( PrerequisiteRetryConfigService.BEAN_NAME ) instanceof PrerequisiteRetryConfigService );
    }

    /**
     * An execution planned in a state the resource has left is dropped after the workflow action
     */
    @Test
    public void testSchedulesAreDroppedWhenTheStateChanges( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 7 ) ) );
        placeResource( ID_STATE + 1 );

        fireResourceEvent( EventAction.UPDATE, String.valueOf( ID_RESOURCE ) );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * An action looping on the same state does not push back the executions planned in that state
     */
    @Test
    public void testSchedulesSurviveAnActionKeepingTheSameState( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 7 ) ) );
        placeResource( ID_STATE );

        fireResourceEvent( EventAction.UPDATE, String.valueOf( ID_RESOURCE ) );

        assertNotNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * The executions planned for a removed resource are dropped, and only those
     */
    @Test
    public void testSchedulesAreDroppedWhenTheResourceIsRemoved( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 1 ) ) );
        PrerequisiteScheduleResource otherSchedule = newSchedule( now, now.plusDays( 1 ) );
        otherSchedule.setIdResource( ID_OTHER_RESOURCE );
        _service.createSchedule( otherSchedule );

        fireResourceEvent( EventAction.REMOVE, String.valueOf( ID_RESOURCE ) );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertNotNull( _service.findSchedule( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * The executions planned for a resource the archiving task is about to delete are dropped
     */
    @Test
    public void testSchedulesAreDroppedWhenTheDeletionStarts( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 1 ) ) );

        _deletionStartedEvent.fire( new ResourceDeletionStartedEvent( ID_RESOURCE, RESOURCE_TYPE ) );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * An event about a resource whose id is not a number is ignored, and does not break the caller
     */
    @Test
    public void testAnEventWithANonNumericIdIsIgnored( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 1 ) ) );

        fireResourceEvent( EventAction.REMOVE, "not-a-number" );

        assertNotNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * An expired execution is kept, with its recomputed date, when the administrator does not ask to drop it
     */
    @Test
    public void testRecomputeSchedulesKeepsExpiredExecutions( )
    {
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 10 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        PrerequisiteScheduleConfig config = newConfig( 1 );

        int [ ] nResults = _prerequisiteService.recomputeSchedules( config, false );

        assertEquals( 1, nResults [0] );
        assertEquals( 0, nResults [1] );
        assertEquals( Timestamp.valueOf( firstTest.plusDays( 1 ) ), _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );
    }

    /**
     * The executions whose recomputed date is past are dropped when the administrator asks for it
     */
    @Test
    public void testRecomputeSchedulesDropsExpiredExecutions( )
    {
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 10 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        int [ ] nResults = _prerequisiteService.recomputeSchedules( newConfig( 1 ), true );

        assertEquals( 0, nResults [0] );
        assertEquals( 1, nResults [1] );
        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * An execution whose recomputed date stays in the future is kept, whatever the option
     */
    @Test
    public void testRecomputeSchedulesKeepsFutureExecutions( )
    {
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 1 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        int [ ] nResults = _prerequisiteService.recomputeSchedules( newConfig( 10 ), true );

        assertEquals( 1, nResults [0] );
        assertEquals( 0, nResults [1] );
        assertEquals( Timestamp.valueOf( firstTest.plusDays( 10 ) ), _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );
    }

    /**
     * A planned execution is created, read, updated and removed through the cache
     */
    @Test
    public void testScheduleLifecycleThroughTheCache( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );

        PrerequisiteScheduleResource schedule = new PrerequisiteScheduleResource( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        schedule.setIdWorkflow( ID_WORKFLOW );
        schedule.setIdState( ID_STATE );
        schedule.setFirstTestDate( Timestamp.valueOf( now ) );
        schedule.setScheduleDate( Timestamp.valueOf( now.plusHours( 1 ) ) );

        _service.createSchedule( schedule );

        PrerequisiteScheduleResource found = _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        assertNotNull( found );
        assertEquals( Timestamp.valueOf( now.plusHours( 1 ) ), found.getScheduleDate( ) );

        found.setScheduleDate( Timestamp.valueOf( now.minusMinutes( 5 ) ) );
        _service.updateSchedule( found );

        assertEquals( 1, _service.findSchedulesByPrerequisite( ID_PREREQUISITE ).size( ) );
        assertEquals( Timestamp.valueOf( now.minusMinutes( 5 ) ), _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );

        _service.removeSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    /**
     * Build a planned execution of the tested prerequisite
     *
     * @param firstTestDate
     *            the date of the first evaluation
     * @param scheduleDate
     *            the planned execution date
     * @return the planned execution
     */
    private PrerequisiteScheduleResource newSchedule( LocalDateTime firstTestDate, LocalDateTime scheduleDate )
    {
        PrerequisiteScheduleResource schedule = new PrerequisiteScheduleResource( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE );
        schedule.setIdWorkflow( ID_WORKFLOW );
        schedule.setIdState( ID_STATE );
        schedule.setFirstTestDate( Timestamp.valueOf( firstTestDate ) );
        schedule.setScheduleDate( Timestamp.valueOf( scheduleDate ) );

        return schedule;
    }

    /**
     * Build a configuration of the tested prerequisite, delaying the action of a number of days
     *
     * @param nDelayDays
     *            the delay in days
     * @return the configuration
     */
    private PrerequisiteScheduleConfig newConfig( int nDelayDays )
    {
        PrerequisiteScheduleConfig config = new PrerequisiteScheduleConfig( );
        config.setIdPrerequisite( ID_PREREQUISITE );
        config.setScheduleMode( ScheduleMode.DELAY.name( ) );
        config.setDelayDays( nDelayDays );

        return config;
    }

    /**
     * Fire the event the core fires on a resource of the tested type
     *
     * @param action
     *            the action the event is qualified with
     * @param strIdResource
     *            the id of the resource
     */
    private void fireResourceEvent( EventAction action, String strIdResource )
    {
        ResourceEvent event = new ResourceEvent( );
        event.setIdResource( strIdResource );
        event.setTypeResource( RESOURCE_TYPE );

        _resourceEvent.select( new TypeQualifier( action ) ).fire( event );
    }

    /**
     * Put the tested resource in a state of the tested workflow
     *
     * @param nIdState
     *            the id of the state
     */
    private void placeResource( int nIdState )
    {
        execute( "INSERT INTO workflow_resource_workflow ( id_resource, resource_type, id_state, id_workflow ) VALUES ( " + ID_RESOURCE + ", '"
                + RESOURCE_TYPE + "', " + nIdState + ", " + ID_WORKFLOW + " )" );
    }

    /**
     * Find the configuration DAO the workflow plugin resolves by bean name
     *
     * @param strBeanName
     *            the name of the bean
     * @return the configuration DAO
     */
    private IPrerequisiteConfigDAO findConfigDao( String strBeanName )
    {
        return CDI.current( ).select( IPrerequisiteConfigDAO.class, NamedLiteral.of( strBeanName ) ).get( );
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
