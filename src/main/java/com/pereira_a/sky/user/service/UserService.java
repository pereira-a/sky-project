package com.pereira_a.sky.user.service;

import com.pereira_a.sky.common.security.AdminProperties;
import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.user.persistence.UserEntity;
import com.pereira_a.sky.user.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and manages users.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String USERNAME_CONSTRAINT = "uk_tb_user_username";
    private static final String EMAIL_CONSTRAINT = "uk_tb_user_email";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    /**
     * Creates a user with a hashed password.
     *
     * @throws UsernameAlreadyTakenException when the username is the admin username in any letter
     *     case, or when the unique username index rejects the row
     * @throws EmailAlreadyRegisteredException when the unique email index rejects the row
     */
    @Transactional
    public UserResult createUser(CreateUserCommand command) {
        if (adminProperties.username().equalsIgnoreCase(command.username())) {
            throw new UsernameAlreadyTakenException();
        }
        UserEntity entity =
                new UserEntity(command.email(), command.username(), passwordEncoder.encode(command.password()));
        entity.setName(command.name());
        try {
            UserEntity saved = userRepository.saveAndFlush(entity);
            return new UserResult(saved.getUsername(), saved.getEmail(), saved.getName());
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        }
    }

    /**
     * Returns a user that the caller may see.
     *
     * @throws UserNotFoundException when the caller is not the admin and the username is not the
     *     caller's username, or when no user has the username
     */
    @Transactional(readOnly = true)
    public UserResult getUser(Caller caller, String username) {
        if (!caller.canAccess(username)) {
            throw new UserNotFoundException();
        }
        return userRepository
                .findByUsername(username)
                .map(user -> new UserResult(user.getUsername(), user.getEmail(), user.getName()))
                .orElseThrow(UserNotFoundException::new);
    }

    /**
     * Replaces the email and the name of a user that the caller may update. The password changes
     * only when the command has one.
     *
     * @throws UserNotFoundException when the caller is not the admin and the username is not the
     *     caller's username, or when no user has the username
     * @throws EmailAlreadyRegisteredException when the unique email index rejects the row
     * @throws UserConcurrentUpdateException when another request changed the user during the update
     */
    @Transactional
    public UserResult updateUser(Caller caller, String username, UpdateUserCommand command) {
        if (!caller.canAccess(username)) {
            throw new UserNotFoundException();
        }
        UserEntity user = userRepository.findByUsername(username).orElseThrow(UserNotFoundException::new);
        user.setEmail(command.email());
        user.setName(command.name());
        if (command.password() != null) {
            user.setPasswordHash(passwordEncoder.encode(command.password()));
        }
        try {
            UserEntity saved = userRepository.saveAndFlush(user);
            return new UserResult(saved.getUsername(), saved.getEmail(), saved.getName());
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        } catch (OptimisticLockingFailureException ex) {
            throw new UserConcurrentUpdateException(ex);
        }
    }

    /**
     * Returns the internal id of a user, for other services. The id never leaves the service layer.
     *
     * @throws UserNotFoundException when no user has the username, ignoring letter case
     */
    @Transactional(readOnly = true)
    public long getUserId(String username) {
        return userRepository.findByUsername(username).map(UserEntity::getId).orElseThrow(UserNotFoundException::new);
    }

    /**
     * Deletes a user. The database deletes the external projects of the user.
     *
     * @throws UserNotFoundException when no user has the username, ignoring letter case
     */
    @Transactional
    public void deleteUser(String username) {
        UserEntity user = userRepository.findByUsername(username).orElseThrow(UserNotFoundException::new);
        userRepository.delete(user);
    }

    private RuntimeException translate(DataIntegrityViolationException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (constraintName != null) {
                    if (USERNAME_CONSTRAINT.equalsIgnoreCase(constraintName)) {
                        return new UsernameAlreadyTakenException(ex);
                    }
                    if (EMAIL_CONSTRAINT.equalsIgnoreCase(constraintName)) {
                        return new EmailAlreadyRegisteredException(ex);
                    }
                }
                return ex;
            }
            cause = cause.getCause();
        }
        return ex;
    }
}
