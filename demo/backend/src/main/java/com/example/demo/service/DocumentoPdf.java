package com.example.demo.service;

import com.example.demo.entity.ContratoServicio;
import com.example.demo.entity.DocumentoTributarioSimulado;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Component;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.WriterException;

@Component
public class DocumentoPdf {
    private static final Color VERDE = new Color(22, 72, 55);
    private static final Color TINTA = new Color(32, 54, 43);
    private static final Color SUAVE = new Color(225, 242, 220);

    public byte[] generar(DocumentoTributarioSimulado d) throws IOException {
        try (PDDocument documento = new PDDocument(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            documento.getDocumentInformation().setTitle(d.getFolioSimulado() + " | Sin valor tributario");
            try (PDPageContentStream lienzo = new PDPageContentStream(documento, pagina)) {
                dibujar(lienzo, d);
            }
            documento.save(salida);
            return salida.toByteArray();
        }
    }

    private void dibujar(PDPageContentStream lienzo, DocumentoTributarioSimulado d) throws IOException {
        ContratoServicio c = d.getContrato();
        PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDFont negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        NumberFormat pesos = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL"));
        String fecha = d.getFechaEmision() == null ? "Sin registro" :
                d.getFechaEmision().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        fondo(lienzo, 714, 90, VERDE);
        texto(lienzo, negrita, 20, Color.WHITE, 56, 765, "Vuelta y Letra");
        texto(lienzo, normal, 10, SUAVE, 56, 740, "Reciclaje   /   Empresa ficticia   /   RUT 00.000.000-0");
        texto(lienzo, negrita, 12, Color.WHITE, 370, 765, d.getTipoDocumento().name().replace('_', ' '));
        texto(lienzo, normal, 11, SUAVE, 370, 740, d.getFolioSimulado());
        texto(lienzo, negrita, 13, VERDE, 48, 685, "Sin valor tributario");
        texto(lienzo, normal, 11, TINTA, 370, 685, "Emisión   " + fecha);
        texto(lienzo, normal, 10, TINTA, 48, 662, "Contrato   " + c.getCodigoSeguimiento());

        texto(lienzo, negrita, 11, VERDE, 48, 628, "RECEPTOR");
        float y = campo(lienzo, normal, 606, d.getRazonSocialReceptor());
        y = campo(lienzo, normal, y, "RUT   " + d.getRutReceptor());
        if (d.getGiro() != null) y = campo(lienzo, normal, y, "Giro   " + d.getGiro());

        y = Math.min(y - 8, 514);
        texto(lienzo, negrita, 11, VERDE, 48, y, "SERVICIO CONTRATADO");
        String nombre = c.getNombreServicioContratado() != null
                ? c.getNombreServicioContratado() : c.getServicio().getNombre();
        String material = c.getMaterialContratado() != null
                ? c.getMaterialContratado() : c.getServicio().getCategoria().getNombre();
        y = campo(lienzo, normal, y - 21, nombre + "   /   " + material);
        var f = c.getFormulario();
        String tarifa = c.getTarifaAplicada() == null || c.getUnidadAplicada() == null
                ? "Sin registro" : "$" + pesos.format(c.getTarifaAplicada()) + " / " + c.getUnidadAplicada();
        y = campo(lienzo, normal, y, "Peso estimado   " + pesos.format(f.getPesoEstimadoKg())
                + " kg     /     Tarifa neta   " + tarifa);
        // Mostrar la solicitud original para que reprogramar no altere el comprobante emitido.
        texto(lienzo, negrita, 11, VERDE, 48, y - 9, "RETIRO SOLICITADO");
        y = campo(lienzo, normal, y - 30, f.getFechaPreferida().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + "   /   " + f.getFranjaHoraria());
        campo(lienzo, normal, y, f.getDireccionRetiro() + ", " + f.getComuna());

        importe(lienzo, normal, 232, "Neto", d.getMontoNeto(), pesos);
        importe(lienzo, normal, 208, "IVA 19%", d.getIva(), pesos);
        fondo(lienzo, 142, 46, SUAVE);
        importe(lienzo, negrita, 159, "Total CLP", d.getMontoTotal(), pesos);
        texto(lienzo, negrita, 11, VERDE, 48, 113, "Estado SII simulado   /   " + d.getEstadoSiiSimulado());
        texto(lienzo, normal, 10, TINTA, 48, 88, "Documento de práctica. Los montos se fijaron al contratar el retiro.");
        texto(lienzo, normal, 10, TINTA, 48, 68, "Consulta la vigencia del folio en la plataforma PVAP.");
        
        dibujarPdf417(lienzo, "PVAP FOLIO SIMULADO: " + d.getFolioSimulado());
    }

    private void dibujarPdf417( PDPageContentStream lienzo, String contenido) throws IOException {
        try {
        BitMatrix matriz = new MultiFormatWriter().encode(
                contenido,
                BarcodeFormat.PDF_417,
                300,
                90
        );

        // Mantener la proporción del PDF417.
            float escala = Math.min(360f / matriz.getWidth(), 75f / matriz.getHeight());

            float ancho = matriz.getWidth() * escala;
            float alto = matriz.getHeight() * escala;

            // Codigo sobre los montos.
            float posicionX = (PDRectangle.A4.getWidth() - ancho) / 2;
            float posicionY = 255f;

            float anchoCelda = escala;
            float altoCelda = escala;

        // Dibuja un fondo blanco para el margen del codigo
        lienzo.setNonStrokingColor(Color.WHITE);
        lienzo.addRect(posicionX, posicionY, ancho, alto);
        lienzo.fill();

        // Dibujar las partes negras del PDF417.
        lienzo.setNonStrokingColor(Color.BLACK);

        for (int y = 0; y < matriz.getHeight(); y++) {
            for (int x = 0; x < matriz.getWidth(); x++) {
                if (matriz.get(x, y)) {
                    lienzo.addRect(
                            posicionX + x * anchoCelda,
                            posicionY + (matriz.getHeight() - 1 - y) * altoCelda,
                            anchoCelda,
                            altoCelda
                    );
                }
            }
        }

        lienzo.fill();
    } catch (WriterException ex) {
        throw new IOException("No se pudo generar el código PDF417", ex);
    }
    }

    private void importe(PDPageContentStream out, PDFont fuente, float y, String nombre,
                         BigDecimal valor, NumberFormat formato) throws IOException {
        String monto = "$" + formato.format(valor);
        texto(out, fuente, 13, VERDE, 56, y, nombre);
        texto(out, fuente, 13, VERDE, 537 - fuente.getStringWidth(monto) * 0.013f, y, monto);
    }

    private void fondo(PDPageContentStream out, float y, float alto, Color color) throws IOException {
        out.setNonStrokingColor(color);
        out.addRect(36, y, 523, alto);
        out.fill();
    }

    // Los campos de texto del cliente pueden contener saltos o símbolos fuera de WinAnsi.
    private float campo(PDPageContentStream out, PDFont fuente, float y, String valor) throws IOException {
        StringBuilder linea = new StringBuilder();
        float ancho = 0;
        for (int cp : valor.replaceAll("[\\p{Cntrl}]+", " ").codePoints().toArray()) {
            String caracter = new String(Character.toChars(cp));
            try { fuente.encode(caracter); }
            catch (IllegalArgumentException ex) { caracter = "?"; }
            float avance = fuente.getStringWidth(caracter) * 0.010f;
            if (ancho + avance > 498) {
                texto(out, fuente, 10, TINTA, 48, y, linea.toString());
                y -= 12;
                linea.setLength(0);
                ancho = 0;
            }
            linea.append(caracter);
            ancho += avance;
        }
        texto(out, fuente, 10, TINTA, 48, y, linea.toString());
        return y - 18;
    }

    private void texto(PDPageContentStream out, PDFont fuente, int tamano, Color color,
                       float x, float y, String valor) throws IOException {
        out.setNonStrokingColor(color);
        out.beginText();
        out.setFont(fuente, tamano);
        out.newLineAtOffset(x, y);
        out.showText(valor);
        out.endText();
    }
}
