package com.visitor.server;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Lightweight read-only readiness and liveness endpoint returning structured JSON for load
 * balancers, monitoring probes, and local verification.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/health"})
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HealthHandler.writeHealthResponse(GeneralEndpoint.getGameServer(), System.currentTimeMillis(), resp);
    }
}
