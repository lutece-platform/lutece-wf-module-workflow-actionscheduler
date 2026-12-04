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

import java.time.Duration;

import jakarta.validation.constraints.Min;

import fr.paris.lutece.plugins.workflowcore.business.prerequisite.DefaultPrerequisiteConfig;

/**
 * Configuration of the retry prerequisite : how long the action waits after the arrival of the resource in its state,
 * and how many times it may be performed on a resource.
 */
public class PrerequisiteRetryConfig extends DefaultPrerequisiteConfig
{
    /**
     * The type of this prerequisite
     */
    public static final String PREREQUISITE_TYPE = "workflow.prerequisite.retry";

    /**
     * The number of attempts offered by a new configuration
     */
    public static final int DEFAULT_MAX_RETRIES = 3;

    private static final long serialVersionUID = -2716283411540871257L;

    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayDays;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayHours;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayMinutes;
    @Min( value = 1, message = "#i18n{module.workflow.actionscheduler.validation.max_retries_min}" )
    private int _nMaxRetries = DEFAULT_MAX_RETRIES;
    @Min( value = 1, message = "#i18n{module.workflow.actionscheduler.validation.delay_multiplier_min}" )
    private int _nDelayMultiplier = 1;

    /** Transient : asked by the configuration form, never stored */
    private boolean _bResetCounters;

    /**
     * Get the delay in days
     *
     * @return the delay in days
     */
    public int getDelayDays( )
    {
        return _nDelayDays;
    }

    /**
     * Set the delay in days
     *
     * @param nDelayDays
     *            the delay in days
     */
    public void setDelayDays( int nDelayDays )
    {
        _nDelayDays = nDelayDays;
    }

    /**
     * Get the delay in hours
     *
     * @return the delay in hours
     */
    public int getDelayHours( )
    {
        return _nDelayHours;
    }

    /**
     * Set the delay in hours
     *
     * @param nDelayHours
     *            the delay in hours
     */
    public void setDelayHours( int nDelayHours )
    {
        _nDelayHours = nDelayHours;
    }

    /**
     * Get the delay in minutes
     *
     * @return the delay in minutes
     */
    public int getDelayMinutes( )
    {
        return _nDelayMinutes;
    }

    /**
     * Set the delay in minutes
     *
     * @param nDelayMinutes
     *            the delay in minutes
     */
    public void setDelayMinutes( int nDelayMinutes )
    {
        _nDelayMinutes = nDelayMinutes;
    }

    /**
     * Get the maximum number of times the action may be performed on a resource
     *
     * @return the maximum number of retries
     */
    public int getMaxRetries( )
    {
        return _nMaxRetries;
    }

    /**
     * Set the maximum number of times the action may be performed on a resource
     *
     * @param nMaxRetries
     *            the maximum number of retries
     */
    public void setMaxRetries( int nMaxRetries )
    {
        _nMaxRetries = nMaxRetries;
    }

    /**
     * Get the factor the delay is multiplied by from one retry to the next : 1 keeps the same delay before every retry,
     * 2 doubles it each time
     *
     * @return the multiplier of the delay
     */
    public int getDelayMultiplier( )
    {
        return _nDelayMultiplier;
    }

    /**
     * Set the factor the delay is multiplied by from one retry to the next
     *
     * @param nDelayMultiplier
     *            the multiplier of the delay
     */
    public void setDelayMultiplier( int nDelayMultiplier )
    {
        _nDelayMultiplier = nDelayMultiplier;
    }

    /**
     * Whether the administrator asked to reset the counters of the resources when saving the configuration
     *
     * @return true to reset the counters
     */
    public boolean isResetCounters( )
    {
        return _bResetCounters;
    }

    /**
     * Ask to reset the counters of the resources when saving the configuration
     *
     * @param bResetCounters
     *            true to reset the counters
     */
    public void setResetCounters( boolean bResetCounters )
    {
        _bResetCounters = bResetCounters;
    }

    /**
     * The delay configured before the first retry, which the multiplier then grows
     *
     * @return the delay, never negative
     */
    public Duration getDelay( )
    {
        Duration delay = Duration.ofDays( _nDelayDays ).plusHours( _nDelayHours ).plusMinutes( _nDelayMinutes );

        return delay.isNegative( ) ? Duration.ZERO : delay;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPrerequisiteType( )
    {
        return PREREQUISITE_TYPE;
    }
}
