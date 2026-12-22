package com.pereira_a.sky.externalproject.service;

import com.pereira_a.sky.common.security.Caller;
import com.pereira_a.sky.externalproject.persistence.ExternalProjectEntity;
import com.pereira_a.sky.externalproject.persistence.ExternalProjectRepository;
import com.pereira_a.sky.user.service.UserNotFoundException;
import com.pereira_a.sky.user.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the external projects of users.
 */
@Service
@RequiredArgsConstructor
public class ExternalProjectService {

    private static final String USER_EXTERNAL_ID_CONSTRAINT = "uk_tb_user_external_project_user_id_external_id";
    private static final String USER_FOREIGN_KEY = "fk_tb_user_external_project_tb_user";

    private final ExternalProjectRepository externalProjectRepository;
    private final UserService userService;

    /**
     * Adds an external project to the caller's own user. The database decides duplicates.
     *
     * @throws UserNotFoundException when the caller is the admin or another user, or when no user
     *     has the username
     * @throws ExternalProjectAlreadyExistsException when the user already has a project with the
     *     external id
     */
    @Transactional
    public ExternalProjectResult addExternalProject(Caller caller, String username, AddExternalProjectCommand command) {
        if (!caller.isSelf(username)) {
            throw new UserNotFoundException();
        }
        long userId = userService.getUserId(username);
        ExternalProjectEntity entity = new ExternalProjectEntity(userId, command.externalId(), command.name());
        try {
            ExternalProjectEntity saved = externalProjectRepository.saveAndFlush(entity);
            return new ExternalProjectResult(saved.getExternalId(), saved.getName());
        } catch (DataIntegrityViolationException ex) {
            throw translate(ex);
        }
    }

    /**
     * Returns the external projects of a user that the caller may see, ordered by external id,
     * ascending. The list is empty when the user has no external projects.
     *
     * @throws UserNotFoundException when the caller is not the admin and the username is not the
     *     caller's username, or when no user has the username
     */
    @Transactional(readOnly = true)
    public List<ExternalProjectResult> listExternalProjects(Caller caller, String username) {
        if (!caller.canAccess(username)) {
            throw new UserNotFoundException();
        }
        long userId = userService.getUserId(username);
        return externalProjectRepository.findByUserIdOrderByExternalIdAsc(userId).stream()
                .map(project -> new ExternalProjectResult(project.getExternalId(), project.getName()))
                .toList();
    }

    private RuntimeException translate(DataIntegrityViolationException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (constraintName != null) {
                    if (USER_EXTERNAL_ID_CONSTRAINT.equalsIgnoreCase(constraintName)) {
                        return new ExternalProjectAlreadyExistsException(ex);
                    }
                    if (USER_FOREIGN_KEY.equalsIgnoreCase(constraintName)) {
                        return new UserNotFoundException(ex);
                    }
                }
                return ex;
            }
            cause = cause.getCause();
        }
        return ex;
    }
}
