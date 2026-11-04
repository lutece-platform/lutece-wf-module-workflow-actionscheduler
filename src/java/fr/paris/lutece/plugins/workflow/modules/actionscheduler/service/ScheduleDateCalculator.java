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
import java.time.LocalTime;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleConfig;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleDirection;
import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.ScheduleMode;

/**
 * Computes the execution date of a scheduled action from its configuration. This class holds no state and performs no
 * database access : it is the single source of truth of the schedule semantics.
 */
public final class ScheduleDateCalculator
{
    /**
     * Private constructor
     */
    private ScheduleDateCalculator( )
    {
    }

    /**
     * Compute the date at which the action becomes executable, for the modes that need nothing but the configuration
     * and the date of the first evaluation. The PROVIDER_DATE mode always gives null here : it needs the reference date
     * read from the resource.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param firstTestDate
     *            the date of the first evaluation of the prerequisite for the resource
     * @return the execution date, or null if the configuration cannot produce one
     */
    public static LocalDateTime computeExecutionDate( PrerequisiteScheduleConfig config, LocalDateTime firstTestDate )
    {
        return computeExecutionDate( config, firstTestDate, null );
    }

    /**
     * Compute the date at which the action becomes executable.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param firstTestDate
     *            the date of the first evaluation of the prerequisite for the resource
     * @param referenceDate
     *            the date read from the resource, used by the PROVIDER_DATE mode and ignored by the other modes. Null
     *            when the resource gives no date : the PROVIDER_DATE mode then produces no execution date.
     * @return the execution date, or null if the configuration cannot produce one
     */
    public static LocalDateTime computeExecutionDate( PrerequisiteScheduleConfig config, LocalDateTime firstTestDate, LocalDateTime referenceDate )
    {
        if ( config == null || firstTestDate == null || !config.isConsistent( ) )
        {
            return null;
        }

        ScheduleMode mode = config.getScheduleModeValue( );

        switch( mode )
        {
            case DELAY:
                return firstTestDate.plusDays( config.getDelayDays( ) ).plusHours( config.getDelayHours( ) ).plusMinutes( config.getDelayMinutes( ) );
            case DELAY_AT_TIME:
                return computeDelayAtTime( config, firstTestDate );
            case FIXED_DATE:
                return computeFixedDate( config );
            case PROVIDER_DATE:
            case PROVIDER_DATE_AT_TIME:
                return computeProviderDate( config, referenceDate );
            default:
                return null;
        }
    }

    /**
     * Compute the execution date of the DELAY_AT_TIME mode : the configured number of days after the first evaluation,
     * at the configured time of the day. When the resulting date would not be after the first evaluation — a delay of
     * zero day configured at a time that is already past — the execution is moved to the next day, so that the delay is
     * never shorter than configured.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param firstTestDate
     *            the date of the first evaluation of the prerequisite
     * @return the execution date
     */
    private static LocalDateTime computeDelayAtTime( PrerequisiteScheduleConfig config, LocalDateTime firstTestDate )
    {
        LocalTime executionTime = config.getExecutionTimeValue( );
        LocalDateTime executionDate = firstTestDate.plusDays( config.getDelayDays( ) ).toLocalDate( ).atTime( executionTime );

        if ( !executionDate.isAfter( firstTestDate ) )
        {
            executionDate = executionDate.plusDays( 1 );
        }

        return executionDate;
    }

    /**
     * Compute the execution date of the FIXED_DATE mode : the configured date, at the configured time of the day, or at
     * midnight when no time is configured. A date in the past makes the action executable at once.
     *
     * @param config
     *            the configuration of the prerequisite
     * @return the execution date
     */
    private static LocalDateTime computeFixedDate( PrerequisiteScheduleConfig config )
    {
        LocalTime executionTime = config.getExecutionTimeValue( );

        return config.getFixedDateValue( ).atTime( executionTime != null ? executionTime : LocalTime.MIDNIGHT );
    }

    /**
     * Compute the execution date of the two modes that read a date from the resource : the configured number of days
     * before or after it.
     *
     * The time of the day is what separates them. PROVIDER_DATE keeps the time the resource carries, so an execution
     * three days before an appointment falls at the hour of the appointment. PROVIDER_DATE_AT_TIME replaces it by the
     * configured time, so the same execution falls at 09:00 whatever the hour of the appointment.
     *
     * A date in the past makes the action executable at once, exactly as the FIXED_DATE mode does.
     *
     * @param config
     *            the configuration of the prerequisite
     * @param referenceDate
     *            the date read from the resource
     * @return the execution date, or null if the resource gives no date
     */
    private static LocalDateTime computeProviderDate( PrerequisiteScheduleConfig config, LocalDateTime referenceDate )
    {
        if ( referenceDate == null )
        {
            return null;
        }

        int nDelayDays = config.getDelayDays( );
        LocalDateTime executionDate = config.getDirectionValue( ) == ScheduleDirection.BEFORE ? referenceDate.minusDays( nDelayDays )
                : referenceDate.plusDays( nDelayDays );

        if ( config.getScheduleModeValue( ) != ScheduleMode.PROVIDER_DATE_AT_TIME )
        {
            return executionDate;
        }

        return executionDate.toLocalDate( ).atTime( config.getExecutionTimeValue( ) );
    }
}
