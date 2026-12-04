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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.Test;

public class ScheduleMarkerParserTest extends LuteceTestCase
{
    private static final String CONFIGURED_PATTERN = "dd/MM/yyyy";

    @Test
    public void testTheConfiguredPatternIsUsedWhenItMatches( )
    {
        assertEquals( CONFIGURED_PATTERN, ScheduleMarkerParser.findDatePattern( "20/03/2026", CONFIGURED_PATTERN ) );
        assertEquals( LocalDate.of( 2026, 3, 20 ), ScheduleMarkerParser.parseDate( "20/03/2026", CONFIGURED_PATTERN ) );
    }

    @Test
    public void testTheConfiguredPatternIsUsedEvenWhenAnotherNotationWouldMatch( )
    {
        assertEquals( "yyyy-MM-dd", ScheduleMarkerParser.findDatePattern( "2026-03-20", "yyyy-MM-dd" ) );
    }

    @Test
    public void testATwoDigitYearFallsBackWhenTheConfiguredPatternExpectsFour( )
    {
        assertEquals( "dd/MM/yy", ScheduleMarkerParser.findDatePattern( "20/03/26", CONFIGURED_PATTERN ) );
        assertEquals( LocalDate.of( 2026, 3, 20 ), ScheduleMarkerParser.parseDate( "20/03/26", "dd/MM/yy" ) );
    }

    @Test
    public void testAnIsoValueFallsBackWhenTheConfiguredPatternIsFrench( )
    {
        assertEquals( "yyyy-MM-dd", ScheduleMarkerParser.findDatePattern( "2026-03-20", CONFIGURED_PATTERN ) );
    }

    @Test
    public void testAFrenchValueFallsBackWhenTheConfiguredPatternIsIso( )
    {
        assertEquals( "dd/MM/yyyy", ScheduleMarkerParser.findDatePattern( "20/03/2026", "yyyy-MM-dd" ) );
    }

    @Test
    public void testAMalformedConfiguredPatternDoesNotPreventTheFallback( )
    {
        assertEquals( "dd/MM/yyyy", ScheduleMarkerParser.findDatePattern( "20/03/2026", "not a pattern" ) );
        assertNull( ScheduleMarkerParser.parseDate( "20/03/2026", "not a pattern" ) );
    }

    @Test
    public void testAValueNoNotationReadsGivesNoPattern( )
    {
        assertNull( ScheduleMarkerParser.findDatePattern( "next tuesday", CONFIGURED_PATTERN ) );
        assertNull( ScheduleMarkerParser.findDatePattern( "", CONFIGURED_PATTERN ) );
        assertNull( ScheduleMarkerParser.findDatePattern( null, CONFIGURED_PATTERN ) );
    }

    @Test
    public void testAValueIsStillReadWithoutAnyConfiguredPattern( )
    {
        assertEquals( "dd/MM/yyyy", ScheduleMarkerParser.findDatePattern( "20/03/2026", null ) );
        assertEquals( "dd/MM/yyyy", ScheduleMarkerParser.findDatePattern( "20/03/2026", "  " ) );
    }

    @Test
    public void testTheConfiguredPatternIsTrimmed( )
    {
        assertEquals( CONFIGURED_PATTERN, ScheduleMarkerParser.findDatePattern( "20/03/2026", "  dd/MM/yyyy  " ) );
    }

    @Test
    public void testSurroundingSpacesOfTheValueAreIgnored( )
    {
        assertEquals( LocalDate.of( 2026, 3, 20 ), ScheduleMarkerParser.parseDate( "  20/03/2026  ", CONFIGURED_PATTERN ) );
    }

    @Test
    public void testAMarkerCarryingADateAndATime( )
    {
        assertEquals( "dd/MM/yyyy HH:mm", ScheduleMarkerParser.findDateTimePattern( "20/03/2026 14:30", CONFIGURED_PATTERN ) );
        assertEquals( LocalDateTime.of( 2026, 3, 20, 14, 30 ), ScheduleMarkerParser.parseDateTime( "20/03/2026 14:30", "dd/MM/yyyy HH:mm" ) );
    }

    @Test
    public void testTheConfiguredPatternMayItselfCarryATime( )
    {
        assertEquals( "dd/MM/yyyy HH'h'mm", ScheduleMarkerParser.findDateTimePattern( "20/03/2026 14h30", "dd/MM/yyyy HH'h'mm" ) );
    }

    @Test
    public void testTheUsualDateAndTimeNotations( )
    {
        assertEquals( LocalDateTime.of( 2026, 3, 20, 14, 30 ),
                ScheduleMarkerParser.parseDateTime( "2026-03-20 14:30", ScheduleMarkerParser.findDateTimePattern( "2026-03-20 14:30", CONFIGURED_PATTERN ) ) );
        assertEquals( LocalDateTime.of( 2026, 3, 20, 14, 30 ),
                ScheduleMarkerParser.parseDateTime( "2026-03-20T14:30", ScheduleMarkerParser.findDateTimePattern( "2026-03-20T14:30", CONFIGURED_PATTERN ) ) );
        assertEquals( LocalDateTime.of( 2026, 3, 20, 14, 30, 15 ),
                ScheduleMarkerParser.parseDateTime( "20/03/2026 14:30:15", ScheduleMarkerParser.findDateTimePattern( "20/03/2026 14:30:15", CONFIGURED_PATTERN ) ) );
    }

    @Test
    public void testADateWithoutATimeCarriesNoDateTime( )
    {
        assertNull( ScheduleMarkerParser.findDateTimePattern( "20/03/2026", CONFIGURED_PATTERN ) );
        assertNull( ScheduleMarkerParser.findDateTimePattern( "", CONFIGURED_PATTERN ) );
        assertNull( ScheduleMarkerParser.findDateTimePattern( null, CONFIGURED_PATTERN ) );
    }

    @Test
    public void testADateAndTimeValueIsNotReadAsADateAlone( )
    {
        assertNull( ScheduleMarkerParser.findDatePattern( "20/03/2026 14:30", CONFIGURED_PATTERN ) );
    }

    @Test
    public void testTimeNotations( )
    {
        assertEquals( LocalTime.of( 9, 30 ), ScheduleMarkerParser.parseTime( "09:30" ) );
        assertEquals( LocalTime.of( 9, 30 ), ScheduleMarkerParser.parseTime( "09:30:00" ) );
        assertEquals( LocalTime.of( 9, 30 ), ScheduleMarkerParser.parseTime( "09h30" ) );
        assertEquals( LocalTime.of( 9, 30 ), ScheduleMarkerParser.parseTime( "9h30" ) );
        assertEquals( LocalTime.of( 9, 0 ), ScheduleMarkerParser.parseTime( "09h" ) );
        assertEquals( LocalTime.of( 14, 45 ), ScheduleMarkerParser.parseTime( " 14:45 " ) );
    }

    @Test
    public void testUnreadableTimeGivesNoTime( )
    {
        assertNull( ScheduleMarkerParser.parseTime( "morning" ) );
        assertNull( ScheduleMarkerParser.parseTime( "25:00" ) );
        assertNull( ScheduleMarkerParser.parseTime( "" ) );
        assertNull( ScheduleMarkerParser.parseTime( null ) );
    }
}
