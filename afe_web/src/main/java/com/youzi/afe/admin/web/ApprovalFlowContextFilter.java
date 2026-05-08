package com.youzi.afe.admin.web;

import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.mysql.config.ApprovalFlowTenantProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "afe.web.context-filter", name = "enabled", havingValue = "true",
        matchIfMissing = true)
public class ApprovalFlowContextFilter extends OncePerRequestFilter {
    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";

    private final ApprovalFlowTenantProperties tenantProperties;

    public ApprovalFlowContextFilter(ApprovalFlowTenantProperties tenantProperties) {
        this.tenantProperties = tenantProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            ApprovalFlowContext.setTenantId(request.getHeader(tenantProperties.getHeaderName()));
            ApprovalFlowContext.setOperator(request.getHeader(tenantProperties.getOperatorHeaderName()));
            ApprovalFlowContext.setRequestId(requestId(request));
            ApprovalFlowContext.setClientIp(clientIp(request));
            response.setHeader(REQUEST_ID_HEADER, ApprovalFlowContext.getRequestId());
            filterChain.doFilter(request, response);
        } finally {
            ApprovalFlowContext.clear();
        }
    }

    private String requestId(HttpServletRequest request) {
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return requestId;
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
