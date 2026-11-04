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

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;

/**
 * Arbitrates between the executions planned for one resource in one state, for the modes that count from a date held by
 * the resource.
 *
 * Several actions can lead back to the state they leave — two reminders before an appointment, one two hours before and
 * one one hour before — and each carries its own schedule prerequisite. Left alone, every prerequisite would plan its
 * own execution, and each would fire as soon as its date passed : the resource would receive both reminders at once, and
 * then again on every pass of the daemon, since returning to the same state replans what has just been performed.
 *
 * The arbitration keeps a single pending execution per resource and per state, the earliest of them, and refuses to plan
 * a date that is already behind. A reminder whose moment has passed is therefore skipped rather than sent late, and the
 * next one is planned only once the earlier one has been performed. An execution already triggered no longer takes part
 * in the arbitration : it neither covers nor is superseded by another one.
 *
 * This class holds no state and performs no database access.
 */
public final class ScheduleArbitration
{
    /**
     * Private constructor
     */
    private ScheduleArbitration( )
    {
    }

    /**
     * Whether an execution date is behind, and must therefore not be planned at all.
     *
     * This is what stops an action that returns to the state it leaves from firing on every pass of the daemon : once
     * its moment has passed, the execution is never planned again.
     *
     * @param executionDate
     *            the computed execution date
     * @param now
     *            the current moment
     * @return true if the date is behind and must be dropped
     */
    public static boolean isBehind( LocalDateTime executionDate, LocalDateTime now )
    {
        return executionDate.isBefore( now );
    }

    /**
     * The executions already planned that a new one supersedes : the ones due after it.
     *
     * Testing the prerequisites in an order that does not follow their dates must not decide which reminder wins, so a
     * later execution planned first gives way to an earlier one computed afterwards.
     *
     * @param executionDate
     *            the computed execution date
     * @param listPlanned
     *            the executions already planned for the resource in this state
     * @return the planned executions to drop, empty when none is superseded
     */
    public static List<PrerequisiteScheduleResource> getSupersededSchedules( LocalDateTime executionDate, List<PrerequisiteScheduleResource> listPlanned )
    {
        List<PrerequisiteScheduleResource> listSuperseded = new ArrayList<>( );

        if ( listPlanned == null )
        {
            return listSuperseded;
        }

        Timestamp executionTimestamp = Timestamp.valueOf( executionDate );

        for ( PrerequisiteScheduleResource schedule : listPlanned )
        {
            if ( !schedule.isTriggered( ) && schedule.getScheduleDate( ) != null && schedule.getScheduleDate( ).after( executionTimestamp ) )
            {
                listSuperseded.add( schedule );
            }
        }

        return listSuperseded;
    }

    /**
     * Whether an execution date is already covered by an earlier planned execution, and must therefore not be planned.
     *
     * The earlier execution governs : it fires first, and its own action returning to the state gives the later
     * prerequisite its turn on a following pass of the daemon.
     *
     * @param executionDate
     *            the computed execution date
     * @param listPlanned
     *            the executions already planned for the resource in this state
     * @return true if an earlier execution is already planned
     */
    public static boolean isCoveredByAnEarlierSchedule( LocalDateTime executionDate, List<PrerequisiteScheduleResource> listPlanned )
    {
        if ( listPlanned == null )
        {
            return false;
        }

        Timestamp executionTimestamp = Timestamp.valueOf( executionDate );

        for ( PrerequisiteScheduleResource schedule : listPlanned )
        {
            if ( !schedule.isTriggered( ) && schedule.getScheduleDate( ) != null && !schedule.getScheduleDate( ).after( executionTimestamp ) )
            {
                return true;
            }
        }

        return false;
    }
}
