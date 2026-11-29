package com.autoinsight.insight.service;

import com.autoinsight.common.BizException;
import com.autoinsight.common.ErrorCode;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * AI 生成 SQL 的安全校验（纵深防御的应用层一环，数据库层还应使用只读账号）。
 * <ol>
 *     <li>必须能被解析，且只有一条语句（防止 "SELECT ...; DROP TABLE ..." 拼接）</li>
 *     <li>必须是 SELECT（含 WITH ... SELECT）</li>
 *     <li>只能访问白名单表（防止读取 ai_message 等业务敏感表或 mysql.user）</li>
 *     <li>禁止危险函数（SLEEP / BENCHMARK 可用于拖垮数据库，LOAD_FILE 可读服务器文件）</li>
 *     <li>强制 LIMIT，超过上限的改写为上限</li>
 * </ol>
 */
public class SqlGuard {

    private static final Pattern DANGEROUS = Pattern.compile(
            "\\b(sleep|benchmark|load_file|outfile|dumpfile|get_lock|information_schema|performance_schema)\\b",
            Pattern.CASE_INSENSITIVE);

    private final Set<String> allowedTables;
    private final int maxRows;

    public SqlGuard(Set<String> allowedTables, int maxRows) {
        this.allowedTables = allowedTables.stream().map(t -> t.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        this.maxRows = maxRows;
    }

    /** @return 校验并改写（补 LIMIT）后的 SQL */
    public String check(String sql) {
        if (sql == null || sql.isBlank()) {
            throw unsafe("SQL 为空");
        }
        if (DANGEROUS.matcher(sql).find()) {
            throw unsafe("包含禁止使用的函数或系统库");
        }

        Statements statements;
        try {
            statements = CCJSqlParserUtil.parseStatements(sql);
        } catch (JSQLParserException e) {
            throw unsafe("SQL 无法解析");
        }
        if (statements.size() != 1) {
            throw unsafe("只允许单条语句");
        }
        Statement stmt = statements.get(0);
        if (!(stmt instanceof Select select)) {
            throw unsafe("只允许 SELECT 查询");
        }

        Set<String> tables = new TablesNamesFinder<Void>().getTables(stmt);
        for (String table : tables) {
            // 去掉可能的库名前缀和反引号，例如 `auto_insight`.`dim_dealer`
            String name = table.replace("`", "");
            int dot = name.lastIndexOf('.');
            if (dot >= 0) {
                name = name.substring(dot + 1);
            }
            if (!allowedTables.contains(name.toLowerCase(Locale.ROOT))) {
                throw unsafe("不允许访问表 " + table);
            }
        }

        Limit limit = select.getLimit();
        if (limit == null || limit.getRowCount() == null) {
            select.setLimit(new Limit().withRowCount(new LongValue(maxRows)));
        } else if (limit.getRowCount() instanceof LongValue lv && lv.getValue() > maxRows) {
            limit.setRowCount(new LongValue(maxRows));
        }
        return select.toString();
    }

    private BizException unsafe(String reason) {
        return new BizException(ErrorCode.SQL_UNSAFE, ErrorCode.SQL_UNSAFE.getMessage() + "：" + reason);
    }
}
