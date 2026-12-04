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

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.workflowcore.business.prerequisite.DefaultPrerequisiteConfig;

/**
 * Configuration of the schedule prerequisite : how the execution date of the action is computed.
 *
 * Dates and times are held as strings because the configuration bean is populated from the request by
 * {@link fr.paris.lutece.util.bean.BeanUtil}, which does not convert temporal types reliably. They are stored in the
 * HTML input formats : ISO date (yyyy-MM-dd) and 24h time (HH:mm).
 */
public class PrerequisiteScheduleConfig extends DefaultPrerequisiteConfig
{
    /**
     * The type of this prerequisite
     */
    public static final String PREREQUISITE_TYPE = "workflow.prerequisite.schedule";

    /**
     * Format of the date fields, as produced by an HTML date input
     */
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * Format of the time fields, as produced by an HTML time input
     */
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern( "HH:mm" );

    private static final long serialVersionUID = 7940081517098908001L;

    private String _strScheduleMode;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayDays;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayHours;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nDelayMinutes;
    private String _strExecutionTime;
    private String _strFixedDate;
    @Min( value = 0, message = "#i18n{module.workflow.actionscheduler.validation.delay_negative}" )
    private int _nCycleDays;
    private String _strProvider;
    private String _strDateMarker;
    private String _strTimeMarker;
    private String _strDatePattern;
    private String _strTimePattern;
    private String _strDirection;
    private boolean _bRefreshOnEvaluation;

    /** Transient : asked by the configuration form, never stored */
    private boolean _bRecomputeSchedules;

    /** Transient : asked by the configuration form, never stored */
    private boolean _bDeleteExpiredSchedules;

    /**
     * Get the schedule mode, as the name of a {@link ScheduleMode}
     *
     * @return the schedule mode
     */
    public String getScheduleMode( )
    {
        return _strScheduleMode;
    }

    /**
     * Set the schedule mode
     *
     * @param strScheduleMode
     *            the name of a {@link ScheduleMode}
     */
    public void setScheduleMode( String strScheduleMode )
    {
        _strScheduleMode = strScheduleMode;
    }

    /**
     * Get the number of days of the delay
     *
     * @return the number of days
     */
    public int getDelayDays( )
    {
        return _nDelayDays;
    }

    /**
     * Set the number of days of the delay
     *
     * @param nDelayDays
     *            the number of days
     */
    public void setDelayDays( int nDelayDays )
    {
        _nDelayDays = nDelayDays;
    }

    /**
     * Get the number of hours of the delay
     *
     * @return the number of hours
     */
    public int getDelayHours( )
    {
        return _nDelayHours;
    }

    /**
     * Set the number of hours of the delay
     *
     * @param nDelayHours
     *            the number of hours
     */
    public void setDelayHours( int nDelayHours )
    {
        _nDelayHours = nDelayHours;
    }

    /**
     * Get the number of minutes of the delay, added to the days and the hours
     *
     * @return the number of minutes
     */
    public int getDelayMinutes( )
    {
        return _nDelayMinutes;
    }

    /**
     * Set the number of minutes of the delay
     *
     * @param nDelayMinutes
     *            the number of minutes
     */
    public void setDelayMinutes( int nDelayMinutes )
    {
        _nDelayMinutes = nDelayMinutes;
    }

    /**
     * Get the time of the day of the execution, as HH:mm
     *
     * @return the execution time
     */
    public String getExecutionTime( )
    {
        return _strExecutionTime;
    }

    /**
     * Set the time of the day of the execution
     *
     * @param strExecutionTime
     *            the execution time, as HH:mm
     */
    public void setExecutionTime( String strExecutionTime )
    {
        _strExecutionTime = strExecutionTime;
    }

    /**
     * Get the absolute execution date, as yyyy-MM-dd
     *
     * @return the fixed date
     */
    public String getFixedDate( )
    {
        return _strFixedDate;
    }

    /**
     * Set the absolute execution date
     *
     * @param strFixedDate
     *            the fixed date, as yyyy-MM-dd
     */
    public void setFixedDate( String strFixedDate )
    {
        _strFixedDate = strFixedDate;
    }

    /**
     * Get the number of days between two executions
     *
     * @return the number of days of the cycle
     */
    public int getCycleDays( )
    {
        return _nCycleDays;
    }

    /**
     * Set the number of days between two executions
     *
     * @param nCycleDays
     *            the number of days of the cycle
     */
    public void setCycleDays( int nCycleDays )
    {
        _nCycleDays = nCycleDays;
    }

    /**
     * Get the complete id of the provider of the base date
     *
     * @return the complete provider id
     */
    public String getProvider( )
    {
        return _strProvider;
    }

    /**
     * Set the complete id of the provider of the base date
     *
     * @param strProvider
     *            the complete provider id
     */
    public void setProvider( String strProvider )
    {
        _strProvider = strProvider;
    }

    /**
     * Get the marker holding the base date
     *
     * @return the date marker
     */
    public String getDateMarker( )
    {
        return _strDateMarker;
    }

    /**
     * Set the marker holding the base date
     *
     * @param strDateMarker
     *            the date marker
     */
    public void setDateMarker( String strDateMarker )
    {
        _strDateMarker = strDateMarker;
    }

    /**
     * Get the marker holding the time of the base date
     *
     * @return the time marker
     */
    public String getTimeMarker( )
    {
        return _strTimeMarker;
    }

    /**
     * Set the marker holding the time of the base date
     *
     * @param strTimeMarker
     *            the time marker
     */
    public void setTimeMarker( String strTimeMarker )
    {
        _strTimeMarker = strTimeMarker;
    }

    /**
     * Get the pattern used to parse the value of the date marker
     *
     * @return the date pattern
     */
    public String getDatePattern( )
    {
        return _strDatePattern;
    }

    /**
     * Set the pattern used to parse the value of the date marker
     *
     * @param strDatePattern
     *            the date pattern
     */
    public void setDatePattern( String strDatePattern )
    {
        _strDatePattern = strDatePattern;
    }

    /**
     * Get the format the value of the time marker is read with. Optional : without it the usual notations of a time of
     * the day are tried.
     *
     * @return the time format
     */
    public String getTimePattern( )
    {
        return _strTimePattern;
    }

    /**
     * Set the format the value of the time marker is read with
     *
     * @param strTimePattern
     *            the time format
     */
    public void setTimePattern( String strTimePattern )
    {
        _strTimePattern = strTimePattern;
    }

    /**
     * Get the direction of the delay relative to the base date : BEFORE or AFTER
     *
     * @return the direction
     */
    public String getDirection( )
    {
        return _strDirection;
    }

    /**
     * Set the direction of the delay relative to the base date
     *
     * @param strDirection
     *            BEFORE or AFTER
     */
    public void setDirection( String strDirection )
    {
        _strDirection = strDirection;
    }

    /**
     * Whether the execution date must be recomputed on every evaluation of the prerequisite, instead of being frozen
     * at the first one. Only the PROVIDER_DATE mode has a reference date that can move — the date read from the
     * resource — so the other modes ignore this setting.
     *
     * Recomputing costs one provider call and its queries per resource and per evaluation, where a frozen date only
     * costs a cached read : leave it off unless the reference date of the resource really changes.
     *
     * @return true if the execution date must be recomputed on every evaluation
     */
    public boolean isRefreshOnEvaluation( )
    {
        return _bRefreshOnEvaluation;
    }

    /**
     * Set whether the execution date must be recomputed on every evaluation of the prerequisite
     *
     * @param bRefreshOnEvaluation
     *            true if the execution date must be recomputed on every evaluation
     */
    public void setRefreshOnEvaluation( boolean bRefreshOnEvaluation )
    {
        _bRefreshOnEvaluation = bRefreshOnEvaluation;
    }

    /**
     * Whether the executions already planned with the previous configuration must be recomputed. Answered in the
     * configuration form when the configuration is modified, and never stored.
     *
     * @return true if the planned executions must be recomputed
     */
    public boolean isRecomputeSchedules( )
    {
        return _bRecomputeSchedules;
    }

    /**
     * Set whether the executions already planned with the previous configuration must be recomputed
     *
     * @param bRecomputeSchedules
     *            true if the planned executions must be recomputed
     */
    public void setRecomputeSchedules( boolean bRecomputeSchedules )
    {
        _bRecomputeSchedules = bRecomputeSchedules;
    }

    /**
     * Whether the planned executions whose recomputed date is already past must be dropped instead of being kept — a
     * recomputed date in the past makes the action execute on the next pass of the daemon. A dropped execution is
     * planned again from scratch, as if the resource had just entered the state.
     *
     * Answered in the configuration form when the configuration is modified, and never stored.
     *
     * @return true if the expired planned executions must be dropped
     */
    public boolean isDeleteExpiredSchedules( )
    {
        return _bDeleteExpiredSchedules;
    }

    /**
     * Set whether the planned executions whose recomputed date is already past must be dropped
     *
     * @param bDeleteExpiredSchedules
     *            true if the expired planned executions must be dropped
     */
    public void setDeleteExpiredSchedules( boolean bDeleteExpiredSchedules )
    {
        _bDeleteExpiredSchedules = bDeleteExpiredSchedules;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPrerequisiteType( )
    {
        return PREREQUISITE_TYPE;
    }

    /**
     * Get the schedule mode as an enum value
     *
     * @return the mode, or null if it is not set or unknown
     */
    public ScheduleMode getScheduleModeValue( )
    {
        return ScheduleMode.fromName( _strScheduleMode );
    }

    /**
     * Get the direction of the delay as an enum value
     *
     * @return the direction, or null if it is not set or unknown
     */
    public ScheduleDirection getDirectionValue( )
    {
        return ScheduleDirection.fromName( _strDirection );
    }

    /**
     * Get the complete id of the provider of the reference date, as built by
     * {@link fr.paris.lutece.plugins.workflow.service.provider.ProviderManagerUtil}
     *
     * @return the complete id of the provider, or null if it is not set
     */
    public String getProviderValue( )
    {
        return StringUtils.isBlank( _strProvider ) ? null : _strProvider.trim( );
    }

    /**
     * Get the absolute execution date as a date
     *
     * @return the date, or null if it is not set or malformed
     */
    public LocalDate getFixedDateValue( )
    {
        if ( StringUtils.isBlank( _strFixedDate ) )
        {
            return null;
        }

        try
        {
            return LocalDate.parse( _strFixedDate.trim( ), DATE_FORMATTER );
        }
        catch( DateTimeParseException e )
        {
            return null;
        }
    }

    /**
     * Get the time of the day of the execution as a time
     *
     * @return the time, or null if it is not set or malformed
     */
    public LocalTime getExecutionTimeValue( )
    {
        if ( StringUtils.isBlank( _strExecutionTime ) )
        {
            return null;
        }

        try
        {
            return LocalTime.parse( _strExecutionTime.trim( ), TIME_FORMATTER );
        }
        catch( DateTimeParseException e )
        {
            return null;
        }
    }

    /**
     * Whether the configuration holds every field required by its mode. Checked by the bean validation of the
     * configuration form, and by the service before computing an execution date.
     *
     * @return true if the configuration is usable
     */
    @AssertTrue( message = "#i18n{module.workflow.actionscheduler.validation.schedule_inconsistent}" )
    public boolean isConsistent( )
    {
        ScheduleMode mode = getScheduleModeValue( );

        if ( mode == null || !mode.isImplemented( ) )
        {
            return false;
        }

        switch( mode )
        {
            case DELAY:
                return _nDelayDays >= 0 && _nDelayHours >= 0 && _nDelayMinutes >= 0;
            case DELAY_AT_TIME:
                return _nDelayDays >= 0 && getExecutionTimeValue( ) != null;
            case FIXED_DATE:
                return getFixedDateValue( ) != null;
            case PROVIDER_DATE:
                return isProviderDateConsistent( );
            case PROVIDER_DATE_AT_TIME:
                return isProviderDateConsistent( ) && getExecutionTimeValue( ) != null;
            default:
                return false;
        }
    }

    /**
     * Whether the configuration of the PROVIDER_DATE mode is complete : a provider, the marker holding the reference
     * date and the pattern to read it are all needed, as well as a direction to know on which side of the reference
     * date the delay applies. The marker of the time of the day is optional : without it the reference date falls at
     * midnight, or at the configured time of the day when there is one.
     *
     * @return true if the configuration can produce an execution date
     */
    private boolean isProviderDateConsistent( )
    {
        return getProviderValue( ) != null && StringUtils.isNotBlank( _strDateMarker ) && StringUtils.isNotBlank( _strDatePattern )
                && getDirectionValue( ) != null && _nDelayDays >= 0;
    }
}
