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

import java.time.Duration;
import java.time.LocalDateTime;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteRetryConfig;
import fr.paris.lutece.test.LuteceTestCase;
import org.junit.jupiter.api.Test;

public class RetryPolicyTest extends LuteceTestCase
{
    private static final LocalDateTime ARRIVAL = LocalDateTime.of( 2026, 3, 20, 12, 0 );

    @Test
    public void testRetriesLeftWhileBelowTheMaximum( )
    {
        assertTrue( RetryPolicy.hasRetriesLeft( 0, 3 ) );
        assertTrue( RetryPolicy.hasRetriesLeft( 2, 3 ) );
        assertFalse( RetryPolicy.hasRetriesLeft( 3, 3 ) );
        assertFalse( RetryPolicy.hasRetriesLeft( 4, 3 ) );
    }

    @Test
    public void testDelayCountsFromTheArrivalInTheState( )
    {
        Duration delay = Duration.ofMinutes( 30 );

        assertFalse( RetryPolicy.isDelayElapsed( ARRIVAL, delay, ARRIVAL.plusMinutes( 29 ) ) );
        assertTrue( RetryPolicy.isDelayElapsed( ARRIVAL, delay, ARRIVAL.plusMinutes( 30 ) ) );
        assertTrue( RetryPolicy.isDelayElapsed( ARRIVAL, delay, ARRIVAL.plusHours( 2 ) ) );
    }

    @Test
    public void testAnUnknownArrivalDateDoesNotHoldTheResourceBack( )
    {
        assertTrue( RetryPolicy.isDelayElapsed( null, Duration.ofDays( 1 ), ARRIVAL ) );
    }

    @Test
    public void testDelayOfTheConfiguration( )
    {
        PrerequisiteRetryConfig config = new PrerequisiteRetryConfig( );
        config.setDelayDays( 1 );
        config.setDelayHours( 2 );
        config.setDelayMinutes( 3 );

        assertEquals( Duration.ofDays( 1 ).plusHours( 2 ).plusMinutes( 3 ), config.getDelay( ) );
        assertEquals( PrerequisiteRetryConfig.DEFAULT_MAX_RETRIES, config.getMaxRetries( ) );
        assertEquals( 1, config.getDelayMultiplier( ) );
    }

    @Test
    public void testTheDelayGrowsFromOneRetryToTheNext( )
    {
        Duration base = Duration.ofMinutes( 10 );

        assertEquals( Duration.ofMinutes( 10 ), RetryPolicy.computeDelay( base, 2, 0 ) );
        assertEquals( Duration.ofMinutes( 20 ), RetryPolicy.computeDelay( base, 2, 1 ) );
        assertEquals( Duration.ofMinutes( 40 ), RetryPolicy.computeDelay( base, 2, 2 ) );
        assertEquals( Duration.ofMinutes( 90 ), RetryPolicy.computeDelay( base, 3, 2 ) );
    }

    @Test
    public void testAMultiplierOfOneKeepsTheSameDelay( )
    {
        Duration base = Duration.ofMinutes( 10 );

        assertEquals( base, RetryPolicy.computeDelay( base, 1, 5 ) );
        assertEquals( base, RetryPolicy.computeDelay( base, 0, 5 ) );
    }

    @Test
    public void testAGrowingDelayIsCapped( )
    {
        assertEquals( RetryPolicy.MAX_DELAY, RetryPolicy.computeDelay( Duration.ofDays( 1 ), 10, 1000 ) );
    }

    @Test
    public void testNoDelayRetriesAtOnce( )
    {
        PrerequisiteRetryConfig config = new PrerequisiteRetryConfig( );

        assertTrue( RetryPolicy.isDelayElapsed( ARRIVAL, config.getDelay( ), ARRIVAL ) );
    }
}
