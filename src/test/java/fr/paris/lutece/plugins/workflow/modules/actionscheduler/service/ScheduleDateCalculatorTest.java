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

import java.time.LocalDateTime;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleDirection;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleMode;
import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.Test;

public class ScheduleDateCalculatorTest extends LuteceTestCase
{
    private static final LocalDateTime FIRST_TEST_DATE = LocalDateTime.of( 2026, 1, 10, 8, 0 );
    private static final LocalDateTime REFERENCE_DATE = LocalDateTime.of( 2026, 3, 20, 10, 0 );

    @Test
    public void testDelay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 2 );
        config.setDelayHours( 3 );

        assertEquals( LocalDateTime.of( 2026, 1, 12, 11, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayWithMinutes( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 1 );
        config.setDelayHours( 2 );
        config.setDelayMinutes( 45 );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 10, 45 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayOfMinutesOnly( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayMinutes( 90 );

        assertEquals( LocalDateTime.of( 2026, 1, 10, 9, 30 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayWithoutDelayIsImmediate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );

        assertEquals( FIRST_TEST_DATE, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTime( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( 1 );
        config.setExecutionTime( "09:30" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 9, 30 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeSameDayWhenTimeIsNotPassedYet( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "09:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 10, 9, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeNextDayWhenTimeIsAlreadyPassed( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "07:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 7, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testFixedDateWithTime( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2026-03-15" );
        config.setExecutionTime( "14:45" );

        assertEquals( LocalDateTime.of( 2026, 3, 15, 14, 45 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testFixedDateWithoutTimeIsMidnight( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2026-03-15" );

        assertEquals( LocalDateTime.of( 2026, 3, 15, 0, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testFixedDateInThePastIsKept( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2020-01-01" );

        assertEquals( LocalDateTime.of( 2020, 1, 1, 0, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testNoModeGivesNoDate( )
    {
        assertNull( ScheduleDateCalculator.computeExecutionDate( new PrerequisiteScheduleConfig( ), FIRST_TEST_DATE ) );
    }

    @Test
    public void testUnknownModeGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = new PrerequisiteScheduleConfig( );
        config.setScheduleMode( "NOT_A_MODE" );

        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testNotImplementedModeGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.CYCLIC );
        config.setCycleDays( 30 );
        config.setFixedDate( "2026-03-15" );

        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testMalformedTimeGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "25h00" );

        assertNull( config.getExecutionTimeValue( ) );
        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testMalformedDateGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "15/03/2026" );

        assertNull( config.getFixedDateValue( ) );
        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testMissingDateGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );

        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testNoFirstTestDateGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 1 );

        assertNull( ScheduleDateCalculator.computeExecutionDate( config, null ) );
    }

    @Test
    public void testImplementedModes( )
    {
        assertTrue( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.DELAY ) );
        assertTrue( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.DELAY_AT_TIME ) );
        assertTrue( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.FIXED_DATE ) );
        assertTrue( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.PROVIDER_DATE ) );
        assertTrue( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.PROVIDER_DATE_AT_TIME ) );
        assertFalse( ScheduleMode.getImplementedModes( ).contains( ScheduleMode.CYCLIC ) );
    }

    @Test
    public void testProviderDateBeforeTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 3 );

        assertEquals( LocalDateTime.of( 2026, 3, 17, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAfterTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.AFTER );
        config.setDelayDays( 3 );

        assertEquals( LocalDateTime.of( 2026, 3, 23, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateWithoutDelayIsTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );

        assertEquals( REFERENCE_DATE, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateKeepsTheTimeOfTheResource( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 3 );
        config.setExecutionTime( "09:00" );

        // The fixed time belongs to the other mode : PROVIDER_DATE keeps the hour the resource carries
        assertEquals( LocalDateTime.of( 2026, 3, 17, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAtTimeReplacesTheTimeOfTheResource( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );
        config.setDelayDays( 3 );
        config.setExecutionTime( "09:00" );

        assertEquals( LocalDateTime.of( 2026, 3, 17, 9, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAtTimeNeedsATime( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );

        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateWithoutReferenceDateGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 3 );

        assertTrue( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, null ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testProviderDateNeedsAProviderAMarkerAPatternAndADirection( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        assertTrue( config.isConsistent( ) );

        config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setProvider( null );
        assertFalse( config.isConsistent( ) );

        config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDateMarker( null );
        assertFalse( config.isConsistent( ) );

        config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDatePattern( null );
        assertFalse( config.isConsistent( ) );

        config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDirection( null );
        assertFalse( config.isConsistent( ) );

        config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDirection( "SIDEWAYS" );
        assertFalse( config.isConsistent( ) );
    }

    @Test
    public void testOtherModesIgnoreTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 2 );
        config.setDelayHours( 3 );

        assertEquals( LocalDateTime.of( 2026, 1, 12, 11, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testDelayCrossesTheEndOfTheYear( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayHours( 3 );

        assertEquals( LocalDateTime.of( 2027, 1, 1, 1, 0 ), ScheduleDateCalculator.computeExecutionDate( config, LocalDateTime.of( 2026, 12, 31, 22, 0 ) ) );
    }

    @Test
    public void testDelayReachesTheLeapDay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 1 );

        assertEquals( LocalDateTime.of( 2028, 2, 29, 10, 0 ), ScheduleDateCalculator.computeExecutionDate( config, LocalDateTime.of( 2028, 2, 28, 10, 0 ) ) );
    }

    @Test
    public void testDelayHoursAndMinutesBeyondTheirUnitCarryOver( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayHours( 30 );
        config.setDelayMinutes( 90 );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 15, 30 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayKeepsTheSecondsOfTheFirstTest( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayMinutes( 1 );

        assertEquals( LocalDateTime.of( 2026, 1, 10, 8, 1, 42 ), ScheduleDateCalculator.computeExecutionDate( config, LocalDateTime.of( 2026, 1, 10, 8, 0, 42 ) ) );
    }

    @Test
    public void testDelayIgnoresTheExecutionTime( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( 1 );
        config.setExecutionTime( "18:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 8, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testNegativeDelayGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY );
        config.setDelayDays( -1 );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );

        config = newConfig( ScheduleMode.DELAY );
        config.setDelayHours( -1 );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );

        config = newConfig( ScheduleMode.DELAY );
        config.setDelayMinutes( -1 );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeEarlierThanTheFirstTestStaysOnTheDelayedDay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( 1 );
        config.setExecutionTime( "07:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 7, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeEqualToTheFirstTestMovesToTheNextDay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "08:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 8, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeAtMidnight( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "00:00" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 0, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeIgnoresHoursAndMinutes( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( 1 );
        config.setDelayHours( 5 );
        config.setDelayMinutes( 30 );
        config.setExecutionTime( "09:30" );

        assertEquals( LocalDateTime.of( 2026, 1, 11, 9, 30 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testDelayAtTimeCrossesTheEndOfTheMonth( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( 1 );
        config.setExecutionTime( "09:00" );

        assertEquals( LocalDateTime.of( 2026, 2, 1, 9, 0 ), ScheduleDateCalculator.computeExecutionDate( config, LocalDateTime.of( 2026, 1, 31, 8, 0 ) ) );
    }

    @Test
    public void testDelayAtTimeNextDayCrossesTheEndOfTheYear( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "07:00" );

        assertEquals( LocalDateTime.of( 2027, 1, 1, 7, 0 ), ScheduleDateCalculator.computeExecutionDate( config, LocalDateTime.of( 2026, 12, 31, 8, 0 ) ) );
    }

    @Test
    public void testDelayAtTimeNeedsATimeAndAPositiveDelay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( 1 );
        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );

        config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setDelayDays( -1 );
        config.setExecutionTime( "09:00" );
        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testTimeMustBeWrittenOnTwoDigits( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.DELAY_AT_TIME );
        config.setExecutionTime( "9:30" );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );

        config.setExecutionTime( " 09:30 " );
        assertEquals( LocalDateTime.of( 2026, 1, 10, 9, 30 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testFixedDateIgnoresTheFirstTestTheDelaysAndTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2026-03-15" );
        config.setExecutionTime( "14:45" );
        config.setDelayDays( 4 );
        config.setDelayHours( 5 );
        config.setDelayMinutes( 6 );
        config.setDirection( ScheduleDirection.BEFORE.name( ) );

        LocalDateTime expected = LocalDateTime.of( 2026, 3, 15, 14, 45 );
        assertEquals( expected, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
        assertEquals( expected, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE.plusYears( 1 ) ) );
    }

    @Test
    public void testFixedDateOnTheLeapDay( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2028-02-29" );

        assertEquals( LocalDateTime.of( 2028, 2, 29, 0, 0 ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testFixedDateThatDoesNotExistGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.FIXED_DATE );
        config.setFixedDate( "2026-02-30" );

        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE ) );
    }

    @Test
    public void testProviderDateAfterCrossesTheEndOfTheYear( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.AFTER );
        config.setDelayDays( 3 );

        assertEquals( LocalDateTime.of( 2027, 1, 2, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, LocalDateTime.of( 2026, 12, 30, 10, 0 ) ) );
    }

    @Test
    public void testProviderDateBeforeReachesTheLeapDay( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 1 );

        assertEquals( LocalDateTime.of( 2028, 2, 29, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, LocalDateTime.of( 2028, 3, 1, 10, 0 ) ) );
    }

    @Test
    public void testProviderDateAtMidnightWhenTheResourceGivesNoTime( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 1 );

        assertEquals( LocalDateTime.of( 2026, 3, 19, 0, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, LocalDateTime.of( 2026, 3, 20, 0, 0 ) ) );
    }

    @Test
    public void testProviderDateIgnoresHoursMinutesAndTheFirstTest( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( 3 );
        config.setDelayHours( 5 );
        config.setDelayMinutes( 30 );

        LocalDateTime expected = LocalDateTime.of( 2026, 3, 17, 10, 0 );
        assertEquals( expected, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
        assertEquals( expected, ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE.plusMonths( 2 ), REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateInThePastIsKept( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.AFTER );
        config.setDelayDays( 1 );

        assertEquals( LocalDateTime.of( 2020, 1, 2, 10, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, LocalDateTime.of( 2020, 1, 1, 10, 0 ) ) );
    }

    @Test
    public void testProviderDateNegativeDelayGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setDelayDays( -3 );

        assertFalse( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAtTimeAfterTheReferenceDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.AFTER );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );
        config.setDelayDays( 2 );
        config.setExecutionTime( "18:15" );

        assertEquals( LocalDateTime.of( 2026, 3, 22, 18, 15 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAtTimeBeforeCrossesTheStartOfTheMonth( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );
        config.setDelayDays( 3 );
        config.setExecutionTime( "09:00" );

        assertEquals( LocalDateTime.of( 2026, 2, 27, 9, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, LocalDateTime.of( 2026, 3, 2, 14, 0 ) ) );
    }

    @Test
    public void testProviderDateAtTimeWithoutDelayMayFallBeforeTheReferenceTime( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.AFTER );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );
        config.setExecutionTime( "09:00" );

        // Unlike DELAY_AT_TIME, a time already past on the reference day is not moved to the next day
        assertEquals( LocalDateTime.of( 2026, 3, 20, 9, 0 ),
                ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testProviderDateAtTimeWithoutReferenceDateGivesNoDate( )
    {
        PrerequisiteScheduleConfig config = newProviderDateConfig( ScheduleDirection.BEFORE );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE_AT_TIME.name( ) );
        config.setExecutionTime( "09:00" );

        assertTrue( config.isConsistent( ) );
        assertNull( ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, null ) );
    }

    @Test
    public void testNoConfigurationGivesNoDate( )
    {
        assertNull( ScheduleDateCalculator.computeExecutionDate( null, FIRST_TEST_DATE, REFERENCE_DATE ) );
    }

    @Test
    public void testEveryImplementedModeProducesADateWhenComplete( )
    {
        for ( ScheduleMode mode : ScheduleMode.getImplementedModes( ) )
        {
            PrerequisiteScheduleConfig config = newCompleteConfig( mode );

            assertTrue( mode.name( ), config.isConsistent( ) );
            assertNotNull( mode.name( ), ScheduleDateCalculator.computeExecutionDate( config, FIRST_TEST_DATE, REFERENCE_DATE ) );
        }
    }

    /**
     * Build a complete configuration of any implemented mode. Fails on a mode this test does not know, so that a new
     * mode cannot be added without its own tests.
     *
     * @param mode
     *            the mode
     * @return the configuration
     */
    private PrerequisiteScheduleConfig newCompleteConfig( ScheduleMode mode )
    {
        PrerequisiteScheduleConfig config;

        switch( mode )
        {
            case DELAY:
                config = newConfig( mode );
                config.setDelayDays( 1 );
                break;
            case DELAY_AT_TIME:
                config = newConfig( mode );
                config.setExecutionTime( "09:00" );
                break;
            case FIXED_DATE:
                config = newConfig( mode );
                config.setFixedDate( "2026-03-15" );
                break;
            case PROVIDER_DATE:
                config = newProviderDateConfig( ScheduleDirection.BEFORE );
                break;
            case PROVIDER_DATE_AT_TIME:
                config = newProviderDateConfig( ScheduleDirection.BEFORE );
                config.setScheduleMode( mode.name( ) );
                config.setExecutionTime( "09:00" );
                break;
            default:
                fail( "No test configuration for the mode " + mode );
                return null;
        }

        return config;
    }

    /**
     * Build a configuration of the given mode
     *
     * @param mode
     *            the mode
     * @return the configuration
     */
    private PrerequisiteScheduleConfig newConfig( ScheduleMode mode )
    {
        PrerequisiteScheduleConfig config = new PrerequisiteScheduleConfig( );
        config.setScheduleMode( mode.name( ) );

        return config;
    }

    /**
     * Build a complete configuration of the PROVIDER_DATE mode, without any delay
     *
     * @param direction
     *            the direction of the delay
     * @return the configuration
     */
    private PrerequisiteScheduleConfig newProviderDateConfig( ScheduleDirection direction )
    {
        PrerequisiteScheduleConfig config = newConfig( ScheduleMode.PROVIDER_DATE );
        config.setProvider( "providerManager.@.42" );
        config.setDateMarker( "appointment_date" );
        config.setDatePattern( "dd/MM/yyyy" );
        config.setDirection( direction.name( ) );

        return config;
    }
}
