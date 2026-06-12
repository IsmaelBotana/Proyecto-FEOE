package com.mycompany.proyectofeoe;

import java.io.IOException;
import javafx.application.Platform;
import javafx.fxml.FXML;


public class MenuController {
    
    @FXML
    private void entrarEnInsertarIP() throws IOException {
        App.setRoot("InsertarIp");
    }
    
    @FXML
    private void entrarEnEncontrarIPPorID() throws IOException {
       App.setRoot("EncontrarIPPorID");
    }
    
    @FXML
    private void entrarEnActualizarIPPorID() throws IOException {
       App.setRoot("ActualizarIPPorID");
    }
    
    @FXML
    private void entrarEnBorrarIPPorID() throws IOException {
       App.setRoot("BorrarIPPorID");
    }
    
    @FXML
    private void entrarEnListaDeTodosLosIPs() throws IOException {
       App.setRoot("ListaDeTodosLosIPs");
    }
    
    @FXML
    private void entrarEnBuscarIPPorPatron() throws IOException {
       App.setRoot("BuscarIPPorPatron");
    }
    
    @FXML
    private void entrarEnElegirTabla() throws IOException {
       App.setRoot("ElegirTabla");
    }
    
    @FXML
    private void salirDelPrograma() throws IOException {
       Platform.exit();
    }
}
