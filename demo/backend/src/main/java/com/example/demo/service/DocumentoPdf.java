package com.example.demo.service;

import com.example.demo.entity.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Component;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class DocumentoPdf {
    public byte[] generar(DocumentoTributarioSimulado d) throws IOException {
        ContratoServicio c = d.getContrato();
        List<String> campos = new ArrayList<>();
        campos.add("Vuelta y Letra | PVAP");
        campos.add("Emisor: Vuelta y Letra (empresa ficticia)");
        campos.add("RUT emisor simulado: 00.000.000-0");
        campos.add(d.getTipoDocumento().name().replace('_', ' '));
        campos.add("Sin valor tributario");
        campos.add("Folio: " + d.getFolioSimulado());
        campos.add("Fecha de emisión: " + d.getFechaEmision());
        campos.add("Estado SII simulado: " + d.getEstadoSiiSimulado());
        campos.add("Contrato: " + c.getCodigoSeguimiento());
        campos.add("Receptor: " + d.getRazonSocialReceptor());
        campos.add("RUT: " + d.getRutReceptor());
        if (d.getGiro() != null) campos.add("Giro: " + d.getGiro());
        campos.add("Servicio: " + (c.getNombreServicioContratado() != null ? c.getNombreServicioContratado() : c.getServicio().getNombre()));
        campos.add("Material: " + (c.getMaterialContratado() != null ? c.getMaterialContratado() : c.getServicio().getCategoria().getNombre()));
        campos.add("Peso estimado: " + c.getFormulario().getPesoEstimadoKg() + " kg");
        campos.add("Tarifa neta aplicada: $" + c.getTarifaAplicada() + " / " + c.getUnidadAplicada());
        campos.add("Neto CLP: $" + d.getMontoNeto());
        campos.add("IVA 19% CLP: $" + d.getIva());
        campos.add("Total CLP: $" + d.getMontoTotal());

        try (PDDocument documento = new PDDocument(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            PDFont fuente = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            try (PDPageContentStream contenido = new PDPageContentStream(documento, pagina)) {
                contenido.beginText();
                contenido.setFont(fuente, 12);
                contenido.setLeading(22);
                contenido.newLineAtOffset(45, 785);
                for (String campo : campos) {
                    String linea = "";
                    for (int cp : campo.codePoints().toArray()) {
                        String caracter = new String(Character.toChars(cp));
                        try {
                            fuente.encode(caracter);
                        } catch (IllegalArgumentException ex) {
                            caracter = "?";
                        }
                        if (fuente.getStringWidth(linea + caracter) / 1000 * 12 > 500) {
                            contenido.showText(linea);
                            contenido.newLine();
                            linea = "";
                        }
                        linea += caracter;
                    }
                    contenido.showText(linea);
                    contenido.newLine();
                }
                contenido.endText();
            }
            documento.save(salida);
            return salida.toByteArray();
        }
    }
}
