package com.idea.recon.services.impl;

import java.util.Set;
import com.idea.recon.entities.*;
import com.idea.recon.dtos.ContractorDTO;
import com.idea.recon.exceptions.SchoolException;
import com.idea.recon.repositories.SchoolToContractorRepository;
import com.idea.recon.services.SchoolService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConnectionServiceImplTest {
    @Mock SchoolService schoolService;
    @Mock SchoolToContractorRepository schoolToContractorRepository;
    @InjectMocks ConnectionServiceImpl service;

    @Test
    void mapsUnassignedContractorsToPublicDetails() throws Exception {
        School school = new School();
        Contractor contractor = new Contractor();
        contractor.setFirstName("Casey");
        contractor.setLastName("Builder");
        contractor.setEmail("casey@example.com");
        contractor.setId(42);
        when(schoolService.getSchoolByEmail("school@example.com")).thenReturn(school);
        when(schoolToContractorRepository.getContractorsNotAssignedToSchool(school)).thenReturn(Set.of(contractor));
        Set<ContractorDTO> result = service.getContractorsNotRegisteredToThisSchool("school@example.com");
        assertThat(result).hasSize(1);
        ContractorDTO dto = result.iterator().next();
        assertThat(dto.getFirstName()).isEqualTo("Casey");
        assertThat(dto.getLastName()).isEqualTo("Builder");
        assertThat(dto.getEmail()).isEqualTo("casey@example.com");
        assertThat(dto.getId()).isNull();
        assertThat(dto.getTrainees()).isNull();
        verify(schoolToContractorRepository).getContractorsNotAssignedToSchool(school);
    }

    @Test
    void returnsEmptySetWhenNoContractorsAvailable() throws Exception {
        School school = new School();
        when(schoolService.getSchoolByEmail("school@example.com")).thenReturn(school);
        when(schoolToContractorRepository.getContractorsNotAssignedToSchool(school)).thenReturn(Set.of());
        assertThat(service.getContractorsNotRegisteredToThisSchool("school@example.com")).isEmpty();
    }

    @Test
    void missingSchoolDoesNotQueryRelationships() throws Exception {
        SchoolException failure = new SchoolException("School.NOT_FOUND");
        when(schoolService.getSchoolByEmail("missing@example.com")).thenThrow(failure);
        assertThatThrownBy(() -> service.getContractorsNotRegisteredToThisSchool("missing@example.com"))
                .isSameAs(failure);
        verifyNoInteractions(schoolToContractorRepository);
    }
}
