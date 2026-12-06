package ma.uir.awd.metier.service.impl;

import java.util.function.Function;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;

import ma.uir.awd.config.HibernateUtil;

final class FleetTransactions {
    private FleetTransactions() {
    }

    static <T> T run(Function<Session, T> action) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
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
                if (failure instanceof ConstraintViolationException violation
                        && violation.getErrorCode() == 1062) {
                    throw new IllegalArgumentException("Fleet name or license plate already exists", failure);
                }
                throw failure;
            }
        }
    }
}
