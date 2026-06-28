package com.example.laboratorio2hogwart.service.impl;

import com.example.laboratorio2hogwart.domain.entity.Wizard;
import com.example.laboratorio2hogwart.repository.WizardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de WizardServiceImpl.
 *
 * Aislamiento estricto de capas: WizardRepository se simula completamente con @Mock.
 * No se levanta contexto de Spring (sin @SpringBootTest) ni base de datos real/H2.
 * Cada prueba valida un comportamiento de negocio real, no operaciones triviales.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WizardServiceImpl - Pruebas unitarias con Mockito")
class WizardServiceImplTest {

    @Mock
    private WizardRepository wizardRepository;

    @InjectMocks
    private WizardServiceImpl wizardService;

    private UUID wizardId;
    private Wizard existingWizard;

    @BeforeEach
    void setUp() {
        wizardId = UUID.randomUUID();
        existingWizard = Wizard.builder()
                .id(wizardId)
                .name("Tom Riddle")
                .house("Slytherin")
                .patronus(null)
                .isDeathEater(false)
                .build();
    }

    @Test
    @DisplayName("createWizard debe delegar el guardado al repositorio")
    void createWizard_ShouldCallRepositorySave() {
        Wizard newWizard = Wizard.builder()
                .name("Harry Potter")
                .house("Gryffindor")
                .patronus("Stag")
                .isDeathEater(false)
                .build();

        wizardService.createWizard(newWizard);

        verify(wizardRepository, times(1)).save(newWizard);
    }

    @Test
    @DisplayName("getAllWizards debe retornar exactamente lo que entrega el repositorio")
    void getAllWizards_ShouldReturnAllWizardsFromRepository() {
        Wizard hermione = Wizard.builder().id(UUID.randomUUID()).name("Hermione Granger").house("Gryffindor").build();
        List<Wizard> mockedList = List.of(existingWizard, hermione);
        when(wizardRepository.findAll()).thenReturn(mockedList);

        List<Wizard> result = wizardService.getAllWizards();

        assertThat(result).hasSize(2).containsExactlyElementsOf(mockedList);
        verify(wizardRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("getDeathEaters debe consultar el repositorio filtrando por isDeathEater = true")
    void getDeathEaters_ShouldQueryRepositoryWithTrueFlag() {
        Wizard deathEater = Wizard.builder().id(UUID.randomUUID()).name("Bellatrix Lestrange").isDeathEater(true).build();
        when(wizardRepository.findByIsDeathEater(true)).thenReturn(List.of(deathEater));

        List<Wizard> result = wizardService.getDeathEaters();

        assertThat(result).containsExactly(deathEater);
        verify(wizardRepository).findByIsDeathEater(true);
    }

    @Test
    @DisplayName("getByPatronus debe delegar la búsqueda exacta al repositorio")
    void getByPatronus_ShouldReturnMatchingWizards() {
        Wizard withStag = Wizard.builder().id(UUID.randomUUID()).name("Harry Potter").patronus("Stag").build();
        when(wizardRepository.findByPatronus("Stag")).thenReturn(List.of(withStag));

        List<Wizard> result = wizardService.getByPatronus("Stag");

        assertThat(result).containsExactly(withStag);
        verify(wizardRepository).findByPatronus("Stag");
    }

    @Test
    @DisplayName("updateWizard debe fusionar los nuevos datos sobre el mago existente y persistirlo")
    void updateWizard_WhenWizardExists_ShouldMergeFieldsAndSave() {
        Wizard incomingChanges = Wizard.builder()
                .name("Lord Voldemort")
                .house("Slytherin")
                .patronus("None")
                .isDeathEater(true)
                .build();

        when(wizardRepository.findById(wizardId)).thenReturn(Optional.of(existingWizard));

        wizardService.updateWizard(wizardId, incomingChanges);

        ArgumentCaptor<Wizard> captor = ArgumentCaptor.forClass(Wizard.class);
        verify(wizardRepository).save(captor.capture());

        Wizard saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(wizardId); // el id original se conserva
        assertThat(saved.getName()).isEqualTo("Lord Voldemort");
        assertThat(saved.getHouse()).isEqualTo("Slytherin");
        assertThat(saved.getPatronus()).isEqualTo("None");
        assertThat(saved.getIsDeathEater()).isTrue();
    }

    @Test
    @DisplayName("updateWizard debe lanzar excepción si el mago no existe y nunca debe guardar")
    void updateWizard_WhenWizardDoesNotExist_ShouldThrowAndNeverSave() {
        when(wizardRepository.findById(wizardId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> wizardService.updateWizard(wizardId, existingWizard));

        verify(wizardRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteWizard debe delegar la eliminación por id al repositorio")
    void deleteWizard_ShouldCallRepositoryDeleteById() {
        wizardService.deleteWizard(wizardId);

        verify(wizardRepository, times(1)).deleteById(wizardId);
    }
}

