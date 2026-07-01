package at.markus.grouporganizer.user.application;

import java.util.Locale;
import java.util.UUID;

import at.markus.grouporganizer.common.error.ConflictException;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.user.domain.AppUser;
import at.markus.grouporganizer.user.domain.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final AppUserRepository userRepository;

    public UserService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public AppUser createUser(String email, String displayName) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("User with this email already exists");
        }
        return userRepository.save(new AppUser(normalizedEmail, displayName));
    }

    @Transactional(readOnly = true)
    public AppUser getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
