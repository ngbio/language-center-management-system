package com.ntt.language_center_management.repository;

import java.sql.Statement;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class JdbcInsert {

  static long returningId(JdbcTemplate db, String sql, Object... values) {
    var key = new GeneratedKeyHolder();
    db.update(connection -> {
      var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
      for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
      return statement;
    }, key);
    return Objects.requireNonNull(key.getKey()).longValue();
  }
}
