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
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

/**
 * Reads the date and the time of the day out of the values of the markers of a provider.
 *
 * The value of a marker is not a date but its rendering : a provider formats the data of the resource for display, with
 * the notation of the default locale of the server. The configured pattern is therefore tried first, and the usual
 * notations after it, so that a pattern which does not match the rendering of the server does not silently stop the
 * schedule.
 *
 * This class holds no state and performs no database access.
 */
public final class ScheduleMarkerParser
{
    /**
     * The notations tried when the configured pattern does not match the value of the marker, most specific first
     */
    public static final List<String> FALLBACK_DATE_PATTERNS = Collections.unmodifiableList( Arrays.asList( "dd/MM/yyyy", "yyyy-MM-dd", "dd/MM/yy" ) );

    /**
     * The notations tried when the value of the date marker carries a time of the day as well as a date, most specific
     * first
     */
    public static final List<String> FALLBACK_DATE_TIME_PATTERNS = Collections.unmodifiableList( Arrays.asList( "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy HH'h'mm", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm", "dd/MM/yy HH:mm" ) );

    private static final List<String> TIME_PATTERNS = Collections.unmodifiableList( Arrays.asList( "HH:mm:ss", "HH:mm", "HH'h'mm", "H'h'mm", "HH'h'" ) );

    /**
     * Private constructor
     */
    private ScheduleMarkerParser( )
    {
    }

    /**
     * Find the pattern that reads the value of a date marker as a date and a time of the day. A marker often carries
     * both — a date of appointment is a moment, not a day — and the time it carries is more faithful than a separate
     * marker.
     *
     * @param strValue
     *            the value of the marker
     * @param strConfiguredPattern
     *            the pattern of the configuration, which may itself hold a time
     * @return the pattern to read the value with, or null when the value carries no time of the day
     */
    public static String findDateTimePattern( String strValue, String strConfiguredPattern )
    {
        if ( StringUtils.isBlank( strValue ) )
        {
            return null;
        }

        String strPatternOfConfig = StringUtils.trimToNull( strConfiguredPattern );

        if ( parseDateTime( strValue, strPatternOfConfig ) != null )
        {
            return strPatternOfConfig;
        }

        for ( String strPattern : FALLBACK_DATE_TIME_PATTERNS )
        {
            if ( parseDateTime( strValue, strPattern ) != null )
            {
                return strPattern;
            }
        }

        return null;
    }

    /**
     * Read the value of a date marker as a date and a time of the day, with one pattern. A pattern that holds no time,
     * or that is not a valid pattern, reads nothing rather than throwing.
     *
     * @param strValue
     *            the value of the marker
     * @param strPattern
     *            the pattern to read the value with
     * @return the date and the time, or null when the value does not match the pattern
     */
    public static LocalDateTime parseDateTime( String strValue, String strPattern )
    {
        if ( StringUtils.isBlank( strValue ) || StringUtils.isBlank( strPattern ) )
        {
            return null;
        }

        try
        {
            return LocalDateTime.parse( strValue.trim( ), DateTimeFormatter.ofPattern( strPattern.trim( ) ) );
        }
        catch( DateTimeParseException | IllegalArgumentException e )
        {
            return null;
        }
    }

    /**
     * Find the pattern that reads the value of a date marker : the configured one when it matches, the first of the
     * usual notations that matches otherwise.
     *
     * @param strValue
     *            the value of the marker
     * @param strConfiguredPattern
     *            the pattern of the configuration
     * @return the pattern to read the value with, or null when none matches
     */
    public static String findDatePattern( String strValue, String strConfiguredPattern )
    {
        if ( StringUtils.isBlank( strValue ) )
        {
            return null;
        }

        String strPatternOfConfig = StringUtils.trimToNull( strConfiguredPattern );

        if ( parseDate( strValue, strPatternOfConfig ) != null )
        {
            return strPatternOfConfig;
        }

        for ( String strPattern : FALLBACK_DATE_PATTERNS )
        {
            if ( parseDate( strValue, strPattern ) != null )
            {
                return strPattern;
            }
        }

        return null;
    }

    /**
     * Read the value of a date marker with one pattern. A pattern that is not a valid date pattern reads nothing rather
     * than throwing : it is configured by an administrator, not by the code.
     *
     * @param strValue
     *            the value of the marker
     * @param strPattern
     *            the pattern to read the value with
     * @return the date, or null when the value does not match the pattern
     */
    public static LocalDate parseDate( String strValue, String strPattern )
    {
        if ( StringUtils.isBlank( strValue ) || StringUtils.isBlank( strPattern ) )
        {
            return null;
        }

        try
        {
            return LocalDate.parse( strValue.trim( ), DateTimeFormatter.ofPattern( strPattern.trim( ) ) );
        }
        catch( DateTimeParseException | IllegalArgumentException e )
        {
            return null;
        }
    }

    /**
     * Read the value of a time marker. The value is tried against the usual notations of a time of the day rather than
     * against a configured pattern : a time is short enough for the guess to be safe, and it spares the administrator a
     * second pattern to fill.
     *
     * @param strValue
     *            the value of the marker
     * @return the time of the day, or null when the value cannot be read
     */
    public static LocalTime parseTime( String strValue )
    {
        return parseTime( strValue, null );
    }

    /**
     * Read the value of a time marker, with the configured format when it matches and with the usual notations of a time
     * of the day otherwise.
     *
     * @param strValue
     *            the value of the marker
     * @param strConfiguredPattern
     *            the format of the configuration, optional
     * @return the time of the day, or null when the value cannot be read
     */
    public static LocalTime parseTime( String strValue, String strConfiguredPattern )
    {
        if ( StringUtils.isBlank( strValue ) )
        {
            return null;
        }

        String strTime = strValue.trim( );
        LocalTime configuredTime = parseTimeWithPattern( strTime, strConfiguredPattern );

        if ( configuredTime != null )
        {
            return configuredTime;
        }

        for ( String strPattern : TIME_PATTERNS )
        {
            LocalTime time = parseTimeWithPattern( strTime, strPattern );

            if ( time != null )
            {
                return time;
            }
        }

        return null;
    }

    /**
     * Read the value of a time marker with one pattern. A pattern that is not a valid time pattern reads nothing rather
     * than throwing : it is configured by an administrator, not by the code.
     *
     * @param strValue
     *            the value of the marker
     * @param strPattern
     *            the pattern to read the value with
     * @return the time of the day, or null when the value does not match the pattern
     */
    private static LocalTime parseTimeWithPattern( String strValue, String strPattern )
    {
        if ( StringUtils.isBlank( strPattern ) )
        {
            return null;
        }

        try
        {
            return LocalTime.parse( strValue, DateTimeFormatter.ofPattern( strPattern.trim( ) ) );
        }
        catch( DateTimeParseException | IllegalArgumentException e )
        {
            return null;
        }
    }
}
