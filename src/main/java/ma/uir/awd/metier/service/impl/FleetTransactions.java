package ma.uir.awd.metier.service.impl;

import java.util.function.Function;

import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Transaction;


import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;

final class FleetTransactions {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();
    private FleetTransactions() {
    }

    static <T> T run(Function<IDataSession, T> action) {
        try (IDataSession session = persistence.open()) {
            Transaction transaction = session.beginTransaction();
            try {
                T result = action.apply(session);
                transaction.commit();
                return result;
            } catch (RuntimeException failure) {
                try {
                    if (transaction.isActive()) {
                        transaction.rollback();
                    }
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                if (persistence.isDuplicateKey(failure)) {
                    throw new IllegalArgumentException("Fleet name or license plate already exists", failure);
                }
                throw failure;
            }
        }
    }
}
