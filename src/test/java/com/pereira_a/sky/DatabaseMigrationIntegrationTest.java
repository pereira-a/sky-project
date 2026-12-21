package com.pereira_a.sky;

import static org.assertj.core.api.Assertions.assertThat;

import com.pereira_a.sky.fixtures.AdminFixtures;
import java.util.Arrays;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {AdminFixtures.USERNAME_PROPERTY, AdminFixtures.PASSWORD_HASH_PROPERTY})
class DatabaseMigrationIntegrationTest {

    private final Flyway flyway;
    private final JdbcClient jdbcClient;

    DatabaseMigrationIntegrationTest(@Autowired Flyway flyway, @Autowired JdbcClient jdbcClient) {
        this.flyway = flyway;
        this.jdbcClient = jdbcClient;
    }

    @Test
    void appliesBothMigrations() {
        MigrationInfo[] applied = flyway.info().applied();

        assertThat(Arrays.stream(applied)
                        .map(info -> info.getVersion().getVersion())
                        .toList())
                .containsExactly("1", "2");
        assertThat(applied).allSatisfy(info -> assertThat(info.getState()).isEqualTo(MigrationState.SUCCESS));
    }

    @Test
    void createsNamedPrimaryForeignAndUniqueConstraints() {
        List<String> constraintNames = jdbcClient.sql("""
                        select conname
                        from pg_constraint
                        where conrelid in ('tb_user'::regclass, 'tb_user_external_project'::regclass)
                          and contype in ('p', 'f', 'u')
                        """).query(String.class).list();

        assertThat(constraintNames)
                .containsExactlyInAnyOrder(
                        "pk_tb_user",
                        "pk_tb_user_external_project",
                        "fk_tb_user_external_project_tb_user",
                        "uk_tb_user_external_project_user_id_external_id");
    }

    @Test
    void createsCaseInsensitiveUniqueIndexesOnEmailAndUsername() {
        List<IndexRow> indexes = jdbcClient
                .sql("select indexname, indexdef from pg_indexes where tablename = 'tb_user'")
                .query((rs, rowNum) -> new IndexRow(rs.getString("indexname"), rs.getString("indexdef")))
                .list();

        assertThat(indexes.stream().map(IndexRow::indexname).toList())
                .containsExactlyInAnyOrder("pk_tb_user", "uk_tb_user_email", "uk_tb_user_username");
        assertThat(indexDef(indexes, "uk_tb_user_email")).contains("UNIQUE", "lower((email)::text)");
        assertThat(indexDef(indexes, "uk_tb_user_username")).contains("UNIQUE", "lower((username)::text)");
    }

    @Test
    void deletesExternalProjectsWithTheirUser() {
        List<String> deleteRules = jdbcClient
                .sql("select confdeltype from pg_constraint where conname = 'fk_tb_user_external_project_tb_user'")
                .query(String.class)
                .list();

        assertThat(deleteRules).containsExactly("c");
    }

    @Test
    void commentsEveryTableAndColumn() {
        List<String> tablesWithoutComment =
                jdbcClient.sql("""
                        select c.relname
                        from pg_class c
                        where c.relname in ('tb_user', 'tb_user_external_project')
                          and obj_description(c.oid, 'pg_class') is null
                        """).query(String.class).list();

        List<String> columnsWithoutComment =
                jdbcClient.sql("""
                        select table_name || '.' || column_name
                        from information_schema.columns
                        where table_schema = 'public'
                          and table_name in ('tb_user', 'tb_user_external_project')
                          and col_description(format('%I.%I', table_schema, table_name)::regclass, ordinal_position) is null
                        """).query(String.class).list();

        assertThat(tablesWithoutComment).isEmpty();
        assertThat(columnsWithoutComment).isEmpty();
    }

    private static String indexDef(List<IndexRow> indexes, String name) {
        return indexes.stream()
                .filter(index -> index.indexname().equals(name))
                .findFirst()
                .orElseThrow()
                .indexdef();
    }

    private record IndexRow(String indexname, String indexdef) {}
}
