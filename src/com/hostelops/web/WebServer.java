package com.hostelops.web;

import com.hostelops.HostelApp;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Embedded web server using the JDK's built-in com.sun.net.httpserver
 * (no Tomcat / Spring needed). A thread pool serves several browsers
 * at the same time.
 */
public class WebServer {

    private final HttpServer server;
    private final ExecutorService pool;
    private final int port;

    public WebServer(HostelApp app) throws IOException {
        this.port = app.config().serverPort();
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.pool = Executors.newFixedThreadPool(8);
        SessionManager sessions = new SessionManager();
        server.createContext("/api/", new ApiHandler(app, sessions));
        server.createContext("/", new StaticFileHandler(app.config().webRoot()));
        server.setExecutor(pool);
    }

    public void start() {
        server.start();
        System.out.println("[Web] Open http://localhost:" + port + " in your browser");
    }

    public void stop() {
        server.stop(0);
        pool.shutdownNow();
    }
}
