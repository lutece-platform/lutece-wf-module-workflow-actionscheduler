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

import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

public class PrerequisiteScheduleConfigDaoTest extends LuteceTestCase
{
    private static final int ID_PREREQUISITE = 9101;
    private static final String PROVIDER = "providerManager.@.42";
    private static final String DATE_MARKER = "appointment_date";
    private static final String TIME_MARKER = "appointment_time";
    private static final String DATE_PATTERN = "dd/MM/yyyy";
    private static final String TIME_PATTERN = "HH:mm";

    private PrerequisiteScheduleConfigDAO _dao = new PrerequisiteScheduleConfigDAO( );

    @AfterEach
    @Override
    protected void tearDown( ) throws Exception
    {
        _dao.removeConfig( ID_PREREQUISITE );
        super.tearDown( );
    }

    @Test
    public void testCRUDOfAProviderDateConfig( )
    {
        _dao.createConfig( newProviderDateConfig( true ) );

        PrerequisiteScheduleConfig load = (PrerequisiteScheduleConfig) _dao.findByPrimaryKey( ID_PREREQUISITE );
        assertNotNull( load );
        assertEquals( ScheduleMode.PROVIDER_DATE, load.getScheduleModeValue( ) );
        assertEquals( PROVIDER, load.getProvider( ) );
        assertEquals( DATE_MARKER, load.getDateMarker( ) );
        assertEquals( TIME_MARKER, load.getTimeMarker( ) );
        assertEquals( DATE_PATTERN, load.getDatePattern( ) );
        assertEquals( TIME_PATTERN, load.getTimePattern( ) );
        assertEquals( ScheduleDirection.BEFORE, load.getDirectionValue( ) );
        assertEquals( 3, load.getDelayDays( ) );
        assertEquals( 30, load.getDelayMinutes( ) );
        assertTrue( load.isRefreshOnEvaluation( ) );
        assertTrue( load.isConsistent( ) );

        load.setDirection( ScheduleDirection.AFTER.name( ) );
        load.setRefreshOnEvaluation( false );
        _dao.updateConfig( load );

        load = (PrerequisiteScheduleConfig) _dao.findByPrimaryKey( ID_PREREQUISITE );
        assertEquals( ScheduleDirection.AFTER, load.getDirectionValue( ) );
        assertFalse( load.isRefreshOnEvaluation( ) );

        _dao.removeConfig( ID_PREREQUISITE );
        assertNull( _dao.findByPrimaryKey( ID_PREREQUISITE ) );
    }

    @Test
    public void testRefreshOnEvaluationDefaultsToFalse( )
    {
        _dao.createConfig( newProviderDateConfig( false ) );

        PrerequisiteScheduleConfig load = (PrerequisiteScheduleConfig) _dao.findByPrimaryKey( ID_PREREQUISITE );
        assertFalse( load.isRefreshOnEvaluation( ) );
    }

    /**
     * Build a complete configuration of the PROVIDER_DATE mode
     *
     * @param bRefreshOnEvaluation
     *            whether the execution date must be recomputed on every evaluation
     * @return the configuration
     */
    private PrerequisiteScheduleConfig newProviderDateConfig( boolean bRefreshOnEvaluation )
    {
        PrerequisiteScheduleConfig config = new PrerequisiteScheduleConfig( );
        config.setIdPrerequisite( ID_PREREQUISITE );
        config.setScheduleMode( ScheduleMode.PROVIDER_DATE.name( ) );
        config.setProvider( PROVIDER );
        config.setDateMarker( DATE_MARKER );
        config.setTimeMarker( TIME_MARKER );
        config.setDatePattern( DATE_PATTERN );
        config.setTimePattern( TIME_PATTERN );
        config.setDirection( ScheduleDirection.BEFORE.name( ) );
        config.setDelayDays( 3 );
        config.setDelayMinutes( 30 );
        config.setRefreshOnEvaluation( bRefreshOnEvaluation );

        return config;
    }
}
