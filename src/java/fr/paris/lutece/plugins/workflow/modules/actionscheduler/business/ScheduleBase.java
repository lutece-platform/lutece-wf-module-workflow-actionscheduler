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
import java.util.Arrays;
import java.util.List;

/**
 * What the execution date of a scheduled action is computed from.
 *
 * A base groups the modes that answer the same question, so that the configuration form can ask what the delay counts
 * from before asking how. It is derived from the mode and never stored : the mode remains the single persisted choice.
 */
public enum ScheduleBase
{
    /** Count from the moment the resource entered the state the action leaves */
    STATE_ARRIVAL( ScheduleMode.DELAY, ScheduleMode.DELAY_AT_TIME ),

    /** Count from a date held by the resource itself */
    RESOURCE_DATE( ScheduleMode.PROVIDER_DATE, ScheduleMode.PROVIDER_DATE_AT_TIME ),

    /** Execute at an absolute date, the same for every resource */
    FIXED( ScheduleMode.FIXED_DATE );

    /** i18n key prefix of the base labels */
    public static final String I18N_KEY_PREFIX = "module.workflow.actionscheduler.base.";

    private final List<ScheduleMode> _listModes;

    /**
     * Constructor
     *
     * @param modes
     *            the modes that compute from this base
     */
    ScheduleBase( ScheduleMode... modes )
    {
        _listModes = Arrays.asList( modes );
    }

    /**
     * The modes that compute from this base, restricted to the ones that can be selected
     *
     * @return the list of modes
     */
    public List<ScheduleMode> getModes( )
    {
        List<ScheduleMode> listModes = new ArrayList<>( );

        for ( ScheduleMode mode : _listModes )
        {
            if ( mode.isImplemented( ) )
            {
                listModes.add( mode );
            }
        }

        return listModes;
    }

    /**
     * The i18n key of the label of this base
     *
     * @return the i18n key
     */
    public String getTitleI18nKey( )
    {
        return I18N_KEY_PREFIX + name( );
    }

    /**
     * The base a mode computes from
     *
     * @param mode
     *            the mode, possibly null when it is not set yet
     * @return the base of the mode, and the first base when the mode is null or belongs to none
     */
    public static ScheduleBase fromMode( ScheduleMode mode )
    {
        if ( mode != null )
        {
            for ( ScheduleBase base : values( ) )
            {
                if ( base._listModes.contains( mode ) )
                {
                    return base;
                }
            }
        }

        return values( ) [0];
    }
}
