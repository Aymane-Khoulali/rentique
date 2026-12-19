package ma.uir.awd.metier.service;

import java.util.List;
import ma.uir.awd.entity.User;

public interface IUserMetier {
    record Account(Long id, String fullName, String email, User.Role role, boolean active) {}
    List<Account> list();
    void save(Long actorId, Long id, String name, String email, String password, User.Role role);
    void setActive(Long actorId, Long id, boolean active);
}
