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

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * An event of a form reported in the notifications menu of the admin header: its opening or closing by date, or its response limit
 */
public class FormNotification implements Serializable
{
    private static final long serialVersionUID = 1L;

    private final int _nIdForm;
    private final String _strTitle;
    private final FormNotificationType _type;
    private final Timestamp _date;
    private final int _nResponseCount;
    private final int _nMaxResponseCount;

    /**
     * Creates a notification
     *
     * @param nIdForm
     *            the id of the form
     * @param strTitle
     *            the title of the form
     * @param type
     *            the event
     * @param date
     *            the start or end date of the form for a date event, null for a response limit event
     * @param nResponseCount
     *            the number of responses of the form, 0 for a date event
     * @param nMaxResponseCount
     *            the response limit of the form, 0 for a date event
     */
    public FormNotification( int nIdForm, String strTitle, FormNotificationType type, Timestamp date, int nResponseCount, int nMaxResponseCount )
    {
        _nIdForm = nIdForm;
        _strTitle = strTitle;
        _type = type;
        _date = ( date != null ) ? new Timestamp( date.getTime( ) ) : null;
        _nResponseCount = nResponseCount;
        _nMaxResponseCount = nMaxResponseCount;
    }

    /**
     * Returns the id of the form
     *
     * @return the id of the form
     */
    public int getIdForm( )
    {
        return _nIdForm;
    }

    /**
     * Returns the title of the form
     *
     * @return the title of the form
     */
    public String getTitle( )
    {
        return _strTitle;
    }

    /**
     * Returns the event
     *
     * @return the event
     */
    public FormNotificationType getType( )
    {
        return _type;
    }

    /**
     * Returns the start or end date of the form the event is about
     *
     * @return the date, null for a response limit event
     */
    public Timestamp getDate( )
    {
        return ( _date != null ) ? new Timestamp( _date.getTime( ) ) : null;
    }

    /**
     * Returns the number of responses of the form
     *
     * @return the number of responses, 0 for a date event
     */
    public int getResponseCount( )
    {
        return _nResponseCount;
    }

    /**
     * Returns the response limit of the form
     *
     * @return the response limit, 0 for a date event
     */
    public int getMaxResponseCount( )
    {
        return _nMaxResponseCount;
    }
}
