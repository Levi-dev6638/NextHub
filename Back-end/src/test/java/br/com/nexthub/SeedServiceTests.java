package br.com.nexthub;

import br.com.nexthub.model.Application;
import br.com.nexthub.model.Favorite;
import br.com.nexthub.model.Opportunity;
import br.com.nexthub.model.Resume;
import br.com.nexthub.model.User;
import br.com.nexthub.repository.ApplicationRepository;
import br.com.nexthub.repository.FavoriteRepository;
import br.com.nexthub.repository.OpportunityRepository;
import br.com.nexthub.repository.ResumeRepository;
import br.com.nexthub.repository.UserRepository;
import br.com.nexthub.service.SeedService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.hikari.maximum-pool-size=1",
        "nexthub.seed.enabled=true",
        "nexthub.upload-dir=./target/test-seed-uploads"
})
@Transactional
class SeedServiceTests {
    @Autowired
    private SeedService seedService;

    @Autowired
    private UserRepository users;

    @Autowired
    private OpportunityRepository opportunities;

    @Autowired
    private ApplicationRepository applications;

    @Autowired
    private FavoriteRepository favorites;

    @Autowired
    private ResumeRepository resumes;

    @BeforeEach
    void clearDatabase() {
        favorites.deleteAllInBatch();
        applications.deleteAllInBatch();
        resumes.deleteAllInBatch();
        opportunities.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    @Test
    void seedsDemoDataTwiceWithoutDuplicatesAndPreservesExistingRecords() throws Exception {
        User productionUser = createUser("production-user", "owner@example.test", "student");
        productionUser.setName("Conta de produção");
        productionUser.setPassword("unchanged-password");
        users.saveAndFlush(productionUser);

        runSeed();

        assertThat(users.count()).isEqualTo(11);
        assertThat(opportunities.count()).isEqualTo(20);
        assertThat(applications.count()).isEqualTo(14);
        assertThat(favorites.count()).isEqualTo(3);

        User ana = users.findById("u-student").orElseThrow();
        ana.setName("Nome alterado pelo usuário");
        ana.setPassword("senha-preservada");
        ana.setInterests("Interesse preservado");
        users.saveAndFlush(ana);

        Opportunity firstOpportunity = opportunities.findById("o1").orElseThrow();
        firstOpportunity.setActive(false);
        opportunities.saveAndFlush(firstOpportunity);

        Application firstApplication = applications.findById("a1").orElseThrow();
        firstApplication.setStatus("Status preservado");
        firstApplication.setResumePath("curriculos/existente.pdf");
        applications.saveAndFlush(firstApplication);

        Resume existingResume = new Resume();
        existingResume.setStudent(ana);
        existingResume.setOriginalName("curriculo-existente.pdf");
        existingResume.setStoragePath("curriculos/existente.pdf");
        resumes.saveAndFlush(existingResume);

        runSeed();

        assertThat(users.count()).isEqualTo(11);
        assertThat(opportunities.count()).isEqualTo(20);
        assertThat(applications.count()).isEqualTo(14);
        assertThat(favorites.count()).isEqualTo(3);
        assertThat(resumes.count()).isEqualTo(1);

        User preservedAna = users.findById("u-student").orElseThrow();
        assertThat(preservedAna.getName()).isEqualTo("Nome alterado pelo usuário");
        assertThat(preservedAna.getPassword()).isEqualTo("senha-preservada");
        assertThat(preservedAna.getInterests()).isEqualTo("Interesse preservado");

        assertThat(users.findById("production-user").orElseThrow().getPassword())
                .isEqualTo("unchanged-password");
        assertThat(opportunities.findById("o1").orElseThrow().isActive()).isFalse();
        assertThat(applications.findById("a1").orElseThrow().getStatus()).isEqualTo("Status preservado");
        assertThat(applications.findById("a1").orElseThrow().getResumePath())
                .isEqualTo("curriculos/existente.pdf");
        assertThat(resumes.findByStudentId("u-student").orElseThrow().getStoragePath())
                .isEqualTo("curriculos/existente.pdf");
        assertThat(opportunities.findById("o1").orElseThrow().getOwner().getId()).isEqualTo("u-company");
        assertThat(applications.findById("a1").orElseThrow().getOpportunity().getId()).isEqualTo("o1");
    }

    @Test
    void skipsUserAndDependentRowsWhenSeedIdConflictsWithAnotherEmail() throws Exception {
        User conflictingUser = createUser("u-student", "another-account@example.test", "student");
        conflictingUser.setName("Conta existente");
        conflictingUser.setPassword("existing-password");
        users.saveAndFlush(conflictingUser);

        runSeed();

        User preserved = users.findById("u-student").orElseThrow();
        assertThat(preserved.getEmail()).isEqualTo("another-account@example.test");
        assertThat(preserved.getName()).isEqualTo("Conta existente");
        assertThat(preserved.getPassword()).isEqualTo("existing-password");
        assertThat(users.findByEmailIgnoreCase("ana@nexthub.demo")).isEmpty();
        assertThat(users.count()).isEqualTo(10);
        assertThat(applications.count()).isEqualTo(12);
        assertThat(favorites.count()).isEqualTo(1);
        assertThat(applications.findById("a1")).isEmpty();
        assertThat(applications.findById("a3")).isEmpty();
    }

    @Test
    void reusesExistingUserByEmailWithoutChangingItOrDuplicatingRelationships() throws Exception {
        User existingAna = createUser("production-ana", "ana@nexthub.demo", "student");
        existingAna.setName("Ana já cadastrada");
        existingAna.setPassword("existing-password");
        existingAna.setInterests("Preferências existentes");
        users.saveAndFlush(existingAna);

        runSeed();

        assertThat(users.count()).isEqualTo(10);
        assertThat(users.findById("u-student")).isEmpty();
        User preserved = users.findById("production-ana").orElseThrow();
        assertThat(preserved.getName()).isEqualTo("Ana já cadastrada");
        assertThat(preserved.getPassword()).isEqualTo("existing-password");
        assertThat(preserved.getInterests()).isEqualTo("Preferências existentes");
        assertThat(applications.count()).isEqualTo(14);
        assertThat(favorites.count()).isEqualTo(3);
        assertThat(applications.findById("a1").orElseThrow().getStudent().getId())
                .isEqualTo("production-ana");
    }

    @Test
    void skipsUserWhenSeedIdAndEmailResolveToDifferentExistingAccounts() throws Exception {
        User idConflict = createUser("u-student", "id-owner@example.test", "student");
        User emailConflict = createUser("production-ana", "ana@nexthub.demo", "student");
        idConflict.setName("ID owner");
        emailConflict.setName("Email owner");
        users.saveAndFlush(idConflict);
        users.saveAndFlush(emailConflict);

        runSeed();

        assertThat(users.findById("u-student").orElseThrow().getName()).isEqualTo("ID owner");
        assertThat(users.findById("production-ana").orElseThrow().getName()).isEqualTo("Email owner");
        assertThat(users.count()).isEqualTo(11);
        assertThat(applications.findById("a1")).isEmpty();
    }

    private void runSeed() throws Exception {
        seedService.run(new DefaultApplicationArguments(new String[0]));
    }

    private User createUser(String id, String email, String role) {
        User user = new User();
        user.setId(id);
        user.setName("Usuário de teste");
        user.setEmail(email);
        user.setPassword("senha-de-teste");
        user.setRole(role);
        return user;
    }
}
