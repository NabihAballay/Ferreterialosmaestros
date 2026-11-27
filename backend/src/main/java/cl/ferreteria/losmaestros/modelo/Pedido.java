package cl.ferreteria.losmaestros.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pedidos")
@Getter
@Setter
@NoArgsConstructor
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @NotBlank
    @Size(max = 120)
    @Column(name = "nombre_contacto", nullable = false, length = 120)
    private String nombreContacto;

    @NotBlank
    @Email
    @Size(max = 180)
    @Column(name = "email_contacto", nullable = false, length = 180)
    private String emailContacto;

    @NotBlank
    @Size(max = 30)
    @Column(name = "telefono_contacto", nullable = false, length = 30)
    private String telefonoContacto;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_entrega", nullable = false, length = 20)
    private TipoEntrega tipoEntrega;

    @Size(max = 250)
    @Column(length = 250)
    private String direccion;

    @Size(max = 100)
    @Column(length = 100)
    private String comuna;

    @NotBlank
    @Size(max = 40)
    @Column(name = "forma_pago", nullable = false, length = 40)
    private String formaPago;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoPedido estado;

    @NotNull
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime fecha;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detalles = new ArrayList<>();

    public void agregarDetalle(DetallePedido detalle) {
        detalles.add(detalle);
        detalle.setPedido(this);
    }
}
