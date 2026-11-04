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

import java.util.ArrayList;
import java.util.List;

/**
 * The available ways to compute the execution date of a scheduled action.
 */
public enum ScheduleMode
{
    /** Execute the action nDelayDays days and nDelayHours hours after the first evaluation of the prerequisite */
    DELAY( true ),

    /** Execute the action nDelayDays days after the first evaluation of the prerequisite, at a fixed time of the day */
    DELAY_AT_TIME( true ),

    /** Execute the action at an absolute date and time */
    FIXED_DATE( true ),

    /** Execute the action every nCycleDays days from a given date, at a fixed time of the day. Not implemented yet. */
    CYCLIC( false ),

    /** Execute the action nDelayDays days before or after a date and time provided by a marker of a provider */
    PROVIDER_DATE( true ),

    /**
     * Execute the action nDelayDays days before or after a date provided by a marker of a provider, at a fixed time of
     * the day rather than at the time the resource carries
     */
    PROVIDER_DATE_AT_TIME( true );

    /** i18n key prefix of the mode labels */
    public static final String I18N_KEY_PREFIX = "module.workflow.actionscheduler.mode.";

    private final boolean _bImplemented;

    /**
     * Constructor
     *
     * @param bImplemented
     *            whether the mode can be selected in the configuration form
     */
    ScheduleMode( boolean bImplemented )
    {
        _bImplemented = bImplemented;
    }

    /**
     * Whether the mode can be selected in the configuration form
     *
     * @return true if the mode is implemented
     */
    public boolean isImplemented( )
    {
        return _bImplemented;
    }

    /**
     * The i18n key of the label of this mode
     *
     * @return the i18n key
     */
    public String getTitleI18nKey( )
    {
        return I18N_KEY_PREFIX + name( );
    }

    /**
     * The modes that can be selected in the configuration form
     *
     * @return the list of implemented modes
     */
    public static List<ScheduleMode> getImplementedModes( )
    {
        List<ScheduleMode> listModes = new ArrayList<>( );

        for ( ScheduleMode mode : values( ) )
        {
            if ( mode.isImplemented( ) )
            {
                listModes.add( mode );
            }
        }

        return listModes;
    }

    /**
     * Find a mode by its name, without throwing on unknown or empty values
     *
     * @param strName
     *            the name of the mode
     * @return the mode, or null if the name does not match any mode
     */
    public static ScheduleMode fromName( String strName )
    {
        if ( strName == null )
        {
            return null;
        }

        for ( ScheduleMode mode : values( ) )
        {
            if ( mode.name( ).equals( strName ) )
            {
                return mode;
            }
        }

        return null;
    }
}
