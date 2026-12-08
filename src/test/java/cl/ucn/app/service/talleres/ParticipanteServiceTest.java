package cl.ucn.app.service.talleres;

import cl.ucn.app.dto.talleres.NuevoParticipante;
import cl.ucn.app.exception.ReglaNegocioException;
import cl.ucn.app.repository.talleres.RegistroParticipanteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Prueba unitaria de ParticipanteService (RF1). */
@ExtendWith(MockitoExtension.class)
class ParticipanteServiceTest {

    @Mock
    private RegistroParticipanteRepository repository;

    @InjectMocks
    private ParticipanteService service;

    @Test
    @DisplayName("RF1: no se puede registrar un participante con un correo que ya existe (sin importar mayúsculas)")
    void registrarConCorreoExistenteLanzaExcepcion() {
        when(repository.existeCorreo("ana@sigu.cl")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> service.registrar(new NuevoParticipante("Ana Pérez", "  ANA@sigu.cl ", "secreta1")));

        assertTrue(ex.getMessage().contains("Ya existe"));
        verify(repository, never()).save(any());
    }
}
