package com.example.demo.service;

import com.example.demo.dto.ApiDtos.*;
import com.example.demo.entity.*;
import com.example.demo.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ContratoService {
    private final ContratoServicioRepository contratos;
    private final DocumentoTributarioSimuladoRepository documentos;
    private final CuentasService cuentas;
    private final OfertaService oferta;
    private final AgendaService agenda;
    private final Clock reloj;

    public ContratoService(ContratoServicioRepository contratos, DocumentoTributarioSimuladoRepository documentos,
                           CuentasService cuentas, OfertaService oferta, AgendaService agenda, Clock reloj) {
        this.contratos = contratos;
        this.documentos = documentos;
        this.cuentas = cuentas;
        this.oferta = oferta;
        this.agenda = agenda;
        this.reloj = reloj;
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
        if (entrada.pesoEstimadoKg().compareTo(reglas.maxKg()) > 0) {
            throw ApiException.invalido("El máximo por retiro de " + reglas.material() + " es " + reglas.maxKg() + " kg");
        }
        if (!direccionValida(entrada.direccionRetiro())) {
            throw ApiException.invalido("Indica el nombre de la calle y un número o referencia para el retiro");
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


        if (factura && !ValidadorRut.esValido(entrada.rutReceptor())) {
            throw ApiException.invalido("El RUT del receptor no es válido, revisa el dígito verificador");
        }
        FormularioRecoleccion formulario = new FormularioRecoleccion();
        formulario.setDireccionRetiro(entrada.direccionRetiro().trim());
        formulario.setComuna(comuna);
        formulario.setFechaPreferida(entrada.fechaPreferida());
        formulario.setFranjaHoraria(agenda.reservar(entrada.fechaPreferida(), entrada.franjaHoraria(), null, entrada.pesoEstimadoKg()));
        formulario.setPesoEstimadoKg(entrada.pesoEstimadoKg().doubleValue());
        formulario.setFrecuencia(entrada.frecuencia());
        formulario.setObservaciones(entrada.observaciones());

        ContratoServicio contrato = new ContratoServicio();
        contrato.setCodigoSeguimiento("PVAP-" + UUID.randomUUID().toString().replace("-", ""));
        contrato.setCliente(cliente);
        contrato.setServicio(servicio);
        contrato.setFormulario(formulario);
        contrato.setMontoTotal(montos.total());
        contrato.setFechaContratacion(LocalDateTime.now(reloj));
        contrato.setFechaAceptacionPolitica(contrato.getFechaContratacion());
        contrato.setNombreServicioContratado(servicio.getNombre());
        contrato.setMaterialContratado(reglas.material());
        contrato.setTarifaAplicada(servicio.getPrecioBase());
        contrato.setUnidadAplicada(servicio.getUnidadMedida());
        contrato.setFechaTermino(calcularFechaTermino(entrada.fechaPreferida(), entrada.frecuencia()));
        contratos.saveAndFlush(contrato);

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
        return dto(contrato);
    }


    @Transactional(readOnly = true)
    public Disponibilidad disponibilidad(String email, LocalDate desde) {
        cuentas.obtener(email);
        return agenda.consultar(desde);
    }

    @Transactional(readOnly = true)
    public Agenda semana(String email, LocalDate desde) {
        exigirRol(email, RolUsuario.ADMINISTRADOR);
        Disponibilidad disponibilidad = agenda.consultar(desde);
        LocalDate inicio = disponibilidad.turnos().getFirst().fecha();
        var visitas = contratos.visitas(inicio, inicio.plusDays(6)).stream().map(c -> {
            var f = c.getFormulario();
            LocalDate fecha = c.getFechaProgramada() == null ? f.getFechaPreferida() : c.getFechaProgramada();
            return new Visita(c.getId(), c.getCodigoSeguimiento(), fecha,
                    Franja.reconocer(f.getFranjaHoraria()).map(Franja::etiqueta).orElse("Revisar horario"),
                    c.getEstado(), c.getCliente().getNombre(), f.getDireccionRetiro(), f.getComuna(),
                    c.getMaterialContratado() == null ? c.getServicio().getCategoria().getNombre() : c.getMaterialContratado(),
                    f.getPesoEstimadoKg(), c.getEncargado());
        }).toList();
        return new Agenda(disponibilidad, visitas);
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
        FormularioRecoleccion formulario = contrato.getFormulario();
        LocalDate actual = contrato.getFechaProgramada() == null ? formulario.getFechaPreferida() : contrato.getFechaProgramada();
        agenda.reservar(entrada.fechaProgramada(), formulario.getFranjaHoraria(), actual,
                BigDecimal.valueOf(formulario.getPesoEstimadoKg()));
        contrato.setFechaProgramada(entrada.fechaProgramada());
        contrato.setFechaTermino(calcularFechaTermino(entrada.fechaProgramada(), formulario.getFrecuencia()));
        contrato.setEncargado(entrada.encargado().trim());
        contrato.setRuta(entrada.ruta() == null ? null : entrada.ruta().trim());
        contrato.setEstado(EstadoContrato.PROGRAMADO);
        return dto(contrato);
    }

    @Transactional
    public Contrato cambiarEstado(String email, Long id, CambiarEstado entrada) {
        ContratoServicio contrato = adminBloqueado(email, id);
        EstadoContrato actual = contrato.getEstado();
        if (entrada.estado() == EstadoContrato.EN_PROCESO && actual.puedeIniciar()) {
            if (!agenda.puedeIniciar(contrato)) {
                throw ApiException.conflicto("El retiro solo puede iniciarse durante la fecha y franja programadas");
            }
            contrato.setEstado(EstadoContrato.EN_PROCESO);
        } else if (entrada.estado() == EstadoContrato.CANCELADO
                && actual.puedeCancelar()) {
            if (vacio(entrada.motivo())) throw ApiException.invalido("Indica un motivo de cancelación");
            contrato.setMotivoCancelacion(entrada.motivo().trim());
            contrato.setEstado(EstadoContrato.CANCELADO);
            contrato.setSolicitudCancelacion(false);
        } else {
            throw ApiException.conflicto("Transición de estado no permitida");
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
        contrato.setFechaEfectiva(LocalDateTime.now(reloj));
        contrato.setEstado(EstadoContrato.COMPLETADO);
        return dto(contrato);
        
    }


    @Transactional
    public Contrato solicitarCancelacion(String email, Long id, SolicitarCancelacion entrada) {
        exigirRol(email, RolUsuario.CLIENTE);
        ContratoServicio contrato = accesible(email, id, true);
        if (!contrato.getEstado().puedeCancelar()) {
            throw ApiException.conflicto("No se puede solicitar cancelación en el estado actual");
        }
        if (contrato.isSolicitudCancelacion()) {
            throw ApiException.conflicto("Ya existe una solicitud de cancelación pendiente");
        }
        contrato.setSolicitudCancelacion(true);
        contrato.setMotivoSolicitudCancelacion(entrada.motivo().trim());
        contrato.setRespuestaCancelacion(null);
        return dto(contrato);
    }

    @Transactional
    public Contrato resolverCancelacion(String email, Long id, ResolverCancelacion entrada) {
        ContratoServicio contrato = adminBloqueado(email, id);
        if (!contrato.isSolicitudCancelacion()) {
            throw ApiException.conflicto("Este contrato no tiene una solicitud de cancelación pendiente");
        }
        if (!contrato.getEstado().puedeCancelar()) {
            throw ApiException.conflicto("El contrato ya no puede modificarse");
        }
        contrato.setSolicitudCancelacion(false);
        if (entrada.aprobar()) {
            contrato.setMotivoCancelacion(contrato.getMotivoSolicitudCancelacion());
            contrato.setRespuestaCancelacion(vacio(entrada.respuesta()) ? "Cancelación aprobada" : entrada.respuesta().trim());
            contrato.setEstado(EstadoContrato.CANCELADO);
        } else {
            if (vacio(entrada.respuesta())) {
                throw ApiException.invalido("Indica el motivo por el cual rechazas la cancelación");
            }
            contrato.setRespuestaCancelacion(entrada.respuesta().trim());
        }
        return dto(contrato);
    }

    private LocalDate calcularFechaTermino(LocalDate inicio, Frecuencia frecuencia) {
        return switch (frecuencia) {
            case UNICA -> inicio;
            case SEMANAL -> inicio.plusDays(6); // Ej: domingo 03 -> sábado 09 (cambia a plusWeeks(1) si prefieres 7 días)
            case MENSUAL -> inicio.plusMonths(1);
        };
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

    private boolean direccionValida(String valor) {
        String texto = valor.trim();
        return texto.length() >= 5 && texto.codePoints().anyMatch(Character::isLetter);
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
                c.getMotivoCancelacion(), agenda.puedeIniciar(c), c.getFechaTermino(),
                c.isSolicitudCancelacion(), c.getMotivoSolicitudCancelacion(), c.getRespuestaCancelacion());
    }
}
