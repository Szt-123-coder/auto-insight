package com.autoinsight.insight;

import com.autoinsight.common.BizException;
import com.autoinsight.insight.service.SqlGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqlGuardTest {

    private final SqlGuard guard = new SqlGuard(
            Set.of("dim_dealer", "dim_vehicle_model", "fact_vehicle_sales"), 500);

    @Test
    void appendsLimitWhenMissing() {
        String sql = guard.check("SELECT region, COUNT(*) AS cnt FROM dim_dealer GROUP BY region");
        assertThat(sql).containsIgnoringCase("LIMIT 500");
    }

    @Test
    void capsLargeLimit() {
        String sql = guard.check("SELECT * FROM dim_dealer LIMIT 100000");
        assertThat(sql).containsIgnoringCase("LIMIT 500").doesNotContain("100000");
    }

    @Test
    void keepsSmallLimit() {
        assertThat(guard.check("SELECT * FROM dim_dealer LIMIT 5")).containsIgnoringCase("LIMIT 5");
    }

    @Test
    void allowsJoinAndCte() {
        String sql = guard.check("""
                WITH t AS (SELECT dealer_id, SUM(quantity) AS qty FROM fact_vehicle_sales GROUP BY dealer_id)
                SELECT d.dealer_name, t.qty FROM t JOIN dim_dealer d ON d.id = t.dealer_id ORDER BY t.qty DESC LIMIT 5
                """);
        assertThat(sql).containsIgnoringCase("dim_dealer");
    }

    @Test
    void allowsSchemaQualifiedTable() {
        guard.check("SELECT * FROM `auto_insight`.`dim_dealer`");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DELETE FROM dim_dealer",
            "UPDATE dim_dealer SET level = 'A'",
            "DROP TABLE dim_dealer",
            "SELECT * FROM dim_dealer; DROP TABLE dim_dealer",
            "SELECT * FROM ai_message",
            "SELECT * FROM mysql.user",
            "SELECT * FROM dim_dealer WHERE id IN (SELECT conversation_id FROM ai_message)",
            "SELECT SLEEP(10)",
            "SELECT * FROM dim_dealer WHERE BENCHMARK(100000000, MD5('a'))",
            "SELECT LOAD_FILE('/etc/passwd')",
            "SELECT * FROM dim_dealer INTO OUTFILE '/tmp/x'",
            "SELECT * FROM information_schema.TABLES",
            "not a sql"
    })
    void rejectsUnsafeSql(String sql) {
        assertThatThrownBy(() -> guard.check(sql)).isInstanceOf(BizException.class);
    }
}
