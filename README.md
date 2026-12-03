## library-notificationstore
Client library to request  GRU user notifications and demands

# Usage 

# Configuration

The plugin that uses the library declares a CDI producer for `NotificationStoreService`: it creates the HTTP transport
(`HttpAccessTransport`, or `HttpApiManagerAccessTransport` with its access manager properties), wraps it in
`NotificationStoreTransportRest` and gives it to the service. The values are read from the plugin properties with
`@ConfigProperty`.

Example of configuration with direct access :

    @ApplicationScoped
    public class NotificationStoreServiceProducer
    {
        @Produces
        @ApplicationScoped
        @Named( "myplugin.notificationStoreService" )
        public NotificationStoreService produce( @ConfigProperty( name = "myplugin.notificationStore.ApiEndPointUrl" ) String strApiEndPointUrl )
        {
            final HttpAccessTransport httpTransport = new HttpAccessTransport( );
            httpTransport.setApiEndPointUrl( strApiEndPointUrl );
            return new NotificationStoreService( new NotificationStoreTransportRest( httpTransport ) );
        }
    }

Example with API Manager config :

    @Produces
    @ApplicationScoped
    @Named( "myplugin.notificationStoreService" )
    public NotificationStoreService produce( @ConfigProperty( name = "myplugin.notificationStore.ApiEndPointUrl" ) String strApiEndPointUrl,
            @ConfigProperty( name = "myplugin.notificationStore.AccessManagerEndPointUrl" ) String strAccessManagerEndPointUrl,
            @ConfigProperty( name = "myplugin.notificationStore.AccessManagerCredentials" ) String strAccessManagerCredentials )
    {
        final HttpApiManagerAccessTransport httpTransport = new HttpApiManagerAccessTransport( );
        httpTransport.setApiEndPointUrl( strApiEndPointUrl );
        httpTransport.setAccessManagerEndPointUrl( strAccessManagerEndPointUrl );
        httpTransport.setAccessManagerCredentials( strAccessManagerCredentials );
        return new NotificationStoreService( new NotificationStoreTransportRest( httpTransport ) );
    }

Example for Mock configuration :

    @Produces
    @ApplicationScoped
    @Named( "myplugin.notificationStoreService" )
    public NotificationStoreService produce( )
    {
        return new NotificationStoreService( new NotificationStoreMock( ) );
    }

The service is then injected where it is needed:

    @Inject
    @Named( "myplugin.notificationStoreService" )
    private NotificationStoreService _notificationStoreService;

The service keeps the categories, demand types and status lists in the cache `NotificationStoreCacheService`, created
when the service is built with its transport provider (or when `setTransportProvider` is called): the service must be
built once the application is started (an `@ApplicationScoped` producer is). The cache is enabled or disabled in the
back office like any other cache, and starts disabled: while it is disabled, every list is read from the
notification store on each call.
