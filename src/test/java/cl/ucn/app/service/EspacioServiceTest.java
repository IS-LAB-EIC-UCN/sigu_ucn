package cl.ucn.app.service;

import cl.ucn.app.model.Espacio;
import cl.ucn.app.repository.EspacioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EspacioServiceTest {

    @Mock
    private EspacioRepository espacioRepository;

    private EspacioService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EspacioService(espacioRepository);
    }

    @Test
    void listarDisponiblesDevuelveLasSalasDelRepositorio() {

        Espacio sala1 = mock(Espacio.class);
        Espacio sala2 = mock(Espacio.class);

        List<Espacio> esperadas = List.of(sala1, sala2);

        when(espacioRepository.findDisponibles())
                .thenReturn(esperadas);

        List<Espacio> resultado = servicio.listarDisponibles();

        assertEquals(esperadas, resultado);

        verify(espacioRepository).findDisponibles();
    }

    @Test
    void listarDisponiblesSinSalasDevuelveListaVacia() {

        when(espacioRepository.findDisponibles())
                .thenReturn(List.of());

        List<Espacio> resultado = servicio.listarDisponibles();

        assertTrue(resultado.isEmpty());

        verify(espacioRepository).findDisponibles();
    }
}