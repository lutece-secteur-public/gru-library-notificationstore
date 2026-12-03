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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

import fr.paris.lutece.plugins.grubusiness.business.demand.DemandCategory;
import fr.paris.lutece.plugins.grubusiness.business.demand.DemandType;
import fr.paris.lutece.plugins.grubusiness.business.web.rs.DemandResult;
import fr.paris.lutece.plugins.grubusiness.service.notification.NotificationException;
import fr.paris.lutece.plugins.notificationstore.v1.web.service.IHttpTransportProvider;
import fr.paris.lutece.plugins.notificationstore.web.utils.NotificationStoreUtils;

/**
 * Tests of NotificationStoreTransportRest against a recording HTTP transport: the URL and the parameters each call
 * builds, and the reading of the JSON the notification store answers.
 */
public class NotificationStoreTransportRestTest
{
    private static final String END_POINT = "http://localhost/notificationstore/api/v1/";

    private RecordingTransport _transport;
    private NotificationStoreTransportRest _rest;

    @BeforeEach
    public void setUp( )
    {
        _transport = new RecordingTransport( );
        _transport.setApiEndPointUrl( END_POINT );
        _rest = new NotificationStoreTransportRest( _transport );
    }

    @Test
    public void testGetListDemandSendsOnlyTheGivenParameters( ) throws NotificationException
    {
        _transport._strResponse = "{}";

        DemandResult result = _rest.getListDemand( "cuid-1", "42", null, "", "MYDASHBOARD", null );

        assertEquals( "GET " + END_POINT + "demand/list", _transport._strCall );
        assertEquals( 3, _transport._mapParams.size( ) );
        assertEquals( "cuid-1", _transport._mapParams.get( "customerId" ) );
        assertEquals( "42", _transport._mapParams.get( "idDemandType" ) );
        assertEquals( "MYDASHBOARD", _transport._mapParams.get( "notificationType" ) );
        assertTrue( result.getListDemandDisplay( ).isEmpty( ) );
    }

    @Test
    public void testGetListOfDemandByStatusUsesTheListParameters( ) throws NotificationException
    {
        _transport._strResponse = "{}";

        _rest.getListOfDemandByStatus( "cuid-1", "1,2", "42,43", "0", "10", null, "CAT" );

        assertEquals( "GET " + END_POINT + "demand/status", _transport._strCall );
        assertEquals( "1,2", _transport._mapParams.get( "listStatus" ) );
        assertEquals( "42,43", _transport._mapParams.get( "listIdsDemandType" ) );
        assertEquals( "0", _transport._mapParams.get( "index" ) );
        assertEquals( "10", _transport._mapParams.get( "limitResult" ) );
        assertEquals( "CAT", _transport._mapParams.get( "categoryCode" ) );
        assertFalse( _transport._mapParams.containsKey( "notificationType" ) );
    }

    @Test
    public void testGetDemandTypesReadsTheResultNode( ) throws NotificationException
    {
        _transport._strResponse = "{\"result\":[{\"id\":7,\"id_demand_type\":\"DT-7\",\"label\":\"Type 7\","
                + "\"meta_data\":{\"PUSH\":\"disable\",\"DEFAULT_SUBJECT\":\"Sujet\"}}]}";

        List<DemandType> list = _rest.getDemandTypes( );

        assertEquals( "GET " + END_POINT + "demandType/", _transport._strCall );
        assertEquals( 1, list.size( ) );
        DemandType demandType = list.get( 0 );
        assertEquals( 7, demandType.getId( ) );
        assertEquals( "DT-7", demandType.getIdDemandType( ) );
        assertEquals( "Type 7", demandType.getLabel( ) );
        assertTrue( demandType.isPushDisabled( ) );
        assertEquals( "Sujet", demandType.getDefaultSubject( ) );
    }

    @Test
    public void testCreateDemandTypePostsItsJson( ) throws Exception
    {
        _transport._strResponse = "{\"result\":{\"id\":8,\"id_demand_type\":\"DT-8\"}}";
        DemandType demandType = new DemandType( );
        demandType.setIdDemandType( "DT-8" );
        demandType.setLabel( "Type 8" );

        DemandType created = _rest.createDemandType( demandType );

        assertEquals( "POST_JSON " + END_POINT + "demandType/", _transport._strCall );
        assertEquals( "application/json", _transport._mapHeaders.get( "Content-Type" ) );
        JsonNode sent = NotificationStoreUtils.getMapper( ).readTree( _transport._strJson );
        assertEquals( "DT-8", sent.get( "id_demand_type" ).asText( ) );
        assertEquals( "Type 8", sent.get( "label" ).asText( ) );
        assertEquals( 8, created.getId( ) );
    }

    @Test
    public void testCreateDemandTypeRefusesNull( )
    {
        assertThrows( NotificationException.class, ( ) -> _rest.createDemandType( null ) );
        assertEquals( null, _transport._strCall );
    }

    @Test
    public void testCreateCategoryPostsAForm( ) throws NotificationException
    {
        _transport._strResponse = "{\"result\":{\"id\":3,\"code\":\"CAT\",\"label\":\"Catégorie\"}}";
        DemandCategory category = new DemandCategory( );
        category.setCode( "CAT" );
        category.setLabel( "Catégorie" );

        DemandCategory created = _rest.createCategory( category );

        assertEquals( "POST " + END_POINT + "category/", _transport._strCall );
        assertEquals( "application/x-www-form-urlencoded", _transport._mapHeaders.get( "Content-Type" ) );
        assertEquals( "CAT", _transport._mapParams.get( "code" ) );
        assertEquals( "Catégorie", _transport._mapParams.get( "label" ) );
        assertEquals( "false", _transport._mapParams.get( "isDefault" ) );
        assertEquals( 3, created.getId( ) );
        assertEquals( "Catégorie", created.getLabel( ) );
    }

    @Test
    public void testReassignNotificationsPutsBothCustomerIds( ) throws Exception
    {
        _rest.reassignNotifications( "old-cuid", "new-cuid" );

        assertEquals( "PUT_JSON " + END_POINT + "notification/reassign", _transport._strCall );
        JsonNode sent = NotificationStoreUtils.getMapper( ).readTree( _transport._strJson );
        assertTrue( _transport._strJson.contains( "old-cuid" ) );
        assertTrue( _transport._strJson.contains( "new-cuid" ) );
        assertEquals( 2, sent.size( ) );
    }

    @Test
    public void testTransportFailureBecomesNotificationException( )
    {
        _transport._failure = new IllegalStateException( "connection refused" );

        NotificationException e = assertThrows( NotificationException.class, ( ) -> _rest.getCategoriesList( ) );
        assertEquals( "connection refused", e.getMessage( ) );
    }

    /**
     * An HTTP transport that records the last call and answers a fixed body.
     */
    private static class RecordingTransport implements IHttpTransportProvider
    {
        private String _strEndPoint;
        private String _strResponse;
        private RuntimeException _failure;
        private String _strCall;
        private String _strJson;
        private Map<String, String> _mapParams = new HashMap<>( );
        private Map<String, String> _mapHeaders = new HashMap<>( );

        private String record( String strCall, String strUrl, Map<String, String> mapParams, String strJson, Map<String, String> mapHeaders )
        {
            if ( _failure != null )
            {
                throw _failure;
            }
            _strCall = strCall + " " + strUrl;
            _mapParams = mapParams != null ? mapParams : new HashMap<>( );
            _strJson = strJson;
            _mapHeaders = mapHeaders;
            return _strResponse;
        }

        @Override
        public String doGet( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            return record( "GET", strEndPointUrl, mapParams, null, mapHeadersRequest );
        }

        @Override
        public String doPost( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            return record( "POST", strEndPointUrl, mapParams, null, mapHeadersRequest );
        }

        @Override
        public String doPostJson( String strEndPointUrl, String json, Map<String, String> mapHeadersRequest )
        {
            return record( "POST_JSON", strEndPointUrl, null, json, mapHeadersRequest );
        }

        @Override
        public String doPut( String strEndPointUrl, Map<String, String> mapParams, Map<String, String> mapHeadersRequest )
        {
            return record( "PUT", strEndPointUrl, mapParams, null, mapHeadersRequest );
        }

        @Override
        public String doPutJson( String strEndPointUrl, String json, Map<String, String> mapHeadersRequest )
        {
            return record( "PUT_JSON", strEndPointUrl, null, json, mapHeadersRequest );
        }

        @Override
        public String doDelete( String strEndPointUrl, Map<String, String> mapHeadersRequest )
        {
            return record( "DELETE", strEndPointUrl, null, null, mapHeadersRequest );
        }

        @Override
        public void setApiEndPointUrl( String strApiEndPointUrl )
        {
            _strEndPoint = strApiEndPointUrl;
        }

        @Override
        public String getApiEndPointUrl( )
        {
            return _strEndPoint;
        }
    }
}
