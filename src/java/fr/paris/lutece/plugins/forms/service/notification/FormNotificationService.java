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
package fr.paris.lutece.plugins.forms.service.notification;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import fr.paris.lutece.api.user.User;
import fr.paris.lutece.plugins.forms.business.Form;
import fr.paris.lutece.plugins.forms.business.FormHome;
import fr.paris.lutece.plugins.forms.service.FormsResourceIdService;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.rbac.RBACService;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import fr.paris.lutece.portal.service.workgroup.AdminWorkgroupService;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Finds the events of the forms reported in the notifications menu of the admin header: the forms that open or close by date within a period
 * around now, and the open forms that reach their response limit.
 * <p>
 * A form opens and closes by its dates without any action, so no event is stored: the notifications are computed from the dates on each call.
 * An event therefore stays listed during the whole period ({@value #PROPERTY_DAYS}, {@value #DEFAULT_DAYS} days by default).
 * </p>
 */
@ApplicationScoped
public class FormNotificationService
{
    /** The number of days before and after now within which an opening or a closing by date is reported */
    public static final String PROPERTY_DAYS = "forms.notification.availability.days";

    /** The percentage of the response limit from which an open form is reported as nearly full */
    public static final String PROPERTY_THRESHOLD = "forms.notification.responses.threshold";

    /** The default number of days */
    public static final int DEFAULT_DAYS = 7;

    /** The default percentage */
    public static final int DEFAULT_THRESHOLD = 90;

    private static final int PERCENT = 100;

    /**
     * Returns the events of the forms the user may modify: the forms of the workgroups of the user on which the user has the permission to
     * modify the parameters, where the dates and the response limit are set
     *
     * @param user
     *            the admin user
     * @return the events, the most urgent first, then the nearest in time first
     */
    public List<FormNotification> getNotifications( AdminUser user )
    {
        Instant now = Instant.now( );
        Duration period = Duration.ofDays( Math.max( 0, AppPropertiesService.getPropertyInt( PROPERTY_DAYS, DEFAULT_DAYS ) ) );
        int nThreshold = AppPropertiesService.getPropertyInt( PROPERTY_THRESHOLD, DEFAULT_THRESHOLD );
        List<FormNotification> listNotifications = new ArrayList<>( );

        for ( Form form : AdminWorkgroupService.getAuthorizedCollection( FormHome.getFormList( ), (User) user ) )
        {
            List<FormNotification> listDateEvents = findDateEvents( form, now, period );
            boolean bResponseLimit = form.getMaxNumberResponse( ) > 0 && isOpenAt( form, now );

            if ( ( !listDateEvents.isEmpty( ) || bResponseLimit )
                    && RBACService.isAuthorized( form, FormsResourceIdService.PERMISSION_MODIFY_PARAMS, (User) user ) )
            {
                listNotifications.addAll( listDateEvents );

                if ( bResponseLimit )
                {
                    findResponseLimitEvent( form, FormHome.getNumberOfResponseForms( form.getId( ) ), nThreshold ).ifPresent( listNotifications::add );
                }
            }
        }

        listNotifications.sort( getComparator( now ) );

        return listNotifications;
    }

    /**
     * Finds the openings and closings by date of a form within a period before and after a given time
     *
     * @param form
     *            the form
     * @param now
     *            the time of reference
     * @param period
     *            the period before and after the time of reference
     * @return the events, empty when no date of the form falls within the period
     */
    static List<FormNotification> findDateEvents( Form form, Instant now, Duration period )
    {
        List<FormNotification> listEvents = new ArrayList<>( );
        Timestamp dateStart = form.getAvailabilityStartDate( );
        Timestamp dateEnd = form.getAvailabilityEndDate( );
        Instant from = now.minus( period );
        Instant to = now.plus( period );

        if ( dateStart != null )
        {
            Instant start = dateStart.toInstant( );

            if ( start.isAfter( now ) && !start.isAfter( to ) )
            {
                listEvents.add( createDateEvent( form, FormNotificationType.OPENING, dateStart ) );
            }
            else
                if ( !start.isAfter( now ) && !start.isBefore( from ) && isOpenAt( form, now ) )
                {
                    listEvents.add( createDateEvent( form, FormNotificationType.OPENED, dateStart ) );
                }
        }

        if ( dateEnd != null )
        {
            Instant end = dateEnd.toInstant( );

            if ( end.isAfter( now ) && !end.isAfter( to ) && ( dateStart == null || dateStart.before( dateEnd ) ) )
            {
                listEvents.add( createDateEvent( form, FormNotificationType.CLOSING, dateEnd ) );
            }
            else
                if ( !end.isAfter( now ) && !end.isBefore( from ) )
                {
                    listEvents.add( createDateEvent( form, FormNotificationType.CLOSED, dateEnd ) );
                }
        }

        return listEvents;
    }

    /**
     * Finds the response limit event of an open form
     *
     * @param form
     *            the form, with a response limit
     * @param nResponseCount
     *            the number of responses of the form
     * @param nThreshold
     *            the percentage of the limit from which the form is nearly full
     * @return {@link FormNotificationType#FULL} when the limit is reached, {@link FormNotificationType#NEARLY_FULL} when the threshold is,
     *         empty otherwise
     */
    static Optional<FormNotification> findResponseLimitEvent( Form form, int nResponseCount, int nThreshold )
    {
        int nMax = form.getMaxNumberResponse( );
        FormNotificationType type = null;

        if ( nMax <= 0 )
        {
            return Optional.empty( );
        }

        if ( nResponseCount >= nMax )
        {
            type = FormNotificationType.FULL;
        }
        else
            if ( (long) nResponseCount * PERCENT >= (long) nMax * nThreshold )
            {
                type = FormNotificationType.NEARLY_FULL;
            }

        return Optional.ofNullable( type ).map( t -> new FormNotification( form.getId( ), form.getTitle( ), t, null, nResponseCount, nMax ) );
    }

    /**
     * Tells whether a form is open at a given time, with the rules of {@link Form#isActive()}: a form without any date is closed
     *
     * @param form
     *            the form
     * @param now
     *            the time
     * @return true if the form accepts responses at that time
     */
    static boolean isOpenAt( Form form, Instant now )
    {
        Timestamp dateStart = form.getAvailabilityStartDate( );
        Timestamp dateEnd = form.getAvailabilityEndDate( );
        boolean bEndAfterNow = dateEnd != null && dateEnd.toInstant( ).isAfter( now );

        if ( dateStart != null )
        {
            return dateStart.toInstant( ).isBefore( now ) && ( dateEnd == null || bEndAfterNow );
        }

        return bEndAfterNow;
    }

    /**
     * Creates a date event
     *
     * @param form
     *            the form
     * @param type
     *            the event
     * @param date
     *            the start or end date of the form
     * @return the event
     */
    private static FormNotification createDateEvent( Form form, FormNotificationType type, Timestamp date )
    {
        return new FormNotification( form.getId( ), form.getTitle( ), type, date, 0, 0 );
    }

    /**
     * Returns the display order of the events: by type, from the most urgent, then by distance in time from now
     *
     * @param now
     *            the time of reference
     * @return the comparator
     */
    private static Comparator<FormNotification> getComparator( Instant now )
    {
        return Comparator.comparing( FormNotification::getType )
                .thenComparingLong( n -> ( n.getDate( ) != null ) ? Math.abs( n.getDate( ).getTime( ) - now.toEpochMilli( ) ) : 0L );
    }
}
