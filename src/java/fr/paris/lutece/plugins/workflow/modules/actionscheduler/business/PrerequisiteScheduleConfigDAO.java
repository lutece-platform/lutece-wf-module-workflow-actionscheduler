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

import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfig;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfigDAO;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.util.sql.DAOUtil;

/**
 * DAO of the configuration of the schedule prerequisite
 */
public class PrerequisiteScheduleConfigDAO implements IPrerequisiteConfigDAO
{
    /**
     * The name of the bean of this DAO
     */
    public static final String BEAN_NAME = "workflow-actionscheduler.prerequisiteScheduleConfigDAO";

    private static final String SQL_QUERY_INSERT = "INSERT INTO workflow_prerequisite_schedule_cf ( id_prerequisite, schedule_mode, delay_days, delay_hours, delay_minutes, execution_time, fixed_date, cycle_days, provider, date_marker, time_marker, date_pattern, time_pattern, direction, refresh_on_evaluation ) VALUES ( ?,?,?,?,?,?,?,?,?,?,?,?,?,?,? )";
    private static final String SQL_QUERY_UPDATE = "UPDATE workflow_prerequisite_schedule_cf SET schedule_mode = ?, delay_days = ?, delay_hours = ?, delay_minutes = ?, execution_time = ?, fixed_date = ?, cycle_days = ?, provider = ?, date_marker = ?, time_marker = ?, date_pattern = ?, time_pattern = ?, direction = ?, refresh_on_evaluation = ? WHERE id_prerequisite = ?";
    private static final String SQL_QUERY_DELETE = "DELETE FROM workflow_prerequisite_schedule_cf WHERE id_prerequisite = ?";
    private static final String SQL_QUERY_SELECT = "SELECT id_prerequisite, schedule_mode, delay_days, delay_hours, delay_minutes, execution_time, fixed_date, cycle_days, provider, date_marker, time_marker, date_pattern, time_pattern, direction, refresh_on_evaluation FROM workflow_prerequisite_schedule_cf WHERE id_prerequisite = ?";

    /**
     * {@inheritDoc}
     */
    @Override
    public void createConfig( IPrerequisiteConfig config )
    {
        PrerequisiteScheduleConfig scheduleConfig = (PrerequisiteScheduleConfig) config;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, WorkflowUtils.getPlugin( ) ) )
        {
            int nIndex = 1;
            daoUtil.setInt( nIndex++, scheduleConfig.getIdPrerequisite( ) );
            nIndex = setConfigValues( daoUtil, scheduleConfig, nIndex );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateConfig( IPrerequisiteConfig config )
    {
        PrerequisiteScheduleConfig scheduleConfig = (PrerequisiteScheduleConfig) config;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_UPDATE, WorkflowUtils.getPlugin( ) ) )
        {
            int nIndex = setConfigValues( daoUtil, scheduleConfig, 1 );
            daoUtil.setInt( nIndex, scheduleConfig.getIdPrerequisite( ) );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeConfig( int nIdPrerequisite )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public IPrerequisiteConfig findByPrimaryKey( int nIdPrerequisite )
    {
        PrerequisiteScheduleConfig config = null;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT, WorkflowUtils.getPlugin( ) ) )
        {
            daoUtil.setInt( 1, nIdPrerequisite );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                int nIndex = 1;
                config = new PrerequisiteScheduleConfig( );
                config.setIdPrerequisite( daoUtil.getInt( nIndex++ ) );
                config.setScheduleMode( daoUtil.getString( nIndex++ ) );
                config.setDelayDays( daoUtil.getInt( nIndex++ ) );
                config.setDelayHours( daoUtil.getInt( nIndex++ ) );
                config.setDelayMinutes( daoUtil.getInt( nIndex++ ) );
                config.setExecutionTime( daoUtil.getString( nIndex++ ) );
                config.setFixedDate( daoUtil.getString( nIndex++ ) );
                config.setCycleDays( daoUtil.getInt( nIndex++ ) );
                config.setProvider( daoUtil.getString( nIndex++ ) );
                config.setDateMarker( daoUtil.getString( nIndex++ ) );
                config.setTimeMarker( daoUtil.getString( nIndex++ ) );
                config.setDatePattern( daoUtil.getString( nIndex++ ) );
                config.setTimePattern( daoUtil.getString( nIndex++ ) );
                config.setDirection( daoUtil.getString( nIndex++ ) );
                config.setRefreshOnEvaluation( daoUtil.getBoolean( nIndex ) );
            }
        }

        return config;
    }

    /**
     * Fill the statement with the values of the configuration, but its id
     *
     * @param daoUtil
     *            the statement
     * @param config
     *            the configuration
     * @param nStartIndex
     *            the index of the first value to set
     * @return the index following the last value set
     */
    private int setConfigValues( DAOUtil daoUtil, PrerequisiteScheduleConfig config, int nStartIndex )
    {
        int nIndex = nStartIndex;
        daoUtil.setString( nIndex++, config.getScheduleMode( ) );
        daoUtil.setInt( nIndex++, config.getDelayDays( ) );
        daoUtil.setInt( nIndex++, config.getDelayHours( ) );
        daoUtil.setInt( nIndex++, config.getDelayMinutes( ) );
        daoUtil.setString( nIndex++, config.getExecutionTime( ) );
        daoUtil.setString( nIndex++, config.getFixedDate( ) );
        daoUtil.setInt( nIndex++, config.getCycleDays( ) );
        daoUtil.setString( nIndex++, config.getProvider( ) );
        daoUtil.setString( nIndex++, config.getDateMarker( ) );
        daoUtil.setString( nIndex++, config.getTimeMarker( ) );
        daoUtil.setString( nIndex++, config.getDatePattern( ) );
        daoUtil.setString( nIndex++, config.getTimePattern( ) );
        daoUtil.setString( nIndex++, config.getDirection( ) );
        daoUtil.setBoolean( nIndex++, config.isRefreshOnEvaluation( ) );

        return nIndex;
    }
}
