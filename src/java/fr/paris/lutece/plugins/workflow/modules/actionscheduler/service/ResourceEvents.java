/*
 * Copyright (c) 2002-2026, City of Paris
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

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.workflowcore.service.event.ResourceDeletionStartedEvent;
import fr.paris.lutece.portal.business.event.ResourceEvent;
import fr.paris.lutece.portal.service.util.AppLogService;

/**
 * Reading of the resource events observed by the prerequisites.
 *
 * The observers run synchronously, inside the call that fired the event : after a workflow action, the core fires its
 * {@link ResourceEvent} once the transaction of the action is committed. A failure of the cleanup a prerequisite does
 * there must not turn a performed action into an error, so it is logged and the cleanup is left to the daemon.
 */
public final class ResourceEvents
{
    /**
     * What to do with the resource of an event
     */
    @FunctionalInterface
    public interface ResourceConsumer
    {
        /**
         * Handle a resource
         *
         * @param nIdResource
         *            the id of the resource
         * @param strResourceType
         *            the type of the resource
         */
        void accept( int nIdResource, String strResourceType );
    }

    /**
     * Private constructor : static methods only
     */
    private ResourceEvents( )
    {
    }

    /**
     * Handle the resource of a core resource event. An event whose id is not a number does not designate a workflow
     * resource, and is ignored.
     *
     * @param event
     *            the event
     * @param consumer
     *            what to do with the resource
     */
    public static void forEachResource( ResourceEvent event, ResourceConsumer consumer )
    {
        if ( event == null || !StringUtils.isNumeric( event.getIdResource( ) ) || StringUtils.isBlank( event.getTypeResource( ) ) )
        {
            return;
        }

        apply( Integer.parseInt( event.getIdResource( ) ), event.getTypeResource( ), consumer );
    }

    /**
     * Handle the resource of a deletion event of the workflow
     *
     * @param event
     *            the event
     * @param consumer
     *            what to do with the resource
     */
    public static void forEachResource( ResourceDeletionStartedEvent event, ResourceConsumer consumer )
    {
        if ( event == null || StringUtils.isBlank( event.getResourceType( ) ) )
        {
            return;
        }

        apply( event.getResourceId( ), event.getResourceType( ), consumer );
    }

    /**
     * Handle a resource, without letting a failure reach the caller that fired the event
     *
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @param consumer
     *            what to do with the resource
     */
    private static void apply( int nIdResource, String strResourceType, ResourceConsumer consumer )
    {
        try
        {
            consumer.accept( nIdResource, strResourceType );
        }
        catch( RuntimeException e )
        {
            AppLogService.error( "Action scheduler : the event of the resource {} of type {} could not be handled, the cleaner daemon will catch up",
                    nIdResource, strResourceType, e );
        }
    }
}
