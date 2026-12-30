package com.example.demo.service;

import com.example.demo.dto.ApiDtos.Documento;
import com.example.demo.entity.*;
import com.example.demo.repository.DocumentoTributarioSimuladoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.Clock;
import java.util.List;
import java.io.IOException;

@Service
public class DocumentoService {
    private final DocumentoTributarioSimuladoRepository documentos;
    private final ContratoService contratos;
    private final DocumentoPdf pdf;
    private final SimuladorSii modo;
    private final CuentasService cuentas;
    private final Clock reloj;

    public DocumentoService(DocumentoTributarioSimuladoRepository documentos, ContratoService contratos,
                            DocumentoPdf pdf, CuentasService cuentas, Clock reloj,
                            @Value("${pvap.sii.mode:ACEPTAR}") String modo) {
        this.documentos = documentos;
        this.contratos = contratos;
        this.pdf = pdf;
        this.cuentas = cuentas;
        this.reloj = reloj;
        this.modo = SimuladorSii.valueOf(modo);
    }

    @Transactional(readOnly = true)
    public List<Documento> listar(String email) {
        Usuario usuario = cuentas.obtener(email);
        var lista = usuario.getRol() == RolUsuario.ADMINISTRADOR
                ? documentos.findAllByOrderByIdDesc()
                : documentos.findByContratoClienteIdOrderByIdDesc(usuario.getId());
        return lista.stream().map(this::dto).toList();
    }

    @Transactional
    public Documento emitir(String email, Long contratoId) {
        exigirVigente(contratos.accesible(email, contratoId, true));
        DocumentoTributarioSimulado documento = buscar(contratoId);
        if ("ACEPTADO".equals(documento.getEstadoSiiSimulado())) return dto(documento);
        int intento = documento.getIntentos() == null ? 1 : documento.getIntentos() + 1;
        // Los documentos anteriores al historial solo conservan su última respuesta.
        if (intento > 1 && documento.getHistorial().isEmpty()) {
            documento.getHistorial().add(ultimoConocido(documento));
        }
        documento.setIntentos(intento);
        SimuladorSii.Recepcion recepcion = modo.recibir(intento);
        documento.setEstadoSiiSimulado(recepcion.estado());
        documento.setDetalleRecepcion(recepcion.detalle());
        LocalDateTime ahora = LocalDateTime.now(reloj);
        documento.setFechaEmision("ACEPTADO".equals(recepcion.estado()) ? ahora : null);
        documento.getHistorial().add(new IntentoRecepcion(intento, ahora, recepcion.estado(), recepcion.detalle()));
        return dto(documento);
    }

    @Transactional(readOnly = true)
    public Documento detalle(String email, Long contratoId) {
        contratos.accesible(email, contratoId, false);
        return dto(buscar(contratoId));
    }

    public record Archivo(String nombre, byte[] contenido) {}

    @Transactional(readOnly = true)
    public Archivo descargar(String email, Long contratoId) throws IOException {
        exigirVigente(contratos.accesible(email, contratoId, false));
        DocumentoTributarioSimulado documento = buscar(contratoId);
        if (!"ACEPTADO".equals(documento.getEstadoSiiSimulado())) {
            throw ApiException.conflicto("El documento aún no fue aceptado");
        }
        String folio = documento.getFolioSimulado().replaceAll("[^A-Za-z0-9_-]", "_");
        return new Archivo(folio + ".pdf", pdf.generar(documento));
    }

    private DocumentoTributarioSimulado buscar(Long id) {
        return documentos.findByContratoId(id).orElseThrow(ApiException::inexistente);
    }

    private void exigirVigente(ContratoServicio contrato) {
        if (contrato.getEstado() == EstadoContrato.CANCELADO) {
            throw ApiException.conflicto("El documento quedó sin efecto por cancelación del retiro");
        }
    }

    private IntentoRecepcion ultimoConocido(DocumentoTributarioSimulado d) {
        return new IntentoRecepcion(d.getIntentos(), d.getFechaEmision(),
                d.getEstadoSiiSimulado(), d.getDetalleRecepcion());
    }

    private Documento dto(DocumentoTributarioSimulado d) {
        ContratoServicio c = d.getContrato();
        // Se conserva la respuesta histórica del simulador, incluso si se cancela el retiro.
        boolean cancelado = c.getEstado() == EstadoContrato.CANCELADO;
        var historial = List.copyOf(d.getHistorial());
        if (historial.isEmpty() && d.getIntentos() != null && d.getIntentos() > 0) {
            historial = List.of(ultimoConocido(d));
        }
        return new Documento(d.getId(), d.getFolioSimulado(), d.getTipoDocumento(), d.getFechaEmision(),
                d.getMontoNeto(), d.getIva(), d.getMontoTotal(), cancelado ? "ANULADO" : d.getEstadoSiiSimulado(),
                d.getIntentos() == null ? 0 : d.getIntentos(),
                cancelado ? "Sin efecto por cancelación del retiro." : d.getDetalleRecepcion(),
                c.getId(), c.getCodigoSeguimiento(), c.getCliente().getNombre(),
                d.getRazonSocialReceptor(), d.getRutReceptor(), d.getGiro(), c.getFechaContratacion(), historial);
    }
}
