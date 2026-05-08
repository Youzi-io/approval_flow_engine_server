package com.youzi.afe.mysql.tenant;

import com.youzi.afe.mysql.config.ApprovalFlowTenantProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApprovalFlowTenantSqlInterceptorTest {
    private final ApprovalFlowTenantSqlInterceptor interceptor =
            new ApprovalFlowTenantSqlInterceptor(new ApprovalFlowTenantProperties());

    @Test
    void shouldAppendTenantConditionBeforeOrderByAndLimit() {
        String sql = "select id, tenant_id, code from process_definition where status = ? order by version desc limit 1";

        String rewritten = interceptor.rewriteSql(sql, "tenant_a");

        assertThat(rewritten).isEqualTo("select id, tenant_id, code from process_definition where status = ?"
                + " AND tenant_id = 'tenant_a' order by version desc limit 1");
    }

    @Test
    void shouldAppendTenantConditionToUpdate() {
        String sql = "update process_task set status = ? where id = ? and version = ?";

        String rewritten = interceptor.rewriteSql(sql, "tenant_a");

        assertThat(rewritten).isEqualTo("update process_task set status = ? where id = ? and version = ?"
                + " AND tenant_id = 'tenant_a'");
    }

    @Test
    void shouldNotRewriteNonApprovalFlowTables() {
        String sql = "select * from user_account where id = ?";

        assertThat(interceptor.rewriteSql(sql, "tenant_a")).isEqualTo(sql);
    }

    @Test
    void shouldRejectApprovalFlowInsertWithoutTenantColumn() {
        String sql = "insert into process_task (instance_id, node_id, status) values (?, ?, ?)";

        assertThatThrownBy(() -> interceptor.rewriteSql(sql, "tenant_a"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tenant_id");
    }
}
