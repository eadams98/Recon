package com.idea.recon.services.impl;

import com.idea.recon.config.JwtTokenUtil;
import com.idea.recon.dtos.RelationshipVerificationDTO;
import com.idea.recon.entities.Contractor;
import com.idea.recon.entities.School;
import com.idea.recon.entities.SchoolToTrainee;
import com.idea.recon.entities.Trainee;
import com.idea.recon.exceptions.ContractorException;
import com.idea.recon.repositories.ContractorRepository;
import com.idea.recon.repositories.SchoolRepository;
import com.idea.recon.repositories.TraineeRepository;
import com.idea.recon.services.ContractorService;
import com.idea.recon.services.TraineeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationServiceImplTest {
    private static final String CONTRACTOR = "contractor@example.com";
    private static final String TRAINEE = "trainee@example.com";
    private static final String SCHOOL = "school@example.com";

    @Mock JwtTokenUtil jwtTokenUtil;
    @Mock UserDetailsService jwtSchoolDetailsService;
    @Mock UserDetailsService jwtContractorDetailsService;
    @Mock UserDetailsService jwtTraineeDetailsService;
    @Mock SchoolRepository schoolRepository;
    @Mock ContractorRepository contractorRepository;
    @Mock TraineeRepository traineeRepository;
    @Mock ContractorService contractorService;
    @Mock TraineeService traineeService;
    @InjectMocks VerificationServiceImpl service;

    private final Contractor contractor = new Contractor();
    private final Trainee trainee = new Trainee();

    @BeforeEach
    void linkTraineeToContractor() {
        trainee.setTraineeId(20);
        trainee.setFirstName("Taylor");
        trainee.setLastName("Student");
        contractor.setId(10);
        contractor.setFirstName("Casey");
        contractor.setLastName("Builder");
        contractor.setTrainees(List.of(trainee));
    }

    private void signIn(UserDetailsService users, String email, String authority) {
        when(jwtTokenUtil.getUsernameFromToken("token")).thenReturn(email);
        when(users.loadUserByUsername(email))
                .thenReturn(User.withUsername(email).password("unused").authorities(authority).build());
    }

    private void assertRelationship(RelationshipVerificationDTO result) {
        assertThat(result.getById()).isEqualTo(10);
        assertThat(result.getByName()).isEqualTo("Casey Builder");
        assertThat(result.getForId()).isEqualTo(20);
        assertThat(result.getForName()).isEqualTo("Taylor Student");
    }

    @Test
    void traineeLookupKeepsContractorAsReportAuthor() throws Exception {
        when(jwtTokenUtil.getRoleFromToken("token")).thenReturn("TRAINEE");
        signIn(jwtTraineeDetailsService, TRAINEE, "trainee");
        when(traineeRepository.getByEmail(TRAINEE)).thenReturn(Optional.of(trainee));
        when(contractorService.getContractorByEmail(CONTRACTOR)).thenReturn(contractor);

        assertRelationship(service.route(CONTRACTOR, TRAINEE, "token"));
    }

    @Test
    void contractorCanVerifyTheirOwnTrainee() throws Exception {
        when(jwtTokenUtil.getRoleFromToken("token")).thenReturn("contractor");
        signIn(jwtContractorDetailsService, CONTRACTOR, "contractor");
        when(contractorRepository.getByEmail(CONTRACTOR)).thenReturn(Optional.of(contractor));
        when(traineeService.getTraineeByEmail(TRAINEE)).thenReturn(trainee);

        assertRelationship(service.route(CONTRACTOR, TRAINEE, "token"));
    }

    @Test
    void contractorCannotRequestAnotherContractorsTrainees() {
        when(jwtTokenUtil.getRoleFromToken("token")).thenReturn("contractor");
        signIn(jwtContractorDetailsService, "other@example.com", "contractor");
        when(contractorRepository.getByEmail("other@example.com")).thenReturn(Optional.of(new Contractor()));
        when(contractorRepository.getByEmail(CONTRACTOR)).thenReturn(Optional.of(contractor));

        assertThatThrownBy(() -> service.route(CONTRACTOR, TRAINEE, "token"))
                .isInstanceOf(ContractorException.class).hasMessage("Contractor.JWT_USER_CONTRACTOR_MISMATCH");
        verifyNoInteractions(traineeService);
    }

    @Test
    void schoolCanVerifyAnEnrolledTraineeById() throws Exception {
        signIn(jwtSchoolDetailsService, SCHOOL, "school");
        School school = new School();
        Trainee enrolled = new Trainee();
        enrolled.setTraineeId(20);
        SchoolToTrainee enrollment = new SchoolToTrainee();
        enrollment.setTrainee(enrolled);
        school.setStudents(List.of(enrollment));
        when(schoolRepository.getByEmail(SCHOOL)).thenReturn(Optional.of(school));
        when(traineeService.getTraineeByEmail(TRAINEE)).thenReturn(trainee);
        when(contractorService.getContractorByEmail(CONTRACTOR)).thenReturn(contractor);

        assertRelationship(service.routeSchool(CONTRACTOR, TRAINEE, "token"));
    }

    @Test
    void schoolCannotSeeTraineesOutsideItsRoster() throws Exception {
        signIn(jwtSchoolDetailsService, SCHOOL, "school");
        School school = new School();
        school.setStudents(List.of());
        when(schoolRepository.getByEmail(SCHOOL)).thenReturn(Optional.of(school));
        when(traineeService.getTraineeByEmail(TRAINEE)).thenReturn(trainee);

        assertThatThrownBy(() -> service.routeSchool(CONTRACTOR, TRAINEE, "token"))
                .isInstanceOf(ContractorException.class).hasMessage("Contractor.TRAINEE_NOT_LINKED");
        verifyNoInteractions(contractorService);
    }

    @Test
    void schoolAdminCanBypassRosterButStillNeedsAContractorLink() throws Exception {
        signIn(jwtSchoolDetailsService, SCHOOL, "admin");
        when(schoolRepository.getByEmail(SCHOOL)).thenReturn(Optional.of(new School()));
        when(traineeService.getTraineeByEmail(TRAINEE)).thenReturn(trainee);
        when(contractorService.getContractorByEmail(CONTRACTOR)).thenReturn(contractor);
        assertRelationship(service.routeSchool(CONTRACTOR, TRAINEE, "token"));

        contractor.setTrainees(List.of());
        assertThatThrownBy(() -> service.routeSchool(CONTRACTOR, TRAINEE, "token"))
                .isInstanceOf(ContractorException.class).hasMessage("Contractor.TRAINEE_NOT_LINKED");
    }

    @Test
    void unknownSchoolStopsBeforeLookingUpEitherPerson() {
        signIn(jwtSchoolDetailsService, SCHOOL, "school");
        when(schoolRepository.getByEmail(SCHOOL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.routeSchool(CONTRACTOR, TRAINEE, "token"))
                .isInstanceOf(ContractorException.class).hasMessage("School.NOT_FOUND");
        verifyNoInteractions(traineeService, contractorService);
    }
}
