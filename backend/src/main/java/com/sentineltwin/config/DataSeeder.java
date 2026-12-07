package com.sentineltwin.config;

import com.sentineltwin.entity.Credential;
import com.sentineltwin.entity.Person;
import com.sentineltwin.entity.Room;
import com.sentineltwin.entity.RoomPermission;
import com.sentineltwin.entity.UserAccount;
import com.sentineltwin.entity.Visit;
import com.sentineltwin.enums.CredentialStatus;
import com.sentineltwin.enums.PersonType;
import com.sentineltwin.enums.UserRole;
import com.sentineltwin.enums.VisitPurpose;
import com.sentineltwin.enums.VisitStatus;
import com.sentineltwin.repository.CredentialRepository;
import com.sentineltwin.repository.PersonRepository;
import com.sentineltwin.repository.RoomPermissionRepository;
import com.sentineltwin.repository.RoomRepository;
import com.sentineltwin.repository.UserAccountRepository;
import com.sentineltwin.repository.VisitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserAccountRepository users;
    private final PersonRepository persons;
    private final VisitRepository visits;
    private final CredentialRepository credentials;
    private final RoomRepository rooms;
    private final RoomPermissionRepository permissions;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserAccountRepository users,
                      PersonRepository persons,
                      VisitRepository visits,
                      CredentialRepository credentials,
                      RoomRepository rooms,
                      RoomPermissionRepository permissions,
                      PasswordEncoder passwordEncoder) {
        this.users = users;
        this.persons = persons;
        this.visits = visits;
        this.credentials = credentials;
        this.rooms = rooms;
        this.permissions = permissions;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedDemoVisitors();
    }

    private void seedUsers() {
        if (users.count() > 0) {
            return;
        }
        createUser("admin", "Admin@123", "System Administrator", UserRole.ADMIN);
        createUser("officer", "Officer@123", "Security Officer", UserRole.SECURITY_OFFICER);
        createUser("receptionist", "Reception@123", "Reception Desk", UserRole.RECEPTIONIST);
        log.info("Seeded development users admin, officer, and receptionist");
    }

    private void seedDemoVisitors() {
        if (persons.count() > 0) {
            ensureRahulDemoPassValid();
            return;
        }
        Room reception = rooms.findByCode("RECEPTION").orElse(null);
        Room corridor = rooms.findByCode("CORRIDOR").orElse(null);
        Room generalWard = rooms.findByCode("GENERAL_WARD").orElse(null);
        Room pharmacy = rooms.findByCode("PHARMACY").orElse(null);
        if (reception == null || corridor == null || generalWard == null || pharmacy == null) {
            return;
        }

        UserAccount receptionist = users.findByUsername("receptionist").orElse(null);
        Instant now = Instant.now();

        // Authorized visitor example: Rahul Sharma
        Person rahul = createPerson("Rahul Sharma", "+91-98100-11223", "rahul.sharma@example.com", PersonType.VISITOR);
        Visit rahulVisit = new Visit();
        rahulVisit.setPerson(rahul);
        rahulVisit.setPurpose(VisitPurpose.PATIENT_VISIT);
        rahulVisit.setDestinationRoom(generalWard);
        rahulVisit.setHostName("Dr. Meera Nair");
        rahulVisit.setStatus(VisitStatus.ACTIVE);
        rahulVisit.setStartsAt(now.minus(Duration.ofMinutes(30)));
        rahulVisit.setExpiresAt(now.plus(Duration.ofDays(7)));
        rahulVisit.setNotes("Authorized visitor pass for General Ward (Reception & Corridor transit permitted).");
        rahulVisit.setCreatedBy(receptionist);
        rahulVisit = visits.save(rahulVisit);

        Credential rahulPass = new Credential();
        rahulPass.setVisit(rahulVisit);
        rahulPass.setToken("ST-RAHUL-2026");
        rahulPass.setStatus(CredentialStatus.ACTIVE);
        rahulPass.setExpiresAt(rahulVisit.getExpiresAt());
        credentials.save(rahulPass);

        for (Room allowed : List.of(reception, corridor, generalWard)) {
            RoomPermission permission = new RoomPermission();
            permission.setVisit(rahulVisit);
            permission.setRoom(allowed);
            permission.setGranted(true);
            permission.setValidFrom(rahulVisit.getStartsAt());
            permission.setValidUntil(rahulVisit.getExpiresAt());
            permissions.save(permission);
        }

        // Unauthorized visitor example: Shyam Verma (revoked visit & credential)
        Person shyam = createPerson("Shyam Verma", "+91-98100-99887", "shyam.verma@example.com", PersonType.VISITOR);
        Visit shyamVisit = new Visit();
        shyamVisit.setPerson(shyam);
        shyamVisit.setPurpose(VisitPurpose.DELIVERY);
        shyamVisit.setDestinationRoom(pharmacy);
        shyamVisit.setHostName("Unverified");
        shyamVisit.setStatus(VisitStatus.REVOKED);
        shyamVisit.setStartsAt(now.minus(Duration.ofHours(2)));
        shyamVisit.setExpiresAt(now.plus(Duration.ofHours(2)));
        shyamVisit.setRevokedAt(now.minus(Duration.ofMinutes(20)));
        shyamVisit.setNotes("Unauthorized demo visitor: pass revoked for unverified restricted-area access.");
        shyamVisit.setCreatedBy(receptionist);
        shyamVisit = visits.save(shyamVisit);

        Credential shyamPass = new Credential();
        shyamPass.setVisit(shyamVisit);
        shyamPass.setToken("ST-SHYAM-2026");
        shyamPass.setStatus(CredentialStatus.REVOKED);
        shyamPass.setExpiresAt(shyamVisit.getExpiresAt());
        shyamPass.setRevokedAt(shyamVisit.getRevokedAt());
        credentials.save(shyamPass);

        log.info("Seeded demo visitors Rahul Sharma (authorized: ST-RAHUL-2026) and Shyam Verma (unauthorized: ST-SHYAM-2026)");
    }

    private void ensureRahulDemoPassValid() {
        credentials.findByToken("ST-RAHUL-2026").ifPresent(credential -> {
            Instant now = Instant.now();
            Instant minRequiredExpiry = now.plus(Duration.ofHours(12));
            Visit visit = credential.getVisit();

            boolean needsRefresh = credential.getStatus() != CredentialStatus.ACTIVE
                    || visit.getStatus() != VisitStatus.ACTIVE
                    || credential.getExpiresAt().isBefore(minRequiredExpiry)
                    || visit.getExpiresAt().isBefore(minRequiredExpiry);

            if (!needsRefresh) {
                return;
            }

            Instant newExpiry = now.plus(Duration.ofDays(7));
            if (visit.getStartsAt().isAfter(now)) {
                visit.setStartsAt(now.minus(Duration.ofMinutes(30)));
            }
            visit.setStatus(VisitStatus.ACTIVE);
            visit.setRevokedAt(null);
            visit.setExpiresAt(newExpiry);
            visits.save(visit);

            credential.setStatus(CredentialStatus.ACTIVE);
            credential.setRevokedAt(null);
            credential.setExpiresAt(newExpiry);
            credentials.save(credential);

            for (RoomPermission permission : permissions.findByVisit(visit)) {
                permission.setGranted(true);
                if (permission.getValidFrom().isAfter(now)) {
                    permission.setValidFrom(visit.getStartsAt());
                }
                permission.setValidUntil(newExpiry);
                permissions.save(permission);
            }
            log.info("Refreshed Rahul Sharma demo credential ST-RAHUL-2026 until {}", newExpiry);
        });
    }

    private Person createPerson(String fullName, String phone, String email, PersonType type) {
        Person person = new Person();
        person.setFullName(fullName);
        person.setPhone(phone);
        person.setEmail(email);
        person.setPersonType(type);
        return persons.save(person);
    }

    private void createUser(String username, String password, String fullName, UserRole role) {
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(role);
        user.setEnabled(true);
        users.save(user);
    }
}
