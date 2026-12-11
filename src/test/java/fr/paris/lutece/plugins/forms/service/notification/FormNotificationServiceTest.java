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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.forms.business.Form;

/**
 * The events of a form reported in the notifications menu: openings and closings by date within the period around now, and the response limit
 */
public class FormNotificationServiceTest
{
    private static final Instant NOW = Instant.parse( "2026-12-10T12:00:00Z" );
    private static final Duration PERIOD = Duration.ofDays( 7 );

    /**
     * Creates a form with the given dates, in days from now, null for no date
     *
     * @param nStartDays
     *            the start date in days from now, or null
     * @param nEndDays
     *            the end date in days from now, or null
     * @return the form
     */
    private static Form createForm( Integer nStartDays, Integer nEndDays )
    {
        Form form = new Form( );
        form.setId( 1 );
        form.setTitle( "Form" );
        form.setAvailabilityStartDate( ( nStartDays != null ) ? Timestamp.from( NOW.plus( Duration.ofDays( nStartDays ) ) ) : null );
        form.setAvailabilityEndDate( ( nEndDays != null ) ? Timestamp.from( NOW.plus( Duration.ofDays( nEndDays ) ) ) : null );

        return form;
    }

    /**
     * Returns the types of the date events of a form
     *
     * @param form
     *            the form
     * @return the types
     */
    private static List<FormNotificationType> getDateEventTypes( Form form )
    {
        return FormNotificationService.findDateEvents( form, NOW, PERIOD ).stream( ).map( FormNotification::getType ).collect( Collectors.toList( ) );
    }

    /**
     * A form that opened three days ago and closes in three days is reported twice: opened and closing
     */
    @Test
    public void testOpenedAndClosing( )
    {
        assertEquals( List.of( FormNotificationType.OPENED, FormNotificationType.CLOSING ), getDateEventTypes( createForm( -3, 3 ) ) );
    }

    /**
     * A form that opens in two days is reported as opening, and its end date beyond the period is not reported
     */
    @Test
    public void testOpening( )
    {
        assertEquals( List.of( FormNotificationType.OPENING ), getDateEventTypes( createForm( 2, 30 ) ) );
    }

    /**
     * A form that closed yesterday is reported as closed, and not as opened even though its start date is within the period
     */
    @Test
    public void testClosed( )
    {
        assertEquals( List.of( FormNotificationType.CLOSED ), getDateEventTypes( createForm( -5, -1 ) ) );
    }

    /**
     * Dates outside the period, or no date at all, give no event
     */
    @Test
    public void testNothingOutsideThePeriod( )
    {
        assertTrue( getDateEventTypes( createForm( -30, 30 ) ).isEmpty( ) );
        assertTrue( getDateEventTypes( createForm( null, null ) ).isEmpty( ) );
        assertTrue( getDateEventTypes( createForm( 10, null ) ).isEmpty( ) );
    }

    /**
     * A form whose end date is before its start date is never open: its end date is not reported as a closing
     */
    @Test
    public void testEndBeforeStartIsNotAClosing( )
    {
        assertEquals( List.of( FormNotificationType.OPENING ), getDateEventTypes( createForm( 5, 3 ) ) );
    }

    /**
     * The open state follows Form.isActive: a start date in the past and no end date is open, no date at all is closed
     */
    @Test
    public void testIsOpenAt( )
    {
        assertTrue( FormNotificationService.isOpenAt( createForm( -1, null ), NOW ) );
        assertTrue( FormNotificationService.isOpenAt( createForm( null, 1 ), NOW ) );
        assertFalse( FormNotificationService.isOpenAt( createForm( null, null ), NOW ) );
        assertFalse( FormNotificationService.isOpenAt( createForm( 1, null ), NOW ) );
        assertFalse( FormNotificationService.isOpenAt( createForm( -2, -1 ), NOW ) );
    }

    /**
     * The response limit: full at the limit, nearly full from the threshold, nothing below it or without a limit
     */
    @Test
    public void testResponseLimit( )
    {
        Form form = createForm( -1, null );
        form.setMaxNumberResponse( 100 );

        assertEquals( FormNotificationType.FULL, FormNotificationService.findResponseLimitEvent( form, 100, 90 ).get( ).getType( ) );
        assertEquals( FormNotificationType.NEARLY_FULL, FormNotificationService.findResponseLimitEvent( form, 90, 90 ).get( ).getType( ) );
        assertTrue( FormNotificationService.findResponseLimitEvent( form, 89, 90 ).isEmpty( ) );

        form.setMaxNumberResponse( 0 );
        assertTrue( FormNotificationService.findResponseLimitEvent( form, 1000, 90 ).isEmpty( ) );
    }
}
