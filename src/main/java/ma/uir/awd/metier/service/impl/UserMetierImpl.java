package ma.uir.awd.metier.service.impl;

import ma.uir.awd.dao.QueryKey;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import ma.uir.awd.dao.IUnitOfWorkDao;
import ma.uir.awd.dao.HibernateUnitOfWorkDao;
import ma.uir.awd.entity.User;
import ma.uir.awd.metier.service.IUserMetier;
import ma.uir.awd.dao.IDataSession;
import ma.uir.awd.dao.IDataSession.Lock;
import ma.uir.awd.dao.IDataSession.Transaction;

public final class UserMetierImpl implements IUserMetier {
    private static final IUnitOfWorkDao persistence = new HibernateUnitOfWorkDao();
    @Override
    public List<Account> list() {
        try (IDataSession session = persistence.open()) {
            return session.query(QueryKey.USER_ACCOUNTS, User.class).list()
                    .stream().map(u -> new Account(u.getId(), u.getFullName(), u.getEmail(),
                            u.getRole(), u.isActive())).toList();
        }
    }

    @Override
    public void save(Long actorId, Long id, String name, String email, String password, User.Role role) {
        if (name == null || name.isBlank() || name.length() > 150 || role == null) {
            throw new IllegalArgumentException("Valid name and role are required.");
        }
        String normalized = HibernateAuthenticationService.normalizeEmail(email);
        if (normalized == null) throw new IllegalArgumentException("Valid email is required.");
        String hash = id == null || (password != null && !password.isEmpty())
                ? PasswordHasher.hash(password) : null;
        change(actorId, session -> {
            if (actorId.equals(id) && role != User.Role.ADMIN) {
                throw new IllegalArgumentException("You cannot change your own administrator role.");
            }
            Long existing = session.query(QueryKey.USER_ID_FOR_EMAIL, Long.class)
                    .setParameter("email", normalized).uniqueResult();
            if (existing != null && !existing.equals(id)) {
                throw new IllegalArgumentException("Email already registered.");
            }
            if (id == null) {
                session.persist(new User(name.strip(), normalized, hash, role, LocalDateTime.now()));
            } else {
                User user = requireUser(session, id);
                user.setFullName(name.strip());
                user.setEmail(normalized);
                user.setRole(role);
                if (hash != null) user.setPasswordHash(hash);
            }
        });
    }

    @Override
    public void setActive(Long actorId, Long id, boolean active) {
        change(actorId, session -> {
            if (actorId.equals(id) && !active) {
                throw new IllegalArgumentException("You cannot deactivate your own account.");
            }
            requireUser(session, id).setActive(active);
        });
    }

    private static User requireUser(IDataSession session, Long id) {
        User user = id == null ? null : session.get(User.class, id, Lock.PESSIMISTIC_WRITE);
        if (user == null) throw new IllegalArgumentException("Account not found.");
        return user;
    }

    private static void change(Long actorId, Consumer<IDataSession> action) {
        try (IDataSession session = persistence.open()) {
            Transaction tx = session.beginTransaction();
            try {
                if (session.nativeQuery(QueryKey.USER_MANAGEMENT_LOCK)
                        .list().isEmpty()) {
                    throw new IllegalStateException("Apply the user management migration.");
                }
                User actor = requireUser(session, actorId);
                if (!actor.isActive() || actor.getRole() != User.Role.ADMIN) {
                    throw new IllegalStateException("An active administrator is required.");
                }
                action.accept(session);
                tx.commit();
            } catch (RuntimeException error) {
                if (tx.isActive()) tx.rollback();
                if (persistence.isDuplicateKey(error)) throw new IllegalArgumentException("Email already registered.", error);
                throw error;
            }
        }
    }
}
