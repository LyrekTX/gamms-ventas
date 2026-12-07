package com.gamms.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "VENTAS")
public class Venta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @Column(name = "fecha_venta", nullable = false)
    private LocalDateTime fechaVenta;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "impuesto", nullable = false, precision = 10, scale = 2)
    private BigDecimal impuesto = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado = "REGISTRADA";

    @Column(name = "referencia_web", length = 36, unique = true)
    private String referenciaWeb;
    @Column(name = "tipo_entrega", length = 12)
    private String tipoEntrega;
    @Column(name = "direccion_entrega", length = 200)
    private String direccionEntrega;
    @Column(name = "distrito_entrega", length = 100)
    private String distritoEntrega;
    @Column(name = "referencia_entrega", length = 160)
    private String referenciaEntrega;
    @Column(name = "telefono_contacto", length = 20)
    private String telefonoContacto;
    @Column(name = "metodo_pago", length = 20)
    private String metodoPago;
    @Column(name = "costo_envio", nullable = false, precision = 10, scale = 2)
    private BigDecimal costoEnvio = BigDecimal.ZERO;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleVenta> detalles = new ArrayList<>();

    public Venta() {}

    public Venta(Usuario usuario, Cliente cliente, List<DetalleVenta> detalles) {
        this.usuario = usuario;
        this.cliente = cliente;
        setDetalles(detalles);
        this.fechaVenta = LocalDateTime.now();
        recalcularTotales();
    }

    @PrePersist
    @PreUpdate
    void recalcularTotales() {
        if (fechaVenta == null) fechaVenta = LocalDateTime.now();
        subtotal = detalles.stream().map(DetalleVenta::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (impuesto == null) impuesto = BigDecimal.ZERO;
        if (costoEnvio == null) costoEnvio = BigDecimal.ZERO;
        total = subtotal.add(impuesto).add(costoEnvio);
    }

    public void setDetalles(List<DetalleVenta> detalles) {
        this.detalles.clear();
        if (detalles != null) {
            for (DetalleVenta detalle : detalles) {
                detalle.setVenta(this);
                this.detalles.add(detalle);
            }
        }
        recalcularTotales();
    }

    public Integer getId() { return id; }
    public LocalDate getFecha() { return fechaVenta == null ? null : fechaVenta.toLocalDate(); }
    public LocalDateTime getFechaVenta() { return fechaVenta; }
    public Usuario getUsuario() { return usuario; }
    public Cliente getCliente() { return cliente; }
    public List<DetalleVenta> getDetalles() { return detalles; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getImpuesto() { return impuesto; }
    public BigDecimal getTotal() { return total; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getReferenciaWeb() { return referenciaWeb; }
    public void setReferenciaWeb(String v) { referenciaWeb = v; }
    public String getTipoEntrega() { return tipoEntrega; }
    public void setTipoEntrega(String v) { tipoEntrega = v; }
    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String v) { direccionEntrega = v; }
    public String getDistritoEntrega() { return distritoEntrega; }
    public void setDistritoEntrega(String v) { distritoEntrega = v; }
    public String getReferenciaEntrega() { return referenciaEntrega; }
    public void setReferenciaEntrega(String v) { referenciaEntrega = v; }
    public String getTelefonoContacto() { return telefonoContacto; }
    public void setTelefonoContacto(String v) { telefonoContacto = v; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String v) { metodoPago = v; }
    public BigDecimal getCostoEnvio() { return costoEnvio; }
    public void setCostoEnvio(BigDecimal v) { costoEnvio = v; recalcularTotales(); }
}
