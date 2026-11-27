package ru.postlog.learning;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class InputTest {
    private final PlatformService service = new PlatformService(mock(jakarta.persistence.EntityManager.class),
            mock(EnrollmentRepository.class));

    @Test void blankCategoryFailsBeforePersistence() {
        assertThatThrownBy(() -> service.category("  ")).isInstanceOf(ResponseStatusException.class);
    }

    @Test void categoryMustFitDatabaseColumn() {
        assertThatThrownBy(() -> service.category("я".repeat(256))).isInstanceOf(ResponseStatusException.class);
    }

    @Test void invalidEmailRejected() {
        assertThatThrownBy(() -> service.register(new PlatformService.AccountInput("Илья", "hello", Role.STUDENT)))
                .isInstanceOf(ResponseStatusException.class);
    }
}
