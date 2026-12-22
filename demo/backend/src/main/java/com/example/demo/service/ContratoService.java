package com.example.demo.service;

import com.example.demo.dto.ApiDtos.*;
import com.example.demo.entity.*;
import com.example.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ContratoService {
    private final ContratoServicioRepository contratos;
    private final FormularioRecoleccionRepository formularios;
    private final DocumentoTributarioSimuladoRepository documentos;
    private final CuentasService cuentas;
    private final OfertaService oferta;
    private final DeudaService deudas;

    public ContratoService(ContratoServicioRepository contratos, FormularioRecoleccionRepository formularios,
                           DocumentoTributarioSimuladoRepository documentos, CuentasService cuentas,
                           OfertaService oferta, DeudaService deudas) {
        this.contratos = contratos;
        this.formularios = formularios;
        this.documentos = documentos;
        this.cuentas = cuentas;
        this.oferta = oferta;
        this.deudas = deudas;
    }

    @Transactional
    public Contrato crear(String email, CrearContrato entrada) {
        Usuario cliente = exigirRol(email, RolUsuario.CLIENTE);
        ServicioReciclaje servicio = oferta.activo(entrada.servicioId());
        Oferta reglas = oferta.dto(servicio);
        if (!reglas.material().equalsIgnoreCase(entrada.material().trim())) {
            throw ApiException.invalido("El material no corresponde al servicio");
        }
        String comuna = reglas.comunas().stream()
                .filter(c -> c.equalsIgnoreCase(entrada.comuna().trim()))
                .findFirst().orElseThrow(() -> ApiException.invalido("Comuna fuera de cobertura"));
        if (!reglas.frecuencias().contains(entrada.frecuencia())) {
            throw ApiException.invalido("Frecuencia no disponible");
        }
        CalculoTarifa.Montos montos;
        try {
            montos = CalculoTarifa.calcular(servicio.getPrecioBase(), servicio.getUnidadMedida(), entrada.pesoEstimadoKg());
        } catch (IllegalArgumentException ex) {
            throw ApiException.invalido(ex.getMessage());
        }

        boolean factura = entrada.tipoDocumento() == TipoDocumento.FACTURA_SIMULADA;
        if (factura && (vacio(entrada.rutReceptor()) || vacio(entrada.razonSocialReceptor()) || vacio(entrada.giro()))) {
            throw ApiException.invalido("La factura requiere RUT, razón social y giro");
        }
        if (factura && !entrada.rutReceptor().trim().matches("[0-9.]{1,12}-[0-9Kk]")) {
            throw ApiException.invalido("Ingresa el RUT ficticio con dígito verificador separado por guion");
        }
        FormularioRecoleccion formulario = new FormularioRecoleccion();
        formulario.setDireccionRetiro(entrada.direccionRetiro().trim());
        formulario.setComuna(comuna);
        formulario.setFechaPreferida(entrada.fechaPreferida());
        formulario.setFranjaHoraria(entrada.franjaHoraria().trim());
        formulario.setPesoEstimadoKg(entrada.pesoEstimadoKg().doubleValue());
        formulario.setFrecuencia(entrada.frecuencia());
        formulario.setObservaciones(entrada.observaciones());
        formularios.save(formulario);

        ContratoServicio contrato = new ContratoServicio();
        contrato.setCodigoSeguimiento("PVAP-" + UUID.randomUUID().toString().replace("-", ""));
        contrato.setCliente(cliente);
        contrato.setServicio(servicio);
        contrato.setFormulario(formulario);
        contrato.setMontoTotal(montos.total());
        contrato.setFechaAceptacionPolitica(LocalDateTime.now());
        contrato.setNombreServicioContratado(servicio.getNombre());
        contrato.setMaterialContratado(reglas.material());
        contrato.setTarifaAplicada(servicio.getPrecioBase());
        contrato.setUnidadAplicada(servicio.getUnidadMedida());
        contratos.save(contrato);

        DocumentoTributarioSimulado documento = new DocumentoTributarioSimulado();
        documento.setContrato(contrato);
        documento.setFolioSimulado("PVAP-D-" + String.format("%08d", contrato.getId()));
        documento.setTipoDocumento(entrada.tipoDocumento());
        documento.setMontoNeto(montos.neto());
        documento.setIva(montos.iva());
        documento.setMontoTotal(montos.total());
        documento.setRutReceptor(factura ? entrada.rutReceptor().trim() : cliente.getRut());
        documento.setRazonSocialReceptor(factura ? entrada.razonSocialReceptor().trim() : cliente.getNombre());
        documento.setGiro(factura ? entrada.giro().trim() : null);
        documentos.save(documento);

        deudas.registrarCargoContrato(cliente.getId(), contrato.getId(),
                contrato.getCodigoSeguimiento(), contrato.getMontoTotal());
        return dto(contrato);
    }

    @Transactional(readOnly = true)
    public List<Contrato> propios(String email) {
        Usuario cliente = exigirRol(email, RolUsuario.CLIENTE);
        return contratos.findByClienteIdOrderByIdDesc(cliente.getId()).stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public List<Contrato> listar(String email, EstadoContrato estado) {
        exigirRol(email, RolUsuario.ADMINISTRADOR);
        List<ContratoServicio> resultado = estado == null ? contratos.findAllByOrderByIdDesc()
                : contratos.findByEstadoOrderByIdDesc(estado);
        return resultado.stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public Contrato detalle(String email, Long id) {
        return dto(accesible(email, id, false));
    }

    @Transactional
    public Contrato programar(String email, Long id, Programar entrada) {
        ContratoServicio contrato = adminBloqueado(email, id);
        if (!contrato.getEstado().puedeProgramar()) {
            throw ApiException.conflicto("Solo se puede programar un retiro pendiente o programado");
        }
        contrato.setFechaProgramada(entrada.fechaProgramada());
        contrato.setEncargado(entrada.encargado().trim());
        contrato.setRuta(entrada.ruta());
        contrato.setEstado(EstadoContrato.PROGRAMADO);
        contratos.save(contrato);
        return dto(contrato);
    }

    @Transactional
    public Contrato cambiarEstado(String email, Long id, CambiarEstado entrada) {
        ContratoServicio contrato = adminBloqueado(email, id);
        EstadoContrato actual = contrato.getEstado();
        boolean cancelar = false;
        if (entrada.estado() == EstadoContrato.EN_PROCESO && actual.puedeIniciar()) {
            contrato.setEstado(EstadoContrato.EN_PROCESO);
        } else if (entrada.estado() == EstadoContrato.CANCELADO
                && actual.puedeCancelar()) {
            if (vacio(entrada.motivo())) throw ApiException.invalido("Indica un motivo de cancelación");
            contrato.setMotivoCancelacion(entrada.motivo().trim());
            contrato.setEstado(EstadoContrato.CANCELADO);
            cancelar = true;
        } else {
            throw ApiException.conflicto("Transición de estado no permitida");
        }
        contratos.save(contrato);
        if (cancelar) {
            deudas.registrarAjusteCancelacion(contrato.getCliente().getId(), contrato.getId(),
                    contrato.getCodigoSeguimiento(), contrato.getMontoTotal());
        }
        return dto(contrato);
    }

    @Transactional
    public Contrato cerrar(String email, Long id, Cerrar entrada) {
        ContratoServicio contrato = adminBloqueado(email, id);
        if (!contrato.getEstado().puedeCerrar()) {
            throw ApiException.conflicto("El retiro debe estar en proceso");
        }
        if (contrato.getFechaProgramada() == null || vacio(contrato.getEncargado())) {
            throw ApiException.conflicto("El retiro requiere una programación válida");
        }
        contrato.setPesoRealKg(entrada.pesoRealKg());
        contrato.setFechaEfectiva(LocalDateTime.now());
        contrato.setEstado(EstadoContrato.COMPLETADO);
        contratos.save(contrato);
        return dto(contrato);
    }

    public ContratoServicio accesible(String email, Long id, boolean bloquear) {
        Usuario usuario = cuentas.obtener(email);
        ContratoServicio contrato = (bloquear ? contratos.bloquear(id) : contratos.findById(id))
                .orElseThrow(ApiException::inexistente);
        if (usuario.getRol() != RolUsuario.ADMINISTRADOR && !usuario.getId().equals(contrato.getCliente().getId())) {
            throw ApiException.prohibido();
        }
        return contrato;
    }

    private ContratoServicio adminBloqueado(String email, Long id) {
        exigirRol(email, RolUsuario.ADMINISTRADOR);
        return contratos.bloquear(id).orElseThrow(ApiException::inexistente);
    }

    private Usuario exigirRol(String email, RolUsuario rol) {
        Usuario usuario = cuentas.obtener(email);
        if (usuario.getRol() != rol) throw ApiException.prohibido();
        return usuario;
    }

    private boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    public Contrato dto(ContratoServicio c) {
        FormularioRecoleccion f = c.getFormulario();
        return new Contrato(c.getId(), c.getCodigoSeguimiento(), c.getFechaContratacion(), c.getCliente().getNombre(),
                c.getNombreServicioContratado() != null ? c.getNombreServicioContratado() : c.getServicio().getNombre(),
                c.getMaterialContratado() != null ? c.getMaterialContratado() : c.getServicio().getCategoria().getNombre(),
                c.getMontoTotal(), c.getEstado(), f.getDireccionRetiro(), f.getComuna(), f.getFechaPreferida(),
                f.getFranjaHoraria(), f.getPesoEstimadoKg(), f.getFrecuencia(), f.getObservaciones(),
                c.getFechaProgramada(), c.getEncargado(), c.getRuta(), c.getPesoRealKg(), c.getFechaEfectiva(),
                c.getMotivoCancelacion());
    }
}
