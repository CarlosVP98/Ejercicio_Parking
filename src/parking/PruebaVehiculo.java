package parking;

/**
 * Prueba rápida de la Parte 2: lanza varios hilos {@link Vehiculo} sobre un
 * {@link ControlAcceso}, los deja rodar unos segundos y comprueba una parada
 * limpia dejando todas las plazas libres.
 */
public class PruebaVehiculo {

    public static void main(String[] args) {
        int numPlazas = 2;
        int numCoches = 5;

        ControlAcceso control = new ControlAcceso(numPlazas);
        Vehiculo[] vehiculos = new Vehiculo[numCoches];
        Thread[] hilos = new Thread[numCoches];

        // 1. Crear y arrancar los hilos
        for (int i = 0; i < numCoches; i++) {
            String nombre = "Coche " + (i + 1);
            vehiculos[i] = new Vehiculo(nombre, control, 200, 700, 300, 900);
            hilos[i] = new Thread(vehiculos[i], nombre);
            hilos[i].start();
        }

        try {
            // 2. Dejar que se produzca contención y cola FIFO
            Thread.sleep(4000);

            // 3. Pedir parada suave y dar margen para que salgan los aparcados
            for (Vehiculo v : vehiculos) {
                v.detener();
            }
            Thread.sleep(1500);

            // 4. Interrumpir los que sigan esperando en la cola o durmiendo fuera
            for (int i = 0; i < hilos.length; i++) {
                if (hilos[i].isAlive()) {
                    hilos[i].interrupt();
                }
            }

            // 5. Esperar a que todos terminen
            for (Thread h : hilos) {
                h.join(3000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 6. Comprobar estado final
        for (Vehiculo v : vehiculos) {
            System.out.println(v.getNombre() + " -> estado=" + v.getEstado()
                    + ", plaza=" + v.getPlazaActual());
        }
        System.out.println("Fin. Plazas libres: " + control.getPlazasLibres()
                + " (deben ser " + numPlazas + ")");
    }
}