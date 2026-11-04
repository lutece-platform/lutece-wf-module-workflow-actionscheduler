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

/**
 * Whether the execution of a scheduled action falls before or after the reference date read from the resource.
 */
public enum ScheduleDirection
{
    /** Execute the action the configured number of days before the reference date */
    BEFORE,

    /** Execute the action the configured number of days after the reference date */
    AFTER;

    /** i18n key prefix of the direction labels */
    public static final String I18N_KEY_PREFIX = "module.workflow.actionscheduler.direction.";

    /**
     * The i18n key of the label of this direction
     *
     * @return the i18n key
     */
    public String getTitleI18nKey( )
    {
        return I18N_KEY_PREFIX + name( );
    }

    /**
     * Find a direction by its name, without throwing on unknown or empty values
     *
     * @param strName
     *            the name of the direction
     * @return the direction, or null if the name does not match any direction
     */
    public static ScheduleDirection fromName( String strName )
    {
        if ( strName == null )
        {
            return null;
        }

        for ( ScheduleDirection direction : values( ) )
        {
            if ( direction.name( ).equals( strName ) )
            {
                return direction;
            }
        }

        return null;
    }
}
