package tn.university.ms3.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class Ms2FeignExceptionMapperTest {

    @Test
    void preservesMs2ClientErrorStatuses() {
        for (int status : new int[]{400, 401, 403, 409}) {
            ResponseStatusException mapped = Ms2FeignExceptionMapper.toResponseStatusException(
                    feignException(status), "Profile not found");

            assertEquals(status, mapped.getStatusCode().value());
        }
    }

    @Test
    void mapsMissingProfileToNotFoundWithDomainMessage() {
        ResponseStatusException mapped = Ms2FeignExceptionMapper.toResponseStatusException(
                feignException(404), "Student profile not found");

        assertEquals(404, mapped.getStatusCode().value());
        assertEquals("Student profile not found", mapped.getReason());
    }

    @Test
    void mapsServerAndTransportErrorsToServiceUnavailable() {
        for (int status : new int[]{-1, 500, 503}) {
            ResponseStatusException mapped = Ms2FeignExceptionMapper.toResponseStatusException(
                    feignException(status), "Profile not found");

            assertEquals(503, mapped.getStatusCode().value());
        }
    }

    private FeignException feignException(int status) {
        FeignException exception = mock(FeignException.class);
        when(exception.status()).thenReturn(status);
        return exception;
    }
}
