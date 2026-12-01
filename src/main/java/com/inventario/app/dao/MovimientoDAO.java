package com.inventario.app.dao;

import com.inventario.app.conexion.ConexionMongoDB;
import com.inventario.app.modelos.Movimiento;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

public class MovimientoDAO {

    private MongoCollection<Document> obtenerColeccion() {
        MongoDatabase db = ConexionMongoDB.getDatabase();
        return db.getCollection("movimientos");
    }

    public void registrar(Movimiento mov) {
        if (mov == null) {
            return;
        }
        Document doc = new Document("codigoProducto", mov.getCodigoProducto())
                .append("nombreProducto", mov.getNombreProducto())
                .append("tipo", mov.getTipo())
                .append("cantidad", mov.getCantidad())
                .append("stockAnterior", mov.getStockAnterior())
                .append("stockNuevo", mov.getStockNuevo())
                .append("usuario", mov.getUsuario())
                .append("motivo", mov.getMotivo())
                .append("fechaHora", mov.getFechaHora());
        obtenerColeccion().insertOne(doc);
    }

    public List<Movimiento> listarTodos() {
        return obtenerRecientes(0);
    }

    public List<Movimiento> obtenerRecientes(int limite) {
        List<Movimiento> lista = new ArrayList<>();
        var consulta = obtenerColeccion().find().sort(Sorts.descending("_id"));
        if (limite > 0) {
            consulta = consulta.limit(limite);
        }
        for (Document doc : consulta) {
            Movimiento m = documentAMovimiento(doc);
            if (m != null) {
                lista.add(m);
            }
        }
        return lista;
    }

    public List<Movimiento> buscarPorProducto(String codigoProducto) {
        List<Movimiento> lista = new ArrayList<>();
        if (codigoProducto == null || codigoProducto.trim().isEmpty()) {
            return lista;
        }
        Bson filtro = Filters.eq("codigoProducto", codigoProducto.trim().toUpperCase());
        for (Document doc : obtenerColeccion().find(filtro).sort(Sorts.descending("_id"))) {
            Movimiento m = documentAMovimiento(doc);
            if (m != null) {
                lista.add(m);
            }
        }
        return lista;
    }

    public List<Movimiento> buscarPorTipo(String tipo) {
        List<Movimiento> lista = new ArrayList<>();
        if (tipo == null || tipo.trim().isEmpty() || tipo.equalsIgnoreCase("TODOS")) {
            return listarTodos();
        }
        Bson filtro = Filters.eq("tipo", tipo.trim().toUpperCase());
        for (Document doc : obtenerColeccion().find(filtro).sort(Sorts.descending("_id"))) {
            Movimiento m = documentAMovimiento(doc);
            if (m != null) {
                lista.add(m);
            }
        }
        return lista;
    }

    private Movimiento documentAMovimiento(Document doc) {
        if (doc == null) {
            return null;
        }
        Movimiento m = new Movimiento();
        ObjectId oid = doc.getObjectId("_id");
        if (oid != null) {
            m.setId(oid.toHexString());
        }
        m.setCodigoProducto(doc.getString("codigoProducto"));
        m.setNombreProducto(doc.getString("nombreProducto"));
        m.setTipo(doc.getString("tipo"));
        m.setCantidad(doc.getInteger("cantidad", 0));
        m.setStockAnterior(doc.getInteger("stockAnterior", 0));
        m.setStockNuevo(doc.getInteger("stockNuevo", 0));
        m.setUsuario(doc.getString("usuario"));
        m.setMotivo(doc.getString("motivo"));
        m.setFechaHora(doc.getString("fechaHora"));
        return m;
    }
}