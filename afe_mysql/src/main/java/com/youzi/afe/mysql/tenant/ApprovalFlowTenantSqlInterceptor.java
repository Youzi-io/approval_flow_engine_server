package com.youzi.afe.mysql.tenant;

import com.youzi.afe.engine.context.ApprovalFlowContext;
import com.youzi.afe.mysql.config.ApprovalFlowTenantProperties;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class ApprovalFlowTenantSqlInterceptor implements Interceptor {
    private static final Set<String> TENANT_TABLES = Set.of(
            "process_definition",
            "process_node",
            "process_instance",
            "process_task",
            "process_execution",
            "process_audit_log",
            "process_notification_outbox",
            "process_webhook_outbox"
    );

    private final ApprovalFlowTenantProperties tenantProperties;

    public ApprovalFlowTenantSqlInterceptor(ApprovalFlowTenantProperties tenantProperties) {
        this.tenantProperties = tenantProperties;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        StatementHandler statementHandler = (StatementHandler) invocation.getTarget();
        BoundSql boundSql = statementHandler.getBoundSql();
        if (ApprovalFlowContext.isTenantIgnored()) {
            return invocation.proceed();
        }
        String rewrittenSql = rewriteSql(boundSql.getSql(), tenantProperties.currentTenantId());
        if (!rewrittenSql.equals(boundSql.getSql())) {
            setSql(boundSql, rewrittenSql);
        }
        return invocation.proceed();
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // No plugin properties.
    }

    public String rewriteSql(String sql, String tenantId) {
        if (!tenantProperties.isEnabled() || sql == null || tenantId == null || tenantId.isBlank()) {
            return sql;
        }
        String normalized = normalize(sql);
        String lower = normalized.toLowerCase(Locale.ROOT);
        String table = tenantTable(lower);
        if (table == null) {
            return sql;
        }
        if (lower.startsWith("insert ")) {
            if (!lower.contains("tenant_id")) {
                throw new IllegalStateException("Approval flow insert SQL must include tenant_id: " + table);
            }
            return sql;
        }
        if (hasTenantWhere(lower)) {
            return sql;
        }
        if (lower.startsWith("select ") || lower.startsWith("delete ")) {
            return appendTenantCondition(normalized, tenantCondition(tenantId));
        }
        if (lower.startsWith("update ")) {
            return appendTenantCondition(normalized, tenantCondition(tenantId));
        }
        return sql;
    }

    private String tenantTable(String lowerSql) {
        for (String table : TENANT_TABLES) {
            if (containsTable(lowerSql, table)) {
                return table;
            }
        }
        return null;
    }

    private boolean containsTable(String lowerSql, String table) {
        return lowerSql.contains(" from " + table)
                || lowerSql.contains(" update " + table)
                || lowerSql.startsWith("update " + table)
                || lowerSql.contains(" into " + table)
                || lowerSql.contains(" join " + table)
                || lowerSql.startsWith("delete from " + table);
    }

    private boolean hasTenantWhere(String lowerSql) {
        int whereIndex = lowerSql.indexOf(" where ");
        if (whereIndex < 0) {
            return false;
        }
        return lowerSql.substring(whereIndex).contains("tenant_id");
    }

    private String appendTenantCondition(String sql, String condition) {
        int tailIndex = tailIndex(sql);
        String main = tailIndex < 0 ? sql : sql.substring(0, tailIndex);
        String tail = tailIndex < 0 ? "" : sql.substring(tailIndex);
        String lowerMain = main.toLowerCase(Locale.ROOT);
        if (lowerMain.contains(" where ")) {
            return main + " AND " + condition + tail;
        }
        return main + " WHERE " + condition + tail;
    }

    private int tailIndex(String sql) {
        String lower = sql.toLowerCase(Locale.ROOT);
        int index = -1;
        for (String keyword : ListHolder.TAIL_KEYWORDS) {
            int found = lower.indexOf(keyword);
            if (found >= 0 && (index < 0 || found < index)) {
                index = found;
            }
        }
        return index;
    }

    private String tenantCondition(String tenantId) {
        return "tenant_id = '" + tenantId.replace("'", "''") + "'";
    }

    private String normalize(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }

    private void setSql(BoundSql boundSql, String sql) {
        try {
            Field field = BoundSql.class.getDeclaredField("sql");
            field.setAccessible(true);
            field.set(boundSql, sql);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to rewrite approval flow tenant SQL", e);
        }
    }

    private static final class ListHolder {
        private static final String[] TAIL_KEYWORDS = {
                " group by ",
                " having ",
                " order by ",
                " limit ",
                " for update"
        };
    }
}
