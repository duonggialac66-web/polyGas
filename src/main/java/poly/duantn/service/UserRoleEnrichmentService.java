package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.UserRole;
import poly.duantn.repository.UserRoleRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service to enrich UserResponse with dynamic role names from UserRole table
 */
@Service
@RequiredArgsConstructor
public class UserRoleEnrichmentService {

    private final UserRoleRepository userRoleRepository;

    /**
     * Enrich a single UserResponse with roleNames
     */
    public UserResponse enrichWithRoles(UserResponse userResponse) {
        if (userResponse == null || userResponse.getId() == null) {
            return userResponse;
        }

        List<UserRole> userRoles = userRoleRepository.findActiveByUserId(
                userResponse.getId(), 
                LocalDateTime.now()
        );

        List<String> roleNames = userRoles.stream()
                .filter(ur -> ur.getRole() != null)
                .map(ur -> ur.getRole().getName())
                .collect(Collectors.toList());

        userResponse.setRoleNames(roleNames);
        return userResponse;
    }

    /**
     * Enrich a list of UserResponses with roleNames
     */
    public List<UserResponse> enrichWithRoles(List<UserResponse> userResponses) {
        if (userResponses == null) {
            return userResponses;
        }

        return userResponses.stream()
                .map(this::enrichWithRoles)
                .collect(Collectors.toList());
    }
}
