package parking;

import java.util.LinkedList;
import java.util.Queue;
/**
 * Dispositivo de control del parking. Es el objeto que comparten todos los
 * coches (hilos): decide quién entra, qué plaza se le da y quién espera.
 *
 * Los coches entran en el mismo orden en el que llegaron, así que ninguno
 * se queda esperando para siempre (no hay inanición).
 */
public class ControlAcceso {

    /** Una casilla por plaza: null = libre; si no, el nombre del coche que la ocupa. */
    private final String[] plazas;

    /** Número de plazas libres en este momento. */
    private int plazasLibres;

    /** Coches que esperan en la entrada, por orden de llegada. */
    private final Queue<Thread> cola = new LinkedList<>();

    /**
     * @param numPlazas número de plazas del parking (mínimo 1)
     */
    public ControlAcceso(int numPlazas) {
        if (numPlazas < 1) {
            throw new IllegalArgumentException("El parking debe tener al menos 1 plaza");
        }
        plazas = new String[numPlazas];
        plazasLibres = numPlazas;
    }

    /**
     * Lo llama un coche cuando quiere entrar. Si no puede, se queda esperando.
     *
     * @param coche nombre del coche
     * @return número de la plaza asignada (de 1 a numPlazas)
     * @throws InterruptedException si se interrumpe el hilo mientras espera
     */
    public synchronized int entrar(String coche) throws InterruptedException {
        Thread yo = Thread.currentThread();

        // 1. Me pongo al final de la cola
        cola.add(yo);
        System.out.println(coche + " llega a la entrada");

        // 2. Espero mientras no haya plazas o no sea el primero de la cola
        try {
            while (plazasLibres == 0 || cola.peek() != yo) {
                wait();
            }
        } catch (InterruptedException e) {
            // Me voy sin entrar: dejo la cola para no bloquear a los de detrás
            cola.remove(yo);
            notifyAll();
            throw e;
        }

        // 3. Es mi turno: salgo de la cola y ocupo una plaza
        cola.remove();
        int posicion = buscarPlazaLibre();
        plazas[posicion] = coche;
        plazasLibres--;
        int numeroPlaza = posicion + 1;
        System.out.println("  --> " + coche + " ENTRA en la plaza " + numeroPlaza
                + " (libres: " + plazasLibres + ")");

        // 4. Aviso: ahora hay otro primero en la cola y quizá queden plazas
        notifyAll();
        return numeroPlaza;
    }

    /**
     * Lo llama un coche al salir, indicando la plaza que tenía asignada.
     *
     * @param coche       nombre del coche
     * @param numeroPlaza plaza que le devolvió entrar()
     */
    public synchronized void salir(String coche, int numeroPlaza) {
        if (numeroPlaza < 1 || numeroPlaza > plazas.length
                || !coche.equals(plazas[numeroPlaza - 1])) {
            throw new IllegalArgumentException(coche + " no ocupa la plaza " + numeroPlaza);
        }

        plazas[numeroPlaza - 1] = null;
        plazasLibres++;
        System.out.println("  <-- " + coche + " SALE de la plaza " + numeroPlaza
                + " (libres: " + plazasLibres + ")");

        // Despierto a los coches que esperan para que vuelvan a comprobar
        notifyAll();
    }

    /** @return número de plazas libres ahora mismo */
    public synchronized int getPlazasLibres() {
        return plazasLibres;
    }

    /** Solo se llama desde entrar(), cuando ya sabemos que hay alguna libre. */
    private int buscarPlazaLibre() {
        for (int i = 0; i < plazas.length; i++) {
            if (plazas[i] == null) {
                return i;
            }
        }
        throw new IllegalStateException("No hay plazas libres");
    }
}
