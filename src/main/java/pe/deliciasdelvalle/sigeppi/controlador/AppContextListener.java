package pe.deliciasdelvalle.sigeppi.controlador;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import pe.deliciasdelvalle.sigeppi.servicio.CorreoService;
import pe.deliciasdelvalle.sigeppi.util.ConexionBDSingleton;

/**
 * Al detener o redesplegar la aplicación (Run en NetBeans, deploy en Azure) cierra el pool de
 * conexiones. Sin esto cada redespliegue dejaba conexiones abiertas en la BD hasta agotarlas.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ConexionBDSingleton.cerrar();
        CorreoService.cerrar();
    }
}
