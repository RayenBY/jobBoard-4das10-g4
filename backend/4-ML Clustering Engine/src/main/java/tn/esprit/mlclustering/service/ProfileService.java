package tn.esprit.mlclustering.service;

import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;
import tn.esprit.mlclustering.client.ProfileDTO;
import tn.esprit.mlclustering.client.UserClient;

import java.util.List;

@Service
public class ProfileService {

    private final UserClient userClient;

    public ProfileService(UserClient userClient) {
        this.userClient = userClient;
    }

    /** 3 tries when MS2 does not answer: see resilience4j in application.yml. */
    @Retry(name = "user-service")
    public List<ProfileDTO> findProfiles(List<Long> ids, String token) {
        return userClient.findByIds(ids, "Bearer " + token);
    }
}
