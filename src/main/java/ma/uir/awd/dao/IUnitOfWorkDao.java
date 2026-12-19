package ma.uir.awd.dao;

public interface IUnitOfWorkDao {
    IDataSession open();
    void shutdown();
    boolean isDuplicateKey(Throwable failure);
}
