package pe.odontocita.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Tomcat lo llama al desplegar y al detener la aplicación. */
@WebListener
public class InicioAplicacion implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent evento) {
        JPA.iniciar();
    }

    @Override
    public void contextDestroyed(ServletContextEvent evento) {
        JPA.cerrar();
    }
}
