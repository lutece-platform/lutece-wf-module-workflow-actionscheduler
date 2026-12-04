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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.Test;

public class ScheduleArbitrationTest extends LuteceTestCase
{
    private static final LocalDateTime APPOINTMENT = LocalDateTime.of( 2026, 3, 20, 12, 0 );
    private static final LocalDateTime TWO_HOURS_BEFORE = APPOINTMENT.minusHours( 2 );
    private static final LocalDateTime ONE_HOUR_BEFORE = APPOINTMENT.minusHours( 1 );

    @Test
    public void testADateBehindIsNotPlanned( )
    {
        assertTrue( ScheduleArbitration.isBehind( TWO_HOURS_BEFORE, TWO_HOURS_BEFORE.plusMinutes( 1 ) ) );
        assertFalse( ScheduleArbitration.isBehind( TWO_HOURS_BEFORE, TWO_HOURS_BEFORE.minusMinutes( 1 ) ) );
    }

    @Test
    public void testADateDueRightNowIsStillPlanned( )
    {
        assertFalse( ScheduleArbitration.isBehind( TWO_HOURS_BEFORE, TWO_HOURS_BEFORE ) );
    }

    @Test
    public void testTheSecondReminderWaitsForTheFirst( )
    {
        List<PrerequisiteScheduleResource> listPlanned = Arrays.asList( newSchedule( 1, TWO_HOURS_BEFORE ) );

        assertTrue( ScheduleArbitration.isCoveredByAnEarlierSchedule( ONE_HOUR_BEFORE, listPlanned ) );
        assertTrue( ScheduleArbitration.getSupersededSchedules( ONE_HOUR_BEFORE, listPlanned ).isEmpty( ) );
    }

    @Test
    public void testAnEarlierReminderSupersedesALaterOne( )
    {
        List<PrerequisiteScheduleResource> listPlanned = Arrays.asList( newSchedule( 2, ONE_HOUR_BEFORE ) );

        List<PrerequisiteScheduleResource> listSuperseded = ScheduleArbitration.getSupersededSchedules( TWO_HOURS_BEFORE, listPlanned );
        assertEquals( 1, listSuperseded.size( ) );
        assertEquals( 2, listSuperseded.get( 0 ).getIdPrerequisite( ) );
        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( TWO_HOURS_BEFORE, listPlanned ) );
    }

    @Test
    public void testNothingPlannedYetLetsTheExecutionThrough( )
    {
        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( TWO_HOURS_BEFORE, new ArrayList<>( ) ) );
        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( TWO_HOURS_BEFORE, null ) );
        assertTrue( ScheduleArbitration.getSupersededSchedules( TWO_HOURS_BEFORE, null ).isEmpty( ) );
    }

    @Test
    public void testTheSameDateIsConsideredCovered( )
    {
        List<PrerequisiteScheduleResource> listPlanned = Arrays.asList( newSchedule( 1, TWO_HOURS_BEFORE ) );

        assertTrue( ScheduleArbitration.isCoveredByAnEarlierSchedule( TWO_HOURS_BEFORE, listPlanned ) );
        assertTrue( ScheduleArbitration.getSupersededSchedules( TWO_HOURS_BEFORE, listPlanned ).isEmpty( ) );
    }

    @Test
    public void testATriggeredExecutionTakesNoPartInTheArbitration( )
    {
        PrerequisiteScheduleResource triggered = newSchedule( 1, TWO_HOURS_BEFORE );
        triggered.setTriggered( true );

        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( ONE_HOUR_BEFORE, Arrays.asList( triggered ) ) );

        triggered.setScheduleDate( Timestamp.valueOf( APPOINTMENT ) );

        assertTrue( ScheduleArbitration.getSupersededSchedules( ONE_HOUR_BEFORE, Arrays.asList( triggered ) ).isEmpty( ) );
    }

    /**
     * The scenario of two reminders before an appointment, pass by pass.
     */
    @Test
    public void testTheTwoRemindersScenario( )
    {
        List<PrerequisiteScheduleResource> listPlanned = new ArrayList<>( );

        // The resource enters the state before 10:00. The two hours reminder is planned.
        assertFalse( ScheduleArbitration.isBehind( TWO_HOURS_BEFORE, LocalDateTime.of( 2026, 3, 20, 9, 30 ) ) );
        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( TWO_HOURS_BEFORE, listPlanned ) );
        listPlanned.add( newSchedule( 1, TWO_HOURS_BEFORE ) );

        // The one hour reminder waits : the earlier one governs
        assertTrue( ScheduleArbitration.isCoveredByAnEarlierSchedule( ONE_HOUR_BEFORE, listPlanned ) );

        // 10:00, the first reminder is sent and its planned execution marked as triggered. The state has not changed.
        listPlanned.get( 0 ).setTriggered( true );
        LocalDateTime afterTheFirstReminder = LocalDateTime.of( 2026, 3, 20, 10, 1 );

        // The two hours reminder is not planned again : its moment has passed
        assertTrue( ScheduleArbitration.isBehind( TWO_HOURS_BEFORE, afterTheFirstReminder ) );

        // The one hour reminder is planned, nothing competes with it anymore
        assertFalse( ScheduleArbitration.isBehind( ONE_HOUR_BEFORE, afterTheFirstReminder ) );
        assertFalse( ScheduleArbitration.isCoveredByAnEarlierSchedule( ONE_HOUR_BEFORE, listPlanned ) );
    }

    /**
     * Build a planned execution
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param date
     *            the planned execution date
     * @return the planned execution
     */
    private PrerequisiteScheduleResource newSchedule( int nIdPrerequisite, LocalDateTime date )
    {
        PrerequisiteScheduleResource schedule = new PrerequisiteScheduleResource( nIdPrerequisite, 1, "TEST" );
        schedule.setScheduleDate( Timestamp.valueOf( date ) );

        return schedule;
    }
}
