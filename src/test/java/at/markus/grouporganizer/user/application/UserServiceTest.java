package at.markus.grouporganizer.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import at.markus.grouporganizer.common.error.ConflictException;
import at.markus.grouporganizer.common.error.ResourceNotFoundException;
import at.markus.grouporganizer.user.domain.AppUser;
import at.markus.grouporganizer.user.domain.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private AppUserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void createsUserWhenEmailIsAvailable() {
        when(userRepository.existsByEmailIgnoreCase("markus@example.com")).thenReturn(false);
        when(userRepository.save(org.mockito.ArgumentMatchers.any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppUser user = userService.createUser("markus@example.com", "Markus");

        assertThat(user.getEmail()).isEqualTo("markus@example.com");
        assertThat(user.getDisplayName()).isEqualTo("Markus");
        assertThat(user.isEmailVerified()).isFalse();
        assertThat(user.getId()).isNotNull();
    }

    @Test
    void normalizesEmailBeforeCheckingAndSaving() {
        when(userRepository.existsByEmailIgnoreCase("markus@example.com")).thenReturn(false);
        when(userRepository.save(org.mockito.ArgumentMatchers.any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppUser user = userService.createUser("  Markus@Example.COM  ", "Markus");

        assertThat(user.getEmail()).isEqualTo("markus@example.com");
        verify(userRepository).existsByEmailIgnoreCase("markus@example.com");
        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("markus@example.com");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("markus@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser("markus@example.com", "Markus"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("User with this email already exists");
    }

    @Test
    void throwsNotFoundForUnknownUser() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");
    }
}
