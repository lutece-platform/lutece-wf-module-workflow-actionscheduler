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
import java.util.Arrays;
import java.util.List;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.IPrerequisiteScheduleResourceDAO;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResourceDAO;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleMode;
import fr.paris.lutece.plugins.workflow.service.resource.IWorkflowResourceListener;
import fr.paris.lutece.plugins.workflow.service.resource.WorkflowResourceEventNotifier;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.portal.service.spring.SpringContextService;
import fr.paris.lutece.test.LuteceTestCase;

public class PrerequisiteScheduleResourceServiceTest extends LuteceTestCase
{
    private static final int ID_PREREQUISITE = 9002;
    private static final int ID_RESOURCE = 3;
    private static final int ID_OTHER_RESOURCE = 4;
    private static final int ID_WORKFLOW = 11;
    private static final int ID_STATE = 22;
    private static final String RESOURCE_TYPE = "SCHEDULE_TEST_RESOURCE";
    private static final String PLUGIN_NAME = "workflow-actionscheduler";

    private PrerequisiteScheduleResourceService _service = SpringContextService.getBean( PrerequisiteScheduleResourceService.BEAN_NAME );
    private IPrerequisiteScheduleResourceDAO _dao = SpringContextService.getBean( PrerequisiteScheduleResourceDAO.BEAN_NAME );

    @Override
    protected void tearDown( ) throws Exception
    {
        _service.removeSchedulesByPrerequisite( ID_PREREQUISITE );
        super.tearDown( );
    }

    public void testPrerequisiteServiceIsRegistered( )
    {
        PrerequisiteScheduleService prerequisiteService = SpringContextService.getBean( PrerequisiteScheduleService.BEAN_NAME );

        assertNotNull( prerequisiteService );
        assertEquals( PrerequisiteScheduleConfig.PREREQUISITE_TYPE, prerequisiteService.getPrerequisiteType( ) );
        assertTrue( prerequisiteService.hasConfiguration( ) );
        assertTrue( prerequisiteService.getEmptyConfiguration( ) instanceof PrerequisiteScheduleConfig );
        assertEquals( PrerequisiteScheduleConfig.PREREQUISITE_TYPE, prerequisiteService.getEmptyConfiguration( ).getPrerequisiteType( ) );
    }

    public void testRemovalListenerIsRegistered( )
    {
        // The engine bean of the plugin is the one notifying the listeners
        assertTrue( SpringContextService.getBean( "workflow.workflowService" ) instanceof WorkflowResourceEventNotifier );

        assertTrue( _service instanceof IWorkflowResourceListener );

        // SpringContextService.getBeansOfType only returns the beans of the enabled plugins, so the notifier can only
        // discover the listener once this module is installed — which the test webapp does not do.
        if ( PluginService.isPluginEnable( PLUGIN_NAME ) )
        {
            List<IWorkflowResourceListener> listListeners = SpringContextService.getBeansOfType( IWorkflowResourceListener.class );

            assertTrue( listListeners.stream( ).anyMatch( PrerequisiteScheduleResourceService.class::isInstance ) );
        }
    }

    public void testSchedulesAreDroppedWhenTheStateChanges( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 7 ) ) );

        // The planned execution belongs to the state the resource has left
        _dao.deleteByResourceAndStateNot( ID_RESOURCE, RESOURCE_TYPE, ID_WORKFLOW, ID_STATE + 1 );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    public void testSchedulesSurviveAnActionKeepingTheSameState( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 7 ) ) );

        // An action looping on the same state must not push back the executions planned for the other actions
        _dao.deleteByResourceAndStateNot( ID_RESOURCE, RESOURCE_TYPE, ID_WORKFLOW, ID_STATE );

        assertNotNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    public void testSchedulesAreDroppedWhenTheResourceIsRemoved( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 1 ) ) );

        _service.onResourceRemoved( ID_RESOURCE, RESOURCE_TYPE, ID_WORKFLOW );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    public void testSchedulesAreDroppedWhenResourcesAreRemovedAsAList( )
    {
        LocalDateTime now = LocalDateTime.now( ).withNano( 0 );

        _service.createSchedule( newSchedule( now, now.plusDays( 1 ) ) );

        // Another workflow : the planned execution must survive
        PrerequisiteScheduleResource otherSchedule = newSchedule( now, now.plusDays( 1 ) );
        otherSchedule.setIdResource( ID_OTHER_RESOURCE );
        otherSchedule.setIdWorkflow( ID_WORKFLOW + 1 );
        _service.createSchedule( otherSchedule );

        _service.onResourcesRemoved( Arrays.asList( ID_RESOURCE, ID_OTHER_RESOURCE ), RESOURCE_TYPE, ID_WORKFLOW );

        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
        assertNotNull( _service.findSchedule( ID_PREREQUISITE, ID_OTHER_RESOURCE, RESOURCE_TYPE ) );
    }

    public void testRecomputeSchedulesKeepsExpiredExecutions( )
    {
        PrerequisiteScheduleService prerequisiteService = SpringContextService.getBean( PrerequisiteScheduleService.BEAN_NAME );
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 10 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        // The delay is shortened from 30 to 1 day : the recomputed date is in the past
        PrerequisiteScheduleConfig config = newConfig( 1 );

        int [ ] nResults = prerequisiteService.recomputeSchedules( config, false );

        assertEquals( 1, nResults [0] );
        assertEquals( 0, nResults [1] );
        assertEquals( Timestamp.valueOf( firstTest.plusDays( 1 ) ), _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );
    }

    public void testRecomputeSchedulesDropsExpiredExecutions( )
    {
        PrerequisiteScheduleService prerequisiteService = SpringContextService.getBean( PrerequisiteScheduleService.BEAN_NAME );
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 10 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        int [ ] nResults = prerequisiteService.recomputeSchedules( newConfig( 1 ), true );

        assertEquals( 0, nResults [0] );
        assertEquals( 1, nResults [1] );
        assertNull( _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ) );
    }

    public void testRecomputeSchedulesKeepsFutureExecutions( )
    {
        PrerequisiteScheduleService prerequisiteService = SpringContextService.getBean( PrerequisiteScheduleService.BEAN_NAME );
        LocalDateTime firstTest = LocalDateTime.now( ).withNano( 0 ).minusDays( 1 );

        _service.createSchedule( newSchedule( firstTest, firstTest.plusDays( 30 ) ) );

        // The recomputed date stays in the future : the option has no effect on it
        int [ ] nResults = prerequisiteService.recomputeSchedules( newConfig( 10 ), true );

        assertEquals( 1, nResults [0] );
        assertEquals( 0, nResults [1] );
        assertEquals( Timestamp.valueOf( firstTest.plusDays( 10 ) ), _service.findSchedule( ID_PREREQUISITE, ID_RESOURCE, RESOURCE_TYPE ).getScheduleDate( ) );
    }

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
}
