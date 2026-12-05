package booknest.bl.service;

import booknest.db.DAOFactory;

/**
 * One database transaction around a use-case step (Issue Book, Return Book, Pay Fine, ...).
 *
 *   try (TransactionScope tx = TransactionScope.begin()) {
 *       ... several DAO writes ...
 *       tx.commit();
 *   }                      // close() rolls back if commit() was not reached
 *
 * The business layer never touches java.sql; DAOFactory does the setAutoCommit / commit / rollback.
 */
public final class TransactionScope implements AutoCloseable {

    private final DAOFactory factory;
    private boolean committed;

    private TransactionScope(DAOFactory factory) {
        this.factory = factory;
        factory.beginTransaction();
    }

    public static TransactionScope begin() {
        return new TransactionScope(DAOFactory.getDAOFactory());
    }

    public void commit() {
        factory.commit();
        committed = true;
    }

    @Override
    public void close() {
        if (!committed) {
            factory.rollback();
        }
    }
}
