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

/**
 * The rules of the retry prerequisite, apart from any storage so that they can be tested on their own.
 */
public final class RetryPolicy
{
    /**
     * The longest delay a growing delay can reach : far beyond any useful retry, it only keeps the computation from
     * overflowing
     */
    public static final Duration MAX_DELAY = Duration.ofDays( 3650 );

    /**
     * Private constructor : static methods only
     */
    private RetryPolicy( )
    {
    }

    /**
     * Whether the resource may still be retried
     *
     * @param nRetryCount
     *            the number of times the action has already been performed on the resource
     * @param nMaxRetries
     *            the maximum number of times the action may be performed
     * @return true while the counter is below the maximum
     */
    public static boolean hasRetriesLeft( int nRetryCount, int nMaxRetries )
    {
        return nRetryCount < nMaxRetries;
    }

    /**
     * The delay before the next retry : the base delay before the first one, multiplied by the multiplier after each
     * retry already performed. With a base delay of 10 minutes and a multiplier of 2, the retries wait 10, 20, 40, 80
     * minutes...
     *
     * @param baseDelay
     *            the delay before the first retry
     * @param nMultiplier
     *            the factor the delay is multiplied by from one retry to the next ; below 1, the delay does not grow
     * @param nRetryCount
     *            the number of retries already performed
     * @return the delay before the next retry, at most {@link #MAX_DELAY}
     */
    public static Duration computeDelay( Duration baseDelay, int nMultiplier, int nRetryCount )
    {
        Duration delay = baseDelay;

        if ( nMultiplier <= 1 )
        {
            return delay;
        }

        for ( int i = 0; i < nRetryCount; i++ )
        {
            delay = delay.multipliedBy( nMultiplier );

            if ( delay.compareTo( MAX_DELAY ) >= 0 )
            {
                return MAX_DELAY;
            }
        }

        return delay;
    }

    /**
     * Whether the delay counted from the arrival of the resource in its state has elapsed.
     *
     * A resource with no arrival date entered the workflow before the date was recorded : the delay cannot be counted,
     * and holding the resource back for ever would be worse than retrying it now.
     *
     * @param arrivalDate
     *            the date the resource entered its state, or null when it is unknown
     * @param delay
     *            the delay to wait
     * @param now
     *            the current date
     * @return true once the delay has elapsed
     */
    public static boolean isDelayElapsed( LocalDateTime arrivalDate, Duration delay, LocalDateTime now )
    {
        if ( arrivalDate == null )
        {
            return true;
        }

        return !now.isBefore( arrivalDate.plus( delay ) );
    }
}
