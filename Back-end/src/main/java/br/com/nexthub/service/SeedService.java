package br.com.nexthub.service;

import br.com.nexthub.model.Application;
import br.com.nexthub.model.Favorite;
import br.com.nexthub.model.Opportunity;
import br.com.nexthub.model.User;
import br.com.nexthub.repository.ApplicationRepository;
import br.com.nexthub.repository.FavoriteRepository;
import br.com.nexthub.repository.OpportunityRepository;
import br.com.nexthub.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class SeedService implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(SeedService.class);

    private final UserRepository users;
    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;
    private final FavoriteRepository favorites;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;

    @Value("${nexthub.seed.enabled:true}")
    private boolean seedEnabled;

    public SeedService(UserRepository users, OpportunityRepository opportunities,
                       ApplicationRepository applications, FavoriteRepository favorites,
                       PasswordEncoder encoder, ObjectMapper mapper) {
        this.users = users;
        this.opportunities = opportunities;
        this.applications = applications;
        this.favorites = favorites;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (!seedEnabled) {
            return;
        }

        ClassPathResource seed = new ClassPathResource("data/seed.json");
        if (!seed.exists()) {
            throw new IllegalStateException("Classpath resource data/seed.json is missing.");
        }

        JsonNode root;
        try (var input = seed.getInputStream()) {
            root = mapper.readTree(input);
        }

        Map<String, User> seededUsers = seedUsers(root.path("users"));
        Map<String, Opportunity> seededOpportunities =
                seedOpportunities(root.path("opportunities"), seededUsers);
        seedApplications(root.path("applications"), seededUsers, seededOpportunities);
        seedFavorites(root.path("favorites"), seededUsers, seededOpportunities);

        logger.info("Demo seed processing completed.");
    }

    private Map<String, User> seedUsers(JsonNode seedUsers) {
        Map<String, User> resolvedUsers = new HashMap<>();
        for (JsonNode item : seedUsers) {
            String id = item.path("id").asText();
            String email = item.path("email").asText();
            Optional<User> existingById = users.findById(id);
            Optional<User> existingByEmail = users.findByEmailIgnoreCase(email);

            if (existingById.isPresent() && existingByEmail.isPresent()
                    && !existingById.get().getId().equals(existingByEmail.get().getId())) {
                logger.warn("Skipping demo user '{}' because its ID and email belong to different accounts.", id);
                continue;
            }

            User existing = existingById.orElse(null);
            if (existing == null) {
                existing = existingByEmail.orElse(null);
            }
            if (existing != null) {
                if (!hasMatchingIdentity(existing, email, item.path("role").asText())) {
                    logger.warn("Skipping demo user '{}' because an existing account has a conflicting identity.", id);
                    continue;
                }
                resolvedUsers.put(id, existing);
                continue;
            }

            User user = createUser(item);
            resolvedUsers.put(id, users.save(user));
        }
        return resolvedUsers;
    }

    private boolean hasMatchingIdentity(User user, String email, String role) {
        return user.getEmail() != null
                && user.getEmail().equalsIgnoreCase(email)
                && user.getRole() != null
                && user.getRole().equalsIgnoreCase(role);
    }

    private User createUser(JsonNode item) {
        User user = new User();
        user.setId(item.path("id").asText());
        user.setName(item.path("name").asText());
        user.setEmail(item.path("email").asText());
        String password = item.path("password").asText();
        user.setPassword(password.startsWith("$2") ? password : encoder.encode("demo1234"));
        user.setRole(item.path("role").asText());

        JsonNode profile = item.path("profile");
        user.setPhone(profile.path("phone").asText(null));
        user.setInstitution(profile.path("institution").asText(null));
        user.setEducation(profile.path("education").asText(null));
        user.setInterests(profile.path("interests").asText(null));
        user.setFormat(profile.path("format").asText(null));
        user.setAvailability(profile.path("availability").asText(null));
        user.setCreatedAt(readCreatedAt(item));
        return user;
    }

    private Map<String, Opportunity> seedOpportunities(
            JsonNode seedOpportunities, Map<String, User> seededUsers) {
        Map<String, Opportunity> resolvedOpportunities = new HashMap<>();
        for (JsonNode item : seedOpportunities) {
            String id = item.path("id").asText();
            String ownerId = item.path("ownerId").asText();
            User owner = seededUsers.get(ownerId);
            if (owner == null) {
                logger.warn("Skipping demo opportunity '{}' because its owner could not be resolved.", id);
                continue;
            }

            String title = item.path("title").asText(null);
            Optional<Opportunity> existing = opportunities.findById(id);
            if (existing.isPresent()) {
                Opportunity opportunity = existing.get();
                if (!Objects.equals(opportunity.getOwner().getId(), owner.getId())
                        || !Objects.equals(opportunity.getTitle(), title)) {
                    logger.warn("Skipping demo opportunity '{}' because its ID belongs to another record.", id);
                    continue;
                }
                resolvedOpportunities.put(id, opportunity);
                continue;
            }

            Opportunity opportunity = createOpportunity(item, owner);
            resolvedOpportunities.put(id, opportunities.save(opportunity));
        }
        return resolvedOpportunities;
    }

    private Opportunity createOpportunity(JsonNode item, User owner) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(item.path("id").asText());
        opportunity.setOwner(owner);
        opportunity.setTitle(item.path("title").asText(null));
        opportunity.setType(item.path("type").asText(null));
        opportunity.setDescription(item.path("description").asText(null));
        opportunity.setCompany(item.path("company").asText(null));
        opportunity.setArea(item.path("area").asText(null));
        opportunity.setSubject(item.path("subject").asText(null));
        opportunity.setFormat(item.path("format").asText(null));
        opportunity.setDeadline(item.path("deadline").asText(null));
        opportunity.setHours(item.path("hours").asText(null));
        opportunity.setLocation(item.path("location").asText(null));
        opportunity.setLink(item.path("link").asText(null));
        opportunity.setRequirements(item.path("requirements").asText(null));
        opportunity.setResponsibilities(item.path("responsibilities").asText(null));
        opportunity.setInternalApplication(item.path("internal").asBoolean(false));
        opportunity.setActive(item.path("active").asBoolean(true));
        opportunity.setCreatedAt(readCreatedAt(item));
        return opportunity;
    }

    private void seedApplications(
            JsonNode seedApplications, Map<String, User> seededUsers,
            Map<String, Opportunity> seededOpportunities) {
        for (JsonNode item : seedApplications) {
            String id = item.path("id").asText();
            String userId = item.path("userId").asText();
            String opportunityId = item.path("opportunityId").asText();
            User student = seededUsers.get(userId);
            Opportunity opportunity = seededOpportunities.get(opportunityId);
            if (student == null || opportunity == null) {
                logger.warn("Skipping demo application '{}' because a related record could not be resolved.", id);
                continue;
            }

            if (applications.findByStudentIdAndOpportunityId(student.getId(), opportunity.getId()).isPresent()) {
                continue;
            }
            if (applications.findById(id).isPresent()) {
                logger.warn("Skipping demo application '{}' because its ID belongs to another record.", id);
                continue;
            }

            Application application = new Application();
            application.setId(id);
            application.setStudent(student);
            application.setOpportunity(opportunity);
            application.setStatus(item.path("status").asText("Enviada"));
            application.setCreatedAt(readCreatedAt(item));
            applications.save(application);
        }
    }

    private void seedFavorites(
            JsonNode seedFavorites, Map<String, User> seededUsers,
            Map<String, Opportunity> seededOpportunities) {
        for (JsonNode item : seedFavorites) {
            String userId = item.path("userId").asText();
            String opportunityId = item.path("opportunityId").asText();
            User student = seededUsers.get(userId);
            Opportunity opportunity = seededOpportunities.get(opportunityId);
            if (student == null || opportunity == null) {
                logger.warn("Skipping demo favorite because a related record could not be resolved.");
                continue;
            }

            if (favorites.findByStudentIdAndOpportunityId(student.getId(), opportunity.getId()).isPresent()) {
                continue;
            }

            Favorite favorite = new Favorite();
            favorite.setStudent(student);
            favorite.setOpportunity(opportunity);
            favorites.save(favorite);
        }
    }

    private Instant readCreatedAt(JsonNode item) {
        return item.path("createdAt").isMissingNode()
                ? Instant.now()
                : Instant.parse(item.path("createdAt").asText());
    }
}
