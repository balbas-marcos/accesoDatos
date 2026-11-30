package com.gasolinera.service;

import com.gasolinera.common.ILeerEscribir;
import com.gasolinera.model.Pago;

import java.util.List;

public class PagoGestion implements ILeerEscribir<Pago> {
    ILeerEscribir manejador;

    public PagoGestion(ILeerEscribir manejador) {
        this.manejador = manejador;
    }

    @Override
    public void guardar(Pago pago) {
        manejador.guardar(pago);
    }

    @Override
    public List<Pago> cargarTodos() {
        return manejador.cargarTodos();
    }

    @Override
    public <T> void ultimoID(T elemento) {

    }

    public byte ultimoID() {
        int id_max = 0;
        List<Pago> pagos = manejador.cargarTodos();
        for (Pago p : pagos) {
            if (p.getID() >= id_max) {
                id_max = p.getID();
            }
        }
        return (byte) id_max;
    }
}
