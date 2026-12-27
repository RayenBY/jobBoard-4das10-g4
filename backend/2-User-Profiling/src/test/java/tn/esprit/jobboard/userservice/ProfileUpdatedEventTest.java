package tn.esprit.jobboard.userservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.jobboard.userservice.dto.ProfileRequest;
import tn.esprit.jobboard.userservice.event.ProfileUpdatedEvent;
import tn.esprit.jobboard.userservice.exception.ResourceNotFoundException;
import tn.esprit.jobboard.userservice.service.ProfileService;

import java.net.ConnectException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** The event profile.updated, with a simulated RabbitMQ. */
@SpringBootTest
@ActiveProfiles("test")
class ProfileUpdatedEventTest {

    @Autowired
    private ProfileService profileService;
    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private Long profileId;

    private static ProfileRequest request(String firstName) {
        return new ProfileRequest(UUID.randomUUID(), firstName, "Trabelsi", "lina@example.com", null, null,
                "https://example.com/lina.png", null, null, null);
    }

    @BeforeEach
    void createProfile() {
        profileId = profileService.create(request("Lina")).id();
    }

    @Test
    void createDoesNotPublish() {
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void updatePublishesTheNewData() {
        profileService.update(profileId, request("Sami"));
        profileService.update(profileId, request("Sami"));

        ArgumentCaptor<ProfileUpdatedEvent> sent = ArgumentCaptor.forClass(ProfileUpdatedEvent.class);
        verify(rabbitTemplate, times(2)).convertAndSend(eq("platform.events"), eq("profile.updated"), (Object) sent.capture());
        ProfileUpdatedEvent event = sent.getAllValues().get(0);
        assertThat(event.profileId()).isEqualTo(profileId);
        assertThat(event.firstName()).isEqualTo("Sami");
        assertThat(event.lastName()).isEqualTo("Trabelsi");
        assertThat(event.avatarUrl()).isEqualTo("https://example.com/lina.png");
        assertThat(event.eventId()).isNotBlank().isNotEqualTo(sent.getAllValues().get(1).eventId());
    }

    @Test
    void failedUpdateDoesNotPublish() {
        assertThatThrownBy(() -> profileService.update(999999L, request("Sami")))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void theProfileIsSavedEvenWhenRabbitMqIsStopped() {
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(any(String.class), any(String.class), any(Object.class));

        profileService.update(profileId, request("Sami"));

        assertThat(profileService.findById(profileId).firstName()).isEqualTo("Sami");
    }
}
