package com.example.demo.controller;

import com.example.demo.dto.ApiDtos.*;
import com.example.demo.entity.EstadoContrato;
import com.example.demo.service.ContratoService;
import com.example.demo.service.DocumentoService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.time.LocalDate;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/contratos")
public class ContratoController {
    private static final Logger LOG = LoggerFactory.getLogger(ContratoController.class);
    private final ContratoService contratos;
    private final DocumentoService documentos;

    public ContratoController(ContratoService contratos, DocumentoService documentos) {
        this.contratos = contratos;
        this.documentos = documentos;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Contrato crear(Principal principal, @Valid @RequestBody CrearContrato entrada) {
        Contrato contrato = contratos.crear(principal.getName(), entrada);
        try {
            documentos.emitir(principal.getName(), contrato.id());
        } catch (DataAccessException | TransactionException ex) {
            LOG.warn("La emisión del documento quedó pendiente para el contrato {}", contrato.id());
        }
        return contrato;
    }

    @GetMapping("/disponibilidad")
    public Disponibilidad disponibilidad(Principal principal, @RequestParam(required = false) LocalDate desde) {
        return contratos.disponibilidad(principal.getName(), desde);
    }

    @GetMapping("/agenda")
    public Agenda agenda(Principal principal, @RequestParam(required = false) LocalDate desde) {
        return contratos.semana(principal.getName(), desde);
    }

    @GetMapping("/documentos")
    public List<Documento> listarDocumentos(Principal principal) {
        return documentos.listar(principal.getName());
    }

    @GetMapping("/mis-contratos")
    public List<Contrato> propios(Principal principal) {
        return contratos.propios(principal.getName());
    }

    @GetMapping
    public List<Contrato> listar(Principal principal, @RequestParam(required = false) EstadoContrato estado) {
        return contratos.listar(principal.getName(), estado);
    }

    @GetMapping("/{id}")
    public Contrato detalle(Principal principal, @PathVariable Long id) {
        return contratos.detalle(principal.getName(), id);
    }

    @PatchMapping("/{id}/programacion")
    public Contrato programar(Principal principal, @PathVariable Long id, @Valid @RequestBody Programar entrada) {
        return contratos.programar(principal.getName(), id, entrada);
    }

    @PatchMapping("/{id}/estado")
    public Contrato cambiarEstado(Principal principal, @PathVariable Long id, @Valid @RequestBody CambiarEstado entrada) {
        return contratos.cambiarEstado(principal.getName(), id, entrada);
    }

    @PostMapping("/{id}/cierre")
    public Contrato cerrar(Principal principal, @PathVariable Long id, @Valid @RequestBody Cerrar entrada) {
        return contratos.cerrar(principal.getName(), id, entrada);
    }


    @PostMapping("/{id}/solicitar-cancelacion")
    public Contrato solicitarCancelacion(Principal principal, @PathVariable Long id,
                                         @Valid @RequestBody SolicitarCancelacion entrada) {
        return contratos.solicitarCancelacion(principal.getName(), id, entrada);
    }

    @PostMapping("/{id}/resolver-cancelacion")
    public Contrato resolverCancelacion(Principal principal, @PathVariable Long id,
                                        @Valid @RequestBody ResolverCancelacion entrada) {
        return contratos.resolverCancelacion(principal.getName(), id, entrada);
    }
    

    @GetMapping("/{id}/documento")
    public Documento documento(Principal principal, @PathVariable Long id) {
        return documentos.detalle(principal.getName(), id);
    }

    @PostMapping("/{id}/documento/reintento")
    public Documento reintentar(Principal principal, @PathVariable Long id) {
        return documentos.emitir(principal.getName(), id);
    }

    @GetMapping("/{id}/documento/pdf")
    public ResponseEntity<byte[]> pdf(Principal principal, @PathVariable Long id) throws IOException {
        var archivo = documentos.descargar(principal.getName(), id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(archivo.nombre()).build().toString())
                .body(archivo.contenido());
    }
}
