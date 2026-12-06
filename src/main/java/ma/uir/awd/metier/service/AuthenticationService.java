package ma.uir.awd.metier.service;

import ma.uir.awd.entity.User;

public interface AuthenticationService {

    record AuthenticatedUser(
            Long id,
            String fullName,
            User.Role role
    ) {
    }

    Long registerCustomer(
            String fullName,
            String email,
            String password
    );

    AuthenticatedUser authenticate(
            String email,
            String password
    );
}
