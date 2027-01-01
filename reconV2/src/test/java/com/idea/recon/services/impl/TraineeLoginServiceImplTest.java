package com.idea.recon.services.impl;

import java.util.Optional;
import com.idea.recon.entities.TraineeLogin;
import com.idea.recon.repositories.TraineeLoginRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeLoginServiceImplTest {
    @Mock TraineeLoginRepository traineeLoginRepository;
    @InjectMocks TraineeLoginServiceImpl service;

    @Test
    void acceptsMatchingPassword() {
        TraineeLogin login = new TraineeLogin();
        login.setPassword("correct");
        when(traineeLoginRepository.getTraineeLoginByUserId(7L)).thenReturn(Optional.of(login));
        assertThat(service.validateUserLogin(7L, "correct")).isEqualTo("Login Succussful");
    }

    @Test
    void rejectsIncorrectPassword() {
        TraineeLogin login = new TraineeLogin();
        login.setPassword("correct");
        when(traineeLoginRepository.getTraineeLoginByUserId(7L)).thenReturn(Optional.of(login));
        assertThat(service.validateUserLogin(7L, "wrong")).isEqualTo("Incorrect Password for given Id");
    }

    @Test
    void handlesMissingUser() {
        when(traineeLoginRepository.getTraineeLoginByUserId(7L)).thenReturn(Optional.empty());
        assertThat(service.validateUserLogin(7L, "anything")).isEqualTo("No User Found with given ID");
    }
}
