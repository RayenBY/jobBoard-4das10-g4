package com.esprit.awd.gamification;

import com.esprit.awd.gamification.client.UserClient;
import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.StudentWithProfile;
import com.esprit.awd.gamification.dto.UserProfile;
import com.esprit.awd.gamification.exception.GlobalExceptionHandler;
import com.esprit.awd.gamification.service.GamificationService;
import com.esprit.awd.gamification.service.StudentDetailsService;
import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/** UserClient est simule : ces tests n'ont besoin ni de MS2 ni d'Eureka. */
@SpringBootTest
@ActiveProfiles("h2")
class StudentDetailsTests {

    @MockitoBean
    private UserClient userClient;

    @Autowired
    private StudentDetailsService detailsService;
    @Autowired
    private GamificationService gamificationService;

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private static Request request() {
        return Request.create(Request.HttpMethod.GET, "http://user-service/api/profiles/1",
                Map.of(), null, StandardCharsets.UTF_8, null);
    }

    private static FeignException feignError(int status) {
        Response response = Response.builder().status(status).reason("test").request(request())
                .headers(Map.of()).build();
        return FeignException.errorStatus("UserClient#findById", response);
    }

    @Test
    void combinesRemoteProfileAndLocalGamification() {
        when(userClient.findById(1001L))
                .thenReturn(new UserProfile(1001L, "Lina", "Trabelsi", "lina@example.com", null, "4eme"));
        gamificationService.addPoints(new AddPointsRequest(1001L, 120, "TEST", null));

        StudentWithProfile result = detailsService.getStudentWithProfile(1001L);

        assertEquals("Lina", result.user().firstName());
        assertNotNull(result.gamification());
        assertEquals(120, result.gamification().totalPoints());
    }

    @Test
    void studentWithoutPointsHasNullGamification() {
        when(userClient.findById(1002L))
                .thenReturn(new UserProfile(1002L, "Sami", "Ben Ali", "sami@example.com", null, null));
        StudentWithProfile result = detailsService.getStudentWithProfile(1002L);
        assertEquals("Sami", result.user().firstName());
        assertNull(result.gamification());
    }

    @Test
    void remoteNotFoundIsPropagated() {
        when(userClient.findById(9999L)).thenThrow(feignError(404));
        assertThrows(FeignException.NotFound.class, () -> detailsService.getStudentWithProfile(9999L));
    }

    @Test
    void notFoundBecomes404() {
        var response = handler.remoteNotFound((FeignException.NotFound) feignError(404));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void stoppedServiceBecomes503() {
        var ex = new RetryableException(-1, "Connection refused", Request.HttpMethod.GET,
                new ConnectException("refused"), (Long) null, request());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, handler.remoteUnavailable(ex).getStatusCode());
    }

    @Test
    void serviceAbsentFromEurekaBecomes503() {
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, handler.remoteError(feignError(503)).getStatusCode());
    }

    @Test
    void unreadableResponseBecomes502() {
        var ex = new DecodeException(200, "JSON illisible", request());
        assertEquals(HttpStatus.BAD_GATEWAY, handler.remoteUnreadable(ex).getStatusCode());
    }

    @Test
    void otherRemoteErrorsBecome502() {
        assertEquals(HttpStatus.BAD_GATEWAY, handler.remoteError(feignError(500)).getStatusCode());
    }
}
