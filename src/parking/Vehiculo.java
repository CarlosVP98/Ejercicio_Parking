package parking;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Modelo del ciclo de vida de un vehículo (Parte 2). Cada instancia representa
 * el comportamiento de un hilo que entra, espera, aparca y sale indefinidamente
 * hasta que se solicita su parada.
 */
public class Vehiculo implements Runnable {

    /** Posibles estados del vehículo durante su ejecución. */
    public enum Estado {
        FUERA,
        ESPERANDO_ENTRADA,
        APARCADO,
        SALIENDO,
        DETENIDO
    }

    /** Nombre identificador del coche (debe coincidir con el usado en ControlAcceso). */
    private final String nombre;

    /** Dispositivo de control compartido para solicitar y liberar plazas. */
    private final ControlAcceso control;

    /** Rango de espera fuera del parking, en milisegundos. */
    private final long minTiempoFueraMs;
    private final long maxTiempoFueraMs;

    /** Rango de estancia dentro del parking, en milisegundos. */
    private final long minTiempoDentroMs;
    private final long maxTiempoDentroMs;

    /** Cerrojo interno para sincronizar el estado de parada y los datos visibles. */
    private final Object lock = new Object();

    /** Indica si el vehículo debe seguir intentando nuevos ciclos. */
    private boolean ejecutando = true;

    private Estado estado = Estado.FUERA;
    private Integer plazaActual = null;

    /**
     * @param nombre            identificador del coche
     * @param control           control de acceso del parking
     * @param minTiempoFueraMs  espera mínima fuera (ms)
     * @param maxTiempoFueraMs  espera máxima fuera (ms)
     * @param minTiempoDentroMs estancia mínima dentro (ms)
     * @param maxTiempoDentroMs estancia máxima dentro (ms)
     */
    public Vehiculo(
            String nombre,
            ControlAcceso control,
            long minTiempoFueraMs,
            long maxTiempoFueraMs,
            long minTiempoDentroMs,
            long maxTiempoDentroMs) {
        this.nombre = Objects.requireNonNull(nombre, "El nombre no puede ser nulo");
        this.control = Objects.requireNonNull(control, "El control no puede ser nulo");
        validarRango(minTiempoFueraMs, maxTiempoFueraMs, "fuera");
        validarRango(minTiempoDentroMs, maxTiempoDentroMs, "dentro");
        this.minTiempoFueraMs = minTiempoFueraMs;
        this.maxTiempoFueraMs = maxTiempoFueraMs;
        this.minTiempoDentroMs = minTiempoDentroMs;
        this.maxTiempoDentroMs = maxTiempoDentroMs;
    }

    /** Solicita una parada suave: no volverá a iniciar nuevos ciclos. */
    public void detener() {
        synchronized (lock) {
            ejecutando = false;
        }
    }

    /** @return nombre del coche */
    public String getNombre() {
        return nombre;
    }

    /** @return estado actual del coche */
    public Estado getEstado() {
        synchronized (lock) {
            return estado;
        }
    }

    /** @return plaza ocupada ahora mismo, o null si está fuera */
    public Integer getPlazaActual() {
        synchronized (lock) {
            return plazaActual;
        }
    }

    @Override
    public void run() {
        try {
            while (isEjecutando() && !Thread.currentThread().isInterrupted()) {
                // 1. Espero un tiempo aleatorio fuera antes de volver a intentarlo
                setEstado(Estado.FUERA);
                dormirAleatorio(minTiempoFueraMs, maxTiempoFueraMs);
                if (!isEjecutando() || Thread.currentThread().isInterrupted()) {
                    break;
                }

                // 2. Pido plaza (se bloquea hasta que haya hueco y me toque)
                setEstado(Estado.ESPERANDO_ENTRADA);
                int plaza = control.entrar(nombre);
                setPlazaActual(plaza);

                // 3. Permanezco aparcado y libero siempre la plaza al salir
                try {
                    setEstado(Estado.APARCADO);
                    dormirAleatorio(minTiempoDentroMs, maxTiempoDentroMs);
                } finally {
                    setEstado(Estado.SALIENDO);
                    Integer plazaALiberar = tomarYLimpiarPlaza();
                    if (plazaALiberar != null) {
                        control.salir(nombre, plazaALiberar);
                    }
                }
            }
        } catch (InterruptedException e) {
            // Restauro la marca de interrupción para que el llamador sepa que se cortó
            Thread.currentThread().interrupt();
        } finally {
            setEstado(Estado.DETENIDO);
        }
    }

    private boolean isEjecutando() {
        synchronized (lock) {
            return ejecutando;
        }
    }

    private void setEstado(Estado nuevoEstado) {
        synchronized (lock) {
            this.estado = nuevoEstado;
        }
    }

    private void setPlazaActual(Integer plaza) {
        synchronized (lock) {
            this.plazaActual = plaza;
        }
    }

    private Integer tomarYLimpiarPlaza() {
        synchronized (lock) {
            Integer actual = this.plazaActual;
            this.plazaActual = null;
            return actual;
        }
    }

    /** Duerme un valor aleatorio dentro de [minMs, maxMs]. */
    private void dormirAleatorio(long minMs, long maxMs) throws InterruptedException {
        if (maxMs <= 0) {
            return;
        }
        long espera = (minMs == maxMs)
                ? minMs
                : ThreadLocalRandom.current().nextLong(minMs, maxMs + 1);
        Thread.sleep(espera);
    }

    /** Comprueba que el rango de tiempos sea válido. */
    private static void validarRango(long minMs, long maxMs, String contexto) {
        if (minMs < 0 || maxMs < minMs) {
            throw new IllegalArgumentException("Rango de tiempos inválido para " + contexto);
        }
    }
}