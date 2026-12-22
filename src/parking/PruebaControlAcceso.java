package parking;
/**
 * Prueba provisional de la Parte 1: 5 coches para 2 plazas.
 * Cada coche entra y sale 2 veces y el programa termina solo.
 * Los coches de verdad se hacen en la Parte 2.
 */
public class PruebaControlAcceso {
    public static void main(String[] args) {

        ControlAcceso control = new ControlAcceso(2);
        Thread[] coches = new Thread[5];

        for (int i = 0; i < coches.length; i++) {
            String nombre = "Coche " + (i + 1);
            coches[i] = new Thread(() -> usarParking(control, nombre));
            coches[i].start();
        }

        for (Thread coche : coches) {
            try {
                coche.join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        System.out.println("Fin. Plazas libres: " + control.getPlazasLibres() + " (deben ser 2)");
    }

    private static void usarParking(ControlAcceso control, String nombre) {
        try {
            for (int vuelta = 0; vuelta < 2; vuelta++) {
                int plaza = control.entrar(nombre);
                Thread.sleep((long) (Math.random() * 1000)); // aparcado
                control.salir(nombre, plaza);
                Thread.sleep((long) (Math.random() * 1000)); // fuera
            }
        } catch (InterruptedException e) {
            System.out.println(nombre + " interrumpido");
        }

    }
}
