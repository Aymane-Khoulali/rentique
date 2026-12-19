package ma.uir.awd.dao;

import java.util.List;
import ma.uir.awd.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.LockMode;

public final class HibernateUnitOfWorkDao implements IUnitOfWorkDao {
    @Override
    public IDataSession open() {
        return new Context(HibernateUtil.getSessionFactory().openSession());
    }

    @Override
    public void shutdown() {
        HibernateUtil.shutdown();
    }

    @Override
    public boolean isDuplicateKey(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation
                    && violation.getErrorCode() == 1062) return true;
            if (cause.getCause() == cause) break;
        }
        return false;
    }

    private record Context(Session delegate) implements IDataSession {
        @Override
        public Transaction beginTransaction() {
            org.hibernate.Transaction transaction = delegate.beginTransaction();
            return new Transaction() {
                public void commit() { transaction.commit(); }
                public void rollback() { transaction.rollback(); }
                public boolean isActive() { return transaction.isActive(); }
            };
        }

        public <T> T get(Class<T> type, Long id) { return delegate.get(type, id); }
        public <T> T get(Class<T> type, Long id, Lock lock) {
            return delegate.get(type, id, LockMode.valueOf(lock.name()));
        }
        public Long save(Object entity) { return (Long) delegate.save(entity); }
        public void persist(Object entity) { delegate.persist(entity); }
        public void flush() { delegate.flush(); }
        public void refresh(Object entity) { delegate.refresh(entity); }
        public <T> Query<T> query(QueryKey key, Class<T> type) {
            return new ResultQuery<>(delegate.createQuery(key.statement(), type));
        }
        public Query<?> nativeQuery(QueryKey key) {
            return new ResultQuery<>(delegate.createNativeQuery(key.statement()));
        }
        public void close() { delegate.close(); }
    }

    private record ResultQuery<T>(org.hibernate.query.Query<T> delegate) implements IDataSession.Query<T> {
        public IDataSession.Query<T> setParameter(String name, Object value) {
            delegate.setParameter(name, value);
            return this;
        }
        public IDataSession.Query<T> setMaxResults(int maximum) {
            delegate.setMaxResults(maximum);
            return this;
        }
        public T uniqueResult() { return delegate.uniqueResult(); }
        public T getSingleResult() { return delegate.getSingleResult(); }
        public List<T> list() { return delegate.list(); }
        public List<T> getResultList() { return delegate.getResultList(); }
    }
}
