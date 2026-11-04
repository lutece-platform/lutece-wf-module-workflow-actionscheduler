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

import fr.paris.lutece.plugins.workflow.modules.actionscheduler.business.PrerequisiteScheduleResource;
import fr.paris.lutece.portal.service.cache.AbstractCacheableService;

/**
 * Cache of the planned executions of the schedule prerequisite. The prerequisite is evaluated for every resource of
 * the states before the action on each pass of the automatic action daemon : the cache spares a query per resource
 * and per pass.
 *
 * The cache is initialized by the init-method declared in the Spring context of the plugin.
 */
public class PrerequisiteScheduleResourceCacheService extends AbstractCacheableService
{
    /**
     * The name of the bean of this service
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleResourceCacheService";

    private static final String SERVICE_NAME = "PrerequisiteScheduleResourceCacheService";
    private static final String SEPARATOR = "_";

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName( )
    {
        return SERVICE_NAME;
    }

    /**
     * Get a planned execution from the cache
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the planned execution, or null if it is not cached
     */
    public PrerequisiteScheduleResource get( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        return (PrerequisiteScheduleResource) getFromCache( getCacheKey( nIdPrerequisite, nIdResource, strResourceType ) );
    }

    /**
     * Put a planned execution in the cache
     *
     * @param resource
     *            the planned execution
     */
    public void put( PrerequisiteScheduleResource resource )
    {
        putInCache( getCacheKey( resource ), resource );
    }

    /**
     * Remove a planned execution from the cache
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     */
    public void remove( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        removeKey( getCacheKey( nIdPrerequisite, nIdResource, strResourceType ) );
    }

    /**
     * Build the cache key of a planned execution
     *
     * @param nIdPrerequisite
     *            the id of the prerequisite
     * @param nIdResource
     *            the id of the resource
     * @param strResourceType
     *            the type of the resource
     * @return the cache key
     */
    private String getCacheKey( int nIdPrerequisite, int nIdResource, String strResourceType )
    {
        return new StringBuilder( ).append( nIdPrerequisite ).append( SEPARATOR ).append( nIdResource ).append( SEPARATOR ).append( strResourceType )
                .toString( );
    }

    /**
     * Build the cache key of a planned execution
     *
     * @param resource
     *            the planned execution
     * @return the cache key
     */
    private String getCacheKey( PrerequisiteScheduleResource resource )
    {
        return getCacheKey( resource.getIdPrerequisite( ), resource.getIdResource( ), resource.getResourceType( ) );
    }
}
