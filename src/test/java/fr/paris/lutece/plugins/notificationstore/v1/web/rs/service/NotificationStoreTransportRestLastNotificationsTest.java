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
package fr.paris.lutece.plugins.notificationstore.v1.web.rs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.grubusiness.business.notification.Notification;
import fr.paris.lutece.plugins.notificationstore.v1.web.service.IHttpTransportProvider;

/**
 * Calls /notification/last on a running notification store through NotificationStoreTransportRest (skipped if unreachable). Options :
 * -Dnotificationstore.test.url=... (default local Docker) and -Dnotificationstore.test.customerId=... (a customer with at least 2 notifications)
 */
public class NotificationStoreTransportRestLastNotificationsTest
{
    private static final String URL = System.getProperty( "notificationstore.test.url", "http://127.0.0.1:8083/lutece/rest/notificationstore/v3/" );
    private static final String CUSTOMER_ID = System.getProperty( "notificationstore.test.customerId", "be72db3f-f276-43b9-a277-0e07b2a933d1" );

    /**
     * Limit, offset and notification type filter sent, most recent first, demand filled
     */
    @Test
    public void testGetLastNotifications( ) throws Exception
    {
        assumeTrue( isReachable( ), "Notification store not reachable at " + URL );

        // JDK transport : HttpAccessTransport needs a started Lutece context (AppPropertiesService)
        NotificationStoreTransportRest transport = new NotificationStoreTransportRest( new JdkGetTransport( ) );

        List<Notification> listNotifications = transport.getLastNotifications( CUSTOMER_ID, null, 3, null ).getNotifications( );

        assertTrue( listNotifications.size( ) >= 2, "customer " + CUSTOMER_ID + " needs at least 2 notifications" );
        assertTrue( listNotifications.size( ) <= 3 );
        for ( int i = 1; i < listNotifications.size( ); i++ )
        {
            assertTrue( listNotifications.get( i - 1 ).getDate( ) >= listNotifications.get( i ).getDate( ) );
        }
        assertNotNull( listNotifications.get( 0 ).getDemand( ).getId( ) );

        // offset : the second page starts with the second notification
        List<Notification> listSecondPage = transport.getLastNotifications( CUSTOMER_ID, null, 1, 1 ).getNotifications( );
        assertEquals( 1, listSecondPage.size( ) );
        // notification id is not serialized : compare date and demand
        assertEquals( listNotifications.get( 1 ).getDate( ), listSecondPage.get( 0 ).getDate( ) );
        assertEquals( listNotifications.get( 1 ).getDemand( ).getId( ), listSecondPage.get( 0 ).getDemand( ).getId( ) );

        // notification type filter : only MYDASHBOARD contents
        for ( Notification notification : transport.getLastNotifications( CUSTOMER_ID, "MYDASHBOARD", null, null ).getNotifications( ) )
        {
            assertNotNull( notification.getMyDashboardNotification( ) );
            assertNull( notification.getBackofficeNotification( ) );
        }
    }

    private static boolean isReachable( )
    {
        try
        {
            HttpURLConnection connection = (HttpURLConnection) new URL( URL ).openConnection( );
            connection.setConnectTimeout( 2000 );
            return connection.getResponseCode( ) > 0;
        }
        catch( Exception e )
        {
            return false;
        }
    }

    /**
     * Minimal GET-only transport
     */
    private static class JdkGetTransport implements IHttpTransportProvider
    {
        @Override
        public String doGet( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            String strQuery = mapParams.entrySet( ).stream( )
                    .map( e -> e.getKey( ) + "=" + URLEncoder.encode( e.getValue( ), StandardCharsets.UTF_8 ) ).collect( Collectors.joining( "&" ) );
            try
            {
                HttpURLConnection connection = (HttpURLConnection) new URL( strEndPointUrl + "?" + strQuery ).openConnection( );
                assertEquals( 200, connection.getResponseCode( ) );
                try ( InputStream in = connection.getInputStream( ) )
                {
                    return new String( in.readAllBytes( ), StandardCharsets.UTF_8 );
                }
            }
            catch( java.io.IOException e )
            {
                throw new IllegalStateException( e );
            }
        }

        @Override
        public String getApiEndPointUrl( )
        {
            return URL;
        }

        @Override
        public void setApiEndPointUrl( String strApiEndPointUrl )
        {
            throw new UnsupportedOperationException( );
        }

        @Override
        public String doPost( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            throw new UnsupportedOperationException( );
        }

        @Override
        public String doPostJson( String strEndPointUrl, String json, Map<String, String> mapHeadersRequest )
        {
            throw new UnsupportedOperationException( );
        }

        @Override
        public String doPut( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            throw new UnsupportedOperationException( );
        }

        @Override
        public String doPutJson( String strEndPointUrl, String json, Map<String, String> mapHeadersRequest )
        {
            throw new UnsupportedOperationException( );
        }

        @Override
        public String doDelete( String strEndPointUrl, Map<String, String> mapHeadersRequest )
        {
            throw new UnsupportedOperationException( );
        }
    }
}
