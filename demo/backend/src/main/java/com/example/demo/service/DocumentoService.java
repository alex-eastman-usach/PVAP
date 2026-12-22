package com.example.demo.service;

import com.example.demo.dto.ApiDtos.Documento;
import com.example.demo.entity.*;
import com.example.demo.repository.DocumentoTributarioSimuladoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.io.IOException;

@Service
public class DocumentoService {
    private final DocumentoTributarioSimuladoRepository documentos;
    private final ContratoService contratos;
    private final DocumentoPdf pdf;
    private final SimuladorSii modo;

    public DocumentoService(DocumentoTributarioSimuladoRepository documentos, ContratoService contratos,
                            DocumentoPdf pdf, @Value("${pvap.sii.mode:ACEPTAR}") String modo) {
        this.documentos = documentos;
        this.contratos = contratos;
        this.pdf = pdf;
        this.modo = SimuladorSii.valueOf(modo);
    }

    @Transactional
    public Documento emitir(String email, Long contratoId) {
        contratos.accesible(email, contratoId, true);
        DocumentoTributarioSimulado documento = buscar(contratoId);
        if ("ACEPTADO".equals(documento.getEstadoSiiSimulado())) return dto(documento);
        int intento = documento.getIntentos() == null ? 1 : documento.getIntentos() + 1;
        documento.setIntentos(intento);
        SimuladorSii.Recepcion recepcion = modo.recibir(intento);
        documento.setEstadoSiiSimulado(recepcion.estado());
        documento.setDetalleRecepcion(recepcion.detalle());
        documento.setFechaEmision("ACEPTADO".equals(recepcion.estado()) ? LocalDateTime.now() : null);
        documentos.save(documento);
        return dto(documento);
    }

    @Transactional(readOnly = true)
    public Documento detalle(String email, Long contratoId) {
        contratos.accesible(email, contratoId, false);
        return dto(buscar(contratoId));
    }

    @Transactional(readOnly = true)
    public byte[] descargar(String email, Long contratoId) throws IOException {
        ContratoServicio contrato = contratos.accesible(email, contratoId, false);
        DocumentoTributarioSimulado documento = buscar(contratoId);
        if (!"ACEPTADO".equals(documento.getEstadoSiiSimulado())) {
            throw ApiException.conflicto("El documento aún no fue aceptado");
        }
        documento.setContrato(contrato);
        return pdf.generar(documento);
    }

    private DocumentoTributarioSimulado buscar(Long id) {
        return documentos.findByContratoId(id).orElseThrow(ApiException::inexistente);
    }

    private Documento dto(DocumentoTributarioSimulado d) {
        return new Documento(d.getId(), d.getFolioSimulado(), d.getTipoDocumento(), d.getFechaEmision(),
                d.getMontoNeto(), d.getIva(), d.getMontoTotal(), d.getEstadoSiiSimulado(),
                d.getIntentos() == null ? 0 : d.getIntentos(), d.getDetalleRecepcion());
    }
}
