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
import org.junit.jupiter.api.Test;

public class ScheduleBaseTest extends LuteceTestCase
{
    @Test
    public void testEveryImplementedModeBelongsToABase( )
    {
        for ( ScheduleMode mode : ScheduleMode.getImplementedModes( ) )
        {
            assertTrue( mode.name( ), ScheduleBase.fromMode( mode ).getModes( ).contains( mode ) );
        }
    }

    @Test
    public void testTheBaseOfEachMode( )
    {
        assertEquals( ScheduleBase.STATE_ARRIVAL, ScheduleBase.fromMode( ScheduleMode.DELAY ) );
        assertEquals( ScheduleBase.STATE_ARRIVAL, ScheduleBase.fromMode( ScheduleMode.DELAY_AT_TIME ) );
        assertEquals( ScheduleBase.RESOURCE_DATE, ScheduleBase.fromMode( ScheduleMode.PROVIDER_DATE ) );
        assertEquals( ScheduleBase.FIXED, ScheduleBase.fromMode( ScheduleMode.FIXED_DATE ) );
    }

    @Test
    public void testAnUnsetModeFallsOnTheFirstBase( )
    {
        assertEquals( ScheduleBase.STATE_ARRIVAL, ScheduleBase.fromMode( null ) );
    }

    @Test
    public void testAModeThatCannotBeSelectedIsNotOffered( )
    {
        assertFalse( ScheduleMode.CYCLIC.isImplemented( ) );

        for ( ScheduleBase base : ScheduleBase.values( ) )
        {
            assertFalse( base.name( ), base.getModes( ).contains( ScheduleMode.CYCLIC ) );
        }
    }
}
