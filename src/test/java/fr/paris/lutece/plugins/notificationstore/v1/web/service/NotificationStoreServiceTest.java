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
package fr.paris.lutece.plugins.notificationstore.v1.web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.grubusiness.business.demand.DemandCategory;
import fr.paris.lutece.plugins.grubusiness.business.demand.DemandType;
import fr.paris.lutece.plugins.grubusiness.business.demand.TemporaryStatus;
import fr.paris.lutece.plugins.grubusiness.service.notification.NotificationException;
import fr.paris.lutece.plugins.notificationstore.v1.web.rs.service.NotificationStoreMock;
import fr.paris.lutece.util.ReferenceList;

/**
 * NotificationStoreService with no active cache (the state of a cache disabled in the back office, its default): every
 * list comes from the transport, never an empty list because the cache stored nothing.
 */
public class NotificationStoreServiceTest
{
    private CountingTransport _transport;
    private NotificationStoreService _service;

    @BeforeEach
    public void setUp( )
    {
        _transport = new CountingTransport( );
        // No CDI container in a unit test: the cache is not created, which leaves the service without active cache
        _service = new NotificationStoreService( _transport )
        {
            @Override
            protected void initCache( String strCacheName, Class<String> k, Class<Object> v )
            {
                // no cache
            }
        };
    }

    @Test
    public void testCacheIsNotActive( )
    {
        assertFalse( _service.isCacheEnable( ) );
    }

    @Test
    public void testCategoriesComeFromTheTransport( ) throws NotificationException
    {
        List<DemandCategory> list = _service.getCategoriesList( );

        assertEquals( 1, list.size( ) );
        assertEquals( "CAT", list.get( 0 ).getCode( ) );
        assertEquals( "CAT", _service.getCategory( 3 ).getCode( ) );
        assertNull( _service.getCategory( 4 ) );
        assertEquals( 3, _transport._nCategoryCalls );
    }

    @Test
    public void testStatusComeFromTheTransport( ) throws NotificationException
    {
        List<TemporaryStatus> list = _service.getStatusList( );

        assertEquals( 1, list.size( ) );
        assertEquals( 5, _service.getStatus( 5 ).getId( ) );
        assertEquals( 2, _transport._nStatusCalls );
    }

    @Test
    public void testGenericStatusComeFromTheTransport( ) throws NotificationException
    {
        ReferenceList list = _service.getGenericStatusList( );

        assertEquals( 1, list.size( ) );
        assertEquals( "Confirmée", list.get( 0 ).getName( ) );
    }

    @Test
    public void testDemandTypesComeFromTheTransport( ) throws NotificationException
    {
        List<DemandType> list = _service.getDemandTypes( );

        assertEquals( 1, list.size( ) );
        assertEquals( "DT-7", _service.getDemandType( "DT-7" ).getIdDemandType( ) );
    }

    @Test
    public void testTransportFailureGivesAnEmptyList( )
    {
        _transport._bFail = true;

        assertTrue( _service.getCategoriesList( ).isEmpty( ) );
    }

    /**
     * A transport answering one item per list and counting the calls.
     */
    private static class CountingTransport extends NotificationStoreMock
    {
        private int _nCategoryCalls;
        private int _nStatusCalls;
        private boolean _bFail;

        private void failIfAsked( ) throws NotificationException
        {
            if ( _bFail )
            {
                throw new NotificationException( "unreachable" );
            }
        }

        @Override
        public List<DemandCategory> getCategoriesList( ) throws NotificationException
        {
            failIfAsked( );
            _nCategoryCalls++;
            DemandCategory category = new DemandCategory( );
            category.setId( 3 );
            category.setCode( "CAT" );
            List<DemandCategory> list = new ArrayList<>( );
            list.add( category );
            return list;
        }

        @Override
        public List<TemporaryStatus> getStatusList( ) throws NotificationException
        {
            failIfAsked( );
            _nStatusCalls++;
            TemporaryStatus status = new TemporaryStatus( );
            status.setId( 5 );
            List<TemporaryStatus> list = new ArrayList<>( );
            list.add( status );
            return list;
        }

        @Override
        public ReferenceList getGenericStatusList( ) throws NotificationException
        {
            failIfAsked( );
            ReferenceList list = new ReferenceList( );
            list.addItem( "CONFIRMED", "Confirmée" );
            return list;
        }

        @Override
        public List<DemandType> getDemandTypes( )
        {
            DemandType demandType = new DemandType( );
            demandType.setIdDemandType( "DT-7" );
            List<DemandType> list = new ArrayList<>( );
            list.add( demandType );
            return list;
        }
    }
}
