package com.quest.questdemo.graphql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
public class UserDao {
    private final JdbcTemplate jdbc;

    public UserDao(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    private static final RowMapper<User> USER_MAPPER = new RowMapper<User>() {
        @Override
        public User mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new User(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getInt("age"),
                    rs.getString("role"),
                    rs.getBoolean("active"),
                    rs.getString("city")
            );
        }
    };

    public User findById(String id) {
        try {
            return jdbc.queryForObject(
                    "SELECT id, name, email, age, role, active, city FROM dbo.GraphQLUsers WHERE id = ?",
                    USER_MAPPER,
                    id
            );
        } catch (org.springframework.dao.EmptyResultDataAccessException ex) {
            return null;
        }
    }

    public java.util.List<User> findUsers(int page, int size) {
        int p = Math.max(page, 0);
        int s = Math.max(size, 1);
        int offset = p * s;
        final String sql = "SELECT id, name, email, age, role, active, city FROM dbo.GraphQLUsers ORDER BY CONVERT(INT, id) OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        return jdbc.query(new org.springframework.jdbc.core.PreparedStatementCreator() {
            @Override
            public java.sql.PreparedStatement createPreparedStatement(java.sql.Connection con) throws java.sql.SQLException {
                java.sql.PreparedStatement ps = con.prepareStatement(sql);
                ps.setInt(1, offset);
                ps.setInt(2, s);
                return ps;
            }
        }, USER_MAPPER);
    }
}
