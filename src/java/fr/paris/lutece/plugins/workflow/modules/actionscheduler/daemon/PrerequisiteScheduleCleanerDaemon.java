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
package fr.paris.lutece.plugins.workflow.modules.actionscheduler.daemon;

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.service.PrerequisiteScheduleResourceService;
import fr.paris.lutece.portal.service.daemon.Daemon;
import fr.paris.lutece.portal.service.spring.SpringContextService;

/**
 * Removes the planned executions of the schedule prerequisite that have become obsolete : the resource has left the
 * state the execution was planned in, or the workflow.
 *
 * The listener of the resources drops them as soon as an action is performed, but a state can also be changed without
 * performing an action, by a task or another plugin updating the resource directly. Left behind, a triggered execution
 * would keep blocking its action if the resource came back to the state.
 */
public class PrerequisiteScheduleCleanerDaemon extends Daemon
{
    private PrerequisiteScheduleResourceService _scheduleResourceService = SpringContextService.getBean( PrerequisiteScheduleResourceService.BEAN_NAME );

    /**
     * {@inheritDoc}
     */
    @Override
    public void run( )
    {
        _scheduleResourceService.removeObsoleteSchedules( );
        setLastRunLogs( "Obsolete planned executions of the schedule prerequisite removed" );
    }
}
