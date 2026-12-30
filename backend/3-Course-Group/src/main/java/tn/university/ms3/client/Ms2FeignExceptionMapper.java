package tn.university.ms3.client;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

/** Maps a profile verification failure to an HTTP response appropriate for the MS3 caller. */
public final class Ms2FeignExceptionMapper {

    private Ms2FeignExceptionMapper() {
    }

    public static ResponseStatusException toResponseStatusException(
            FeignException exception, String notFoundMessage) {
        int remoteStatus = exception.status();
        if (remoteStatus == HttpStatus.NOT_FOUND.value()) {
            return new ResponseStatusException(HttpStatus.NOT_FOUND, notFoundMessage, exception);
        }
        if (remoteStatus >= 400 && remoteStatus < 500) {
            return new ResponseStatusException(
                    HttpStatusCode.valueOf(remoteStatus),
                    "MS2 rejected profile verification with HTTP " + remoteStatus,
                    exception);
        }
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "MS2 profile service could not verify the profile",
                exception);
    }
}
