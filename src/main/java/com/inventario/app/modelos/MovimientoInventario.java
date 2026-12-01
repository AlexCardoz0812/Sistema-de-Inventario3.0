package com.inventario.app.modelos;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MovimientoInventario {

    public static final String TIPO_ENTRADA = "ENTRADA";
    public static final String TIPO_SALIDA = "SALIDA";
    public static final String TIPO_AJUSTE = "AJUSTE";

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String codigoProducto;
    private String nombreProducto;
    private String tipo;
    private int cantidadAnterior;
    private int cantidadNueva;
    private int diferencia;
    private String usuario;
    private String observacion;
    private LocalDateTime fechaHora;

    public MovimientoInventario() {
        this.fechaHora = LocalDateTime.now();
        this.tipo = TIPO_AJUSTE;
        this.usuario = "SISTEMA";
        this.observacion = "";
    }

    public MovimientoInventario(String codigoProducto, String nombreProducto, String tipo,
                                int cantidadAnterior, int cantidadNueva, String usuario,
                                String observacion, LocalDateTime fechaHora) {
        this.codigoProducto = (codigoProducto != null) ? codigoProducto.trim().toUpperCase() : "";
        this.nombreProducto = (nombreProducto != null) ? nombreProducto.trim() : "";
        this.tipo = normalizarTipo(tipo);
        this.cantidadAnterior = Math.max(0, cantidadAnterior);
        this.cantidadNueva = Math.max(0, cantidadNueva);
        this.diferencia = this.cantidadNueva - this.cantidadAnterior;
        this.usuario = (usuario != null && !usuario.trim().isEmpty()) ? usuario.trim() : "SISTEMA";
        this.observacion = (observacion != null) ? observacion.trim() : "";
        this.fechaHora = (fechaHora != null) ? fechaHora : LocalDateTime.now();
    }

    public static String normalizarTipo(String tipo) {
        if (tipo == null) {
            return TIPO_AJUSTE;
        }
        String limpio = tipo.trim().toUpperCase();
        switch (limpio) {
            case TIPO_ENTRADA:
            case "IN":
            case "INGRESO":
                return TIPO_ENTRADA;
            case TIPO_SALIDA:
            case "OUT":
            case "EGRESO":
                return TIPO_SALIDA;
            default:
                return TIPO_AJUSTE;
        }
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public void setCodigoProducto(String codigoProducto) {
        this.codigoProducto = (codigoProducto != null) ? codigoProducto.trim().toUpperCase() : "";
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = (nombreProducto != null) ? nombreProducto.trim() : "";
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = normalizarTipo(tipo);
    }

    public int getCantidadAnterior() {
        return cantidadAnterior;
    }

    public void setCantidadAnterior(int cantidadAnterior) {
        this.cantidadAnterior = Math.max(0, cantidadAnterior);
        this.diferencia = this.cantidadNueva - this.cantidadAnterior;
    }

    public int getCantidadNueva() {
        return cantidadNueva;
    }

    public void setCantidadNueva(int cantidadNueva) {
        this.cantidadNueva = Math.max(0, cantidadNueva);
        this.diferencia = this.cantidadNueva - this.cantidadAnterior;
    }

    public int getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(int diferencia) {
        this.diferencia = diferencia;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = (usuario != null && !usuario.trim().isEmpty()) ? usuario.trim() : "SISTEMA";
    }

    public String getObservacion() {
        return observacion;
    }

    public void setObservacion(String observacion) {
        this.observacion = (observacion != null) ? observacion.trim() : "";
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = (fechaHora != null) ? fechaHora : LocalDateTime.now();
    }

    public String getFechaHoraFormateada() {
        return (fechaHora != null) ? fechaHora.format(FORMATO_FECHA) : "";
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) | %s: %d -> %d (%+d) | Usuario: %s",
                getFechaHoraFormateada(), codigoProducto, nombreProducto,
                tipo, cantidadAnterior, cantidadNueva, diferencia, usuario);
    }
}