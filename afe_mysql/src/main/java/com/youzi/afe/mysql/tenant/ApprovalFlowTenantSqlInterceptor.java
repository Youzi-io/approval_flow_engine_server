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
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class ApprovalFlowTenantSqlInterceptor implements Interceptor {
    private static final List<String> TENANT_TABLES = List.of(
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
        List<TableReference> references = tenantTableReferences(normalized);
        if (references.isEmpty()) {
            return sql;
        }
        if (lower.startsWith("insert ")) {
            if (!lower.contains("tenant_id")) {
                throw new IllegalStateException("Approval flow insert SQL must include tenant_id");
            }
            return sql;
        }
        if (hasTenantWhere(lower)) {
            return sql;
        }
        if (lower.contains(" union ")) {
            throw new IllegalStateException("Approval flow tenant SQL does not support UNION without tenant_id");
        }
        String condition = tenantCondition(references, tenantId);
        if (lower.startsWith("select ") || lower.startsWith("delete ")) {
            return appendTenantCondition(normalized, condition);
        }
        if (lower.startsWith("update ")) {
            return appendTenantCondition(normalized, condition);
        }
        return sql;
    }

    private List<TableReference> tenantTableReferences(String sql) {
        List<TableReference> references = new ArrayList<>();
        for (String table : TENANT_TABLES) {
            Pattern pattern = Pattern.compile("(?i)\\b(from|join|update|into)\\s+`?" + table
                    + "`?(?:\\s+(?:as\\s+)?([a-zA-Z_][a-zA-Z0-9_$]*))?");
            Matcher matcher = pattern.matcher(sql);
            while (matcher.find()) {
                String keyword = matcher.group(1).toLowerCase(Locale.ROOT);
                String alias = normalizeAlias(table, matcher.group(2));
                references.add(new TableReference(table, alias, keyword, matcher.start()));
            }
        }
        references.sort((left, right) -> Integer.compare(left.position(), right.position()));
        return references;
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
        int whereIndex = lowerMain.indexOf(" where ");
        if (whereIndex >= 0) {
            String beforeWhere = main.substring(0, whereIndex);
            String existingWhere = main.substring(whereIndex + " where ".length()).trim();
            return beforeWhere + " WHERE " + condition + " AND (" + existingWhere + ")" + tail;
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

    private String tenantCondition(List<TableReference> references, String tenantId) {
        String escapedTenantId = tenantId.replace("'", "''");
        return references.stream()
                .filter(reference -> !"into".equals(reference.keyword()))
                .map(TableReference::qualifier)
                .distinct()
                .map(qualifier -> qualifier + ".tenant_id = '" + escapedTenantId + "'")
                .reduce((left, right) -> left + " AND " + right)
                .orElseThrow(() -> new IllegalStateException("Approval flow tenant table reference is empty"));
    }

    private String normalizeAlias(String table, String alias) {
        if (alias == null || alias.isBlank() || isSqlKeyword(alias)) {
            return table;
        }
        return alias;
    }

    private boolean isSqlKeyword(String value) {
        return Set.of("where", "set", "on", "values", "order", "group", "limit", "having", "for")
                .contains(value.toLowerCase(Locale.ROOT));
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

    private record TableReference(String table, String alias, String keyword, int position) {
        private String qualifier() {
            return alias == null || alias.isBlank() ? table : alias;
        }
    }
}
