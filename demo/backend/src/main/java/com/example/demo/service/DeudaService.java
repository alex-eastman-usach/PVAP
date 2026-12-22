package com.example.demo.service;

import com.example.demo.dto.ApiDtos.Deuda;
import com.example.demo.dto.ApiDtos.Movimiento;
import com.example.demo.entity.DeudaUsuario;
import com.example.demo.entity.MovimientoDeuda;
import com.example.demo.entity.RolUsuario;
import com.example.demo.entity.TipoMovimientoDeuda;
import com.example.demo.entity.Usuario;
import com.example.demo.repository.DeudaUsuarioRepository;
import com.example.demo.repository.MovimientoDeudaRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeudaService {
    private final DeudaUsuarioRepository deudas;
    private final MovimientoDeudaRepository movimientos;
    private final CuentasService cuentas;

    public DeudaService(DeudaUsuarioRepository deudas, MovimientoDeudaRepository movimientos,
                        CuentasService cuentas) {
        this.deudas = deudas;
        this.movimientos = movimientos;
        this.cuentas = cuentas;
    }

    @Transactional(readOnly = true)
    public Deuda detalle(String email) {
        Usuario cliente = exigirCliente(email);
        return deudas.findByUsuarioId(cliente.getId())
                .map(deuda -> construirDto(cliente.getId(), deuda))
                .orElseGet(() -> new Deuda(cliente.getId(), BigDecimal.ZERO, null, List.of()));
    }

    @Transactional
    public void registrarCargoContrato(Long usuarioId, Long contratoId, String codigoSeguimiento, BigDecimal monto) {
        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("El monto del cargo debe ser positivo");
        }
        DeudaUsuario deuda = deudas.bloquearOCrear(usuarioId);
        BigDecimal nuevoSaldo = deuda.getSaldoPendiente().add(monto);
        LocalDateTime ahora = LocalDateTime.now();
        deudas.actualizarSaldo(usuarioId, nuevoSaldo, ahora);
        registrarMovimiento(usuarioId, contratoId, TipoMovimientoDeuda.CARGO_CONTRATO, monto, nuevoSaldo,
                "Cargo por contrato " + codigoSeguimiento, ahora);
    }

    @Transactional
    public void registrarAjusteCancelacion(Long usuarioId, Long contratoId, String codigoSeguimiento, BigDecimal monto) {
        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("El monto del ajuste debe ser positivo");
        }
        DeudaUsuario deuda = deudas.bloquearOCrear(usuarioId);
        BigDecimal nuevoSaldo = deuda.getSaldoPendiente().subtract(monto);
        LocalDateTime ahora = LocalDateTime.now();
        deudas.actualizarSaldo(usuarioId, nuevoSaldo, ahora);
        registrarMovimiento(usuarioId, contratoId, TipoMovimientoDeuda.AJUSTE_CANCELACION, monto, nuevoSaldo,
                "Ajuste por cancelación de contrato " + codigoSeguimiento, ahora);
    }

    @Transactional
    public Deuda abonar(String email, BigDecimal monto) {
        Usuario cliente = exigirCliente(email);
        DeudaUsuario deuda = deudas.bloquearOCrear(cliente.getId());
        BigDecimal saldoActual = normalizar(deuda.getSaldoPendiente());
        if (saldoActual.signum() <= 0) {
            throw ApiException.conflicto("No tienes deuda pendiente para abonar");
        }
        if (monto == null || monto.signum() <= 0) {
            throw ApiException.invalido("El abono debe ser mayor a 0");
        }
        if (monto.compareTo(saldoActual) >= 0) {
            throw ApiException.invalido("El abono debe ser menor a la deuda actual. Para saldarla por completo usa 'Pagar todo'.");
        }
        BigDecimal nuevoSaldo = saldoActual.subtract(monto);
        LocalDateTime ahora = LocalDateTime.now();
        DeudaUsuario actualizada = deudas.actualizarSaldo(cliente.getId(), nuevoSaldo, ahora);
        registrarMovimiento(cliente.getId(), null, TipoMovimientoDeuda.ABONO, monto, nuevoSaldo,
                "Abono a deuda acumulada", ahora);
        return construirDto(cliente.getId(), actualizada);
    }

    @Transactional
    public Deuda pagarTodo(String email) {
        Usuario cliente = exigirCliente(email);
        DeudaUsuario deuda = deudas.bloquearOCrear(cliente.getId());
        BigDecimal saldoActual = normalizar(deuda.getSaldoPendiente());
        if (saldoActual.signum() <= 0) {
            throw ApiException.conflicto("No tienes deuda pendiente para pagar");
        }
        LocalDateTime ahora = LocalDateTime.now();
        DeudaUsuario actualizada = deudas.actualizarSaldo(cliente.getId(), BigDecimal.ZERO, ahora);
        registrarMovimiento(cliente.getId(), null, TipoMovimientoDeuda.PAGO_TOTAL, saldoActual, BigDecimal.ZERO,
                "Pago total de deuda", ahora);
        return construirDto(cliente.getId(), actualizada);
    }

    private void registrarMovimiento(Long usuarioId, Long contratoId, TipoMovimientoDeuda tipo,
                                     BigDecimal monto, BigDecimal saldoResultante, String detalle,
                                     LocalDateTime fecha) {
        MovimientoDeuda mov = new MovimientoDeuda();
        mov.setUsuarioId(usuarioId);
        mov.setContratoId(contratoId);
        mov.setTipo(tipo);
        mov.setMonto(monto);
        mov.setSaldoResultante(saldoResultante);
        mov.setDetalle(detalle);
        mov.setFecha(fecha);
        movimientos.save(mov);
    }

    private Usuario exigirCliente(String email) {
        Usuario usuario = cuentas.obtener(email);
        if (usuario.getRol() != RolUsuario.CLIENTE) {
            throw ApiException.prohibido();
        }
        return usuario;
    }

    private Deuda construirDto(Long usuarioId, DeudaUsuario deuda) {
        List<Movimiento> historial = movimientos.findByUsuarioIdOrderByIdDesc(usuarioId).stream()
                .map(m -> new Movimiento(m.getId(), m.getContratoId(), m.getTipo(),
                        normalizar(m.getMonto()), normalizar(m.getSaldoResultante()),
                        m.getDetalle(), m.getFecha()))
                .toList();
        return new Deuda(usuarioId, normalizar(deuda.getSaldoPendiente()), deuda.getActualizadoEn(), historial);
    }

    private static BigDecimal normalizar(BigDecimal valor) {
        if (valor == null) return BigDecimal.ZERO;
        BigDecimal limpio = valor.stripTrailingZeros();
        return limpio.scale() <= 0 ? limpio.setScale(0) : limpio;
    }
}
