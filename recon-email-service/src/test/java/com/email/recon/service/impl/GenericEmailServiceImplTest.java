package com.email.recon.service.impl;

import com.amazonaws.AmazonClientException;
import com.amazonaws.AmazonServiceException;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.model.*;
import com.email.recon.DTO.ContractorAndTraineeCorrespondenceDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenericEmailServiceImplTest {
    @Mock AmazonSimpleEmailService awsSes;
    @InjectMocks GenericEmailServiceImpl service;

    private ContractorAndTraineeCorrespondenceDTO correspondence() {
        return ContractorAndTraineeCorrespondenceDTO.builder()
                .contractorName("Casey Builder").contractorEmail("contractor@example.com")
                .traineeName("Taylor Student").traineeEmail("trainee@example.com").build();
    }

    @Test
    void sendsAssignmentToBothRecipientsWithCorrectContent() {
        when(awsSes.listVerifiedEmailAddresses()).thenReturn(new ListVerifiedEmailAddressesResult()
                .withVerifiedEmailAddresses("contractor@example.com", "trainee@example.com"));
        when(awsSes.sendEmail(any(SendEmailRequest.class)))
                .thenReturn(new SendEmailResult().withMessageId("contractor-id"),
                        new SendEmailResult().withMessageId("trainee-id"));

        assertThat(service.sendAssigendTraineeToContractor(correspondence()))
                .isEqualTo("Email(s) sent! Message ID for contractor: contractor-id, Message ID for Trainee: trainee-id");
        ArgumentCaptor<SendEmailRequest> requests = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(awsSes, times(2)).sendEmail(requests.capture());
        SendEmailRequest contractor = requests.getAllValues().get(0);
        assertThat(contractor.getDestination().getToAddresses()).containsExactly("contractor@example.com");
        assertThat(contractor.getMessage().getSubject().getData()).isEqualTo("Trainee Taylor Student Added");
        assertThat(contractor.getMessage().getBody().getText().getData()).contains("trainee@example.com");
        SendEmailRequest trainee = requests.getAllValues().get(1);
        assertThat(trainee.getDestination().getToAddresses()).containsExactly("trainee@example.com");
        assertThat(trainee.getSource()).isEqualTo("contractor@example.com");
        assertThat(trainee.getMessage().getSubject().getData()).isEqualTo("Assigned to Contractor: Casey Builder");
        assertThat(trainee.getMessage().getBody().getText().getData()).contains("contractor@example.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {"contractor@example.com", "trainee@example.com", "unrelated@example.com"})
    void doesNotSendWhenEitherRecipientIsUnverified(String verified) {
        when(awsSes.listVerifiedEmailAddresses()).thenReturn(
                new ListVerifiedEmailAddressesResult().withVerifiedEmailAddresses(verified));
        assertThat(service.sendAssigendTraineeToContractor(correspondence()))
                .isEqualTo("One or both emails are not verified");
        verify(awsSes, never()).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void returnsClientFailureWithoutSending() {
        when(awsSes.listVerifiedEmailAddresses()).thenThrow(new AmazonClientException("offline"));
        assertThat(service.sendAssigendTraineeToContractor(correspondence())).isEqualTo("offline");
        verify(awsSes, never()).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void stopsAfterFirstSendFails() {
        when(awsSes.listVerifiedEmailAddresses()).thenReturn(new ListVerifiedEmailAddressesResult()
                .withVerifiedEmailAddresses("contractor@example.com", "trainee@example.com"));
        AmazonServiceException failure = new AmazonServiceException("rejected");
        when(awsSes.sendEmail(any(SendEmailRequest.class))).thenThrow(failure);
        assertThat(service.sendAssigendTraineeToContractor(correspondence())).isEqualTo(failure.getMessage());
        verify(awsSes).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void recognizesAlreadyVerifiedAddress() {
        when(awsSes.listVerifiedEmailAddresses()).thenReturn(
                new ListVerifiedEmailAddressesResult().withVerifiedEmailAddresses("trainee@example.com"));
        assertThat(service.verifyEmailAddress("trainee@example.com"))
                .isEqualTo("Already verified: trainee@example.com");
        verify(awsSes).listVerifiedEmailAddresses();
        verifyNoMoreInteractions(awsSes);
    }

    @Test
    void returnsVerificationLookupFailure() {
        when(awsSes.listVerifiedEmailAddresses()).thenThrow(new AmazonClientException("unavailable"));
        assertThat(service.verifyEmailAddress("trainee@example.com")).isEqualTo("unavailable");
    }
}
