package com.youzi.afe.engine.context;

import java.util.function.Supplier;

public final class ApprovalFlowContext {
    private static final ThreadLocal<Context> CONTEXT = ThreadLocal.withInitial(Context::new);

    private ApprovalFlowContext() {
    }

    public static String getTenantId() {
        return CONTEXT.get().tenantId;
    }

    public static void setTenantId(String tenantId) {
        CONTEXT.get().tenantId = normalize(tenantId);
    }

    public static String getOperator() {
        return CONTEXT.get().operator;
    }

    public static void setOperator(String operator) {
        CONTEXT.get().operator = normalize(operator);
    }

    public static String getRequestId() {
        return CONTEXT.get().requestId;
    }

    public static void setRequestId(String requestId) {
        CONTEXT.get().requestId = normalize(requestId);
    }

    public static String getClientIp() {
        return CONTEXT.get().clientIp;
    }

    public static void setClientIp(String clientIp) {
        CONTEXT.get().clientIp = normalize(clientIp);
    }

    public static void clear() {
        CONTEXT.remove();
    }

    public static boolean isTenantIgnored() {
        return CONTEXT.get().tenantIgnored;
    }

    public static void setTenantIgnored(boolean tenantIgnored) {
        CONTEXT.get().tenantIgnored = tenantIgnored;
    }

    public static <T> T ignoreTenant(Supplier<T> supplier) {
        boolean previous = isTenantIgnored();
        setTenantIgnored(true);
        try {
            return supplier.get();
        } finally {
            setTenantIgnored(previous);
        }
    }

    public static void ignoreTenant(Runnable runnable) {
        boolean previous = isTenantIgnored();
        setTenantIgnored(true);
        try {
            runnable.run();
        } finally {
            setTenantIgnored(previous);
        }
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static final class Context {
        private String tenantId;
        private String operator;
        private String requestId;
        private String clientIp;
        private boolean tenantIgnored;
    }
}
