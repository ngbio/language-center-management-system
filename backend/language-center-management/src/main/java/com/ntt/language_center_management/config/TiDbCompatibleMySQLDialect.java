package com.ntt.language_center_management.config;

import org.hibernate.dialect.MySQLDialect;
import org.hibernate.dialect.RowLockStrategy;
import org.hibernate.dialect.lock.internal.MySQLLockingSupport;
import org.hibernate.dialect.lock.spi.LockingSupport;

/** TiDB accepts FOR UPDATE but treats the alias in FOR UPDATE OF alias as a table name. */
public class TiDbCompatibleMySQLDialect extends MySQLDialect {
  private static final LockingSupport LOCKING = new MySQLLockingSupport() {
    @Override
    public RowLockStrategy getWriteRowLockStrategy() {
      // NONE omits the OF target list, not the row lock.
      return RowLockStrategy.NONE;
    }
  };

  @Override
  public LockingSupport getLockingSupport() {
    return LOCKING;
  }

  @Override
  protected boolean supportsAliasLocks() {
    return false;
  }
}
