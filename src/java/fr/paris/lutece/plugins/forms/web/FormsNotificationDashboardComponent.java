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
package fr.paris.lutece.plugins.forms.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import fr.paris.lutece.plugins.forms.service.notification.FormNotification;
import fr.paris.lutece.plugins.forms.service.notification.FormNotificationService;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.dashboard.DashboardComponent;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.http.HttpServletRequest;

/**
 * The forms entry of the notifications menu of the admin header: the forms that open or close by date around now, and the open forms that
 * reach their response limit. Nothing is shown when there is none.
 * <p>
 * The core creates the dashboard components by reflection, so the service is looked up and not injected.
 * </p>
 */
public class FormsNotificationDashboardComponent extends DashboardComponent
{
    private static final int MAX_NOTIFICATIONS = 8;

    private static final String TEMPLATE_DASHBOARD = "/admin/plugins/forms/dashboard/forms_notification_dashboard.html";

    private static final String MARK_NOTIFICATION_LIST = "notification_list";
    private static final String MARK_NB_NOTIFICATIONS = "nb_notifications";
    private static final String MARK_NB_HIDDEN = "nb_hidden";
    private static final String MARK_LABEL = "label";

    private static final String KEY_ID_FORM = "id_form";
    private static final String KEY_TITLE = "title";
    private static final String KEY_TYPE = "type";
    private static final String KEY_RESPONSE_LIMIT = "response_limit";
    private static final String KEY_DATE = "date";
    private static final String KEY_RESPONSE_COUNT = "response_count";
    private static final String KEY_MAX_RESPONSE_COUNT = "max_response_count";

    private static final String MESSAGE_LABEL_ONE = "forms.formsNotification.labelOne";
    private static final String MESSAGE_LABEL_MANY = "forms.formsNotification.labelMany";

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDashboardData( AdminUser user, HttpServletRequest request )
    {
        List<FormNotification> listNotifications = CDI.current( ).select( FormNotificationService.class ).get( ).getNotifications( user );

        if ( listNotifications.isEmpty( ) )
        {
            return StringUtils.EMPTY;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofLocalizedDateTime( FormatStyle.SHORT ).withLocale( user.getLocale( ) )
                .withZone( ZoneId.systemDefault( ) );
        List<Map<String, Object>> listItems = new ArrayList<>( );

        for ( FormNotification notification : listNotifications.subList( 0, Math.min( MAX_NOTIFICATIONS, listNotifications.size( ) ) ) )
        {
            Map<String, Object> mapItem = new LinkedHashMap<>( );
            mapItem.put( KEY_ID_FORM, notification.getIdForm( ) );
            mapItem.put( KEY_TITLE, StringUtils.defaultString( notification.getTitle( ) ) );
            mapItem.put( KEY_TYPE, notification.getType( ).name( ) );
            mapItem.put( KEY_RESPONSE_LIMIT, notification.getType( ).isResponseLimit( ) );
            mapItem.put( KEY_DATE, ( notification.getDate( ) != null ) ? formatter.format( notification.getDate( ).toInstant( ) ) : StringUtils.EMPTY );
            mapItem.put( KEY_RESPONSE_COUNT, notification.getResponseCount( ) );
            mapItem.put( KEY_MAX_RESPONSE_COUNT, notification.getMaxResponseCount( ) );
            listItems.add( mapItem );
        }

        int nCount = listNotifications.size( );
        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_NOTIFICATION_LIST, listItems );
        model.put( MARK_NB_NOTIFICATIONS, nCount );
        model.put( MARK_NB_HIDDEN, nCount - listItems.size( ) );
        model.put( MARK_LABEL, I18nService.getLocalizedString( ( nCount == 1 ) ? MESSAGE_LABEL_ONE : MESSAGE_LABEL_MANY, new Object [ ] {
                nCount
        }, user.getLocale( ) ) );

        return AppTemplateService.getTemplate( TEMPLATE_DASHBOARD, user.getLocale( ), model ).getHtml( );
    }
}
