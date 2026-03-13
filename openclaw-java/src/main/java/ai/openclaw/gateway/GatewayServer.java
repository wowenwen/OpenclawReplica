package ai.openclaw.gateway;

/**
 * Gateway Server interface.
 * 
 * The Gateway is the central hub of OpenClaw that handles all incoming
 * connections from messaging platforms and provides the HTTP/WebSocket
 * interface for communication.
 */
public interface GatewayServer {
    
    /**
     * Start the gateway server.
     * 
     * @throws Exception if the server fails to start
     */
    void start() throws Exception;
    
    /**
     * Stop the gateway server gracefully.
     */
    void stop();
    
    /**
     * Wait for the server to terminate.
     * 
     * @throws InterruptedException if interrupted while waiting
     */
    void awaitTermination() throws InterruptedException;
}
