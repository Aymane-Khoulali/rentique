package ma.uir.awd.dao;

import java.util.List;

/** One unit of persistence work. The business service determines its transaction boundaries. */
public interface IDataSession extends AutoCloseable {
    enum Lock { NONE, PESSIMISTIC_READ, PESSIMISTIC_WRITE }

    interface Transaction {
        void commit();
        void rollback();
        boolean isActive();
    }

    interface Query<T> {
        Query<T> setParameter(String name, Object value);
        Query<T> setMaxResults(int maximum);
        T uniqueResult();
        T getSingleResult();
        List<T> list();
        List<T> getResultList();
    }

    Transaction beginTransaction();
    <T> T get(Class<T> type, Long id);
    <T> T get(Class<T> type, Long id, Lock lock);
    Long save(Object entity);
    void persist(Object entity);
    void flush();
    void refresh(Object entity);
    <T> Query<T> query(QueryKey key, Class<T> type);
    Query<?> nativeQuery(QueryKey key);
    @Override void close();
}
