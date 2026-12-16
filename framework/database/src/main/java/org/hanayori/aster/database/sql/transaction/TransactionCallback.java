package org.hanayori.aster.database.sql.transaction;

import org.hanayori.aster.database.sql.RequestHelper;

/**
 * Operations run by {@link RequestHelper#inTransaction(TransactionCallback)}.
 *
 * @param <T> what the operations return
 */
@FunctionalInterface
public interface TransactionCallback<T> {

    /**
     * @param helper a helper whose every call runs inside the transaction
     * @return any result, handed back by {@code inTransaction}
     * @throws Exception to roll the transaction back
     */
    T execute(RequestHelper helper) throws Exception;
}
