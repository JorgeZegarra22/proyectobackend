package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.util.ModoEntrega;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPCell;
import org.springframework.stereotype.Service;

import java.net.URL;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class PdfService {

    public byte[] generarComprobantePDF(Pedido pedido, List<DetallePedido> detalles) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 54, 54);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            // Colores de la empresa
            BaseColor primaryColor = new BaseColor(2, 79, 105);    // #024f69
            BaseColor secondaryColor = new BaseColor(39, 159, 188); // #279fbc

            // Fuentes
            Font tituloFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, primaryColor);
            Font subTituloFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, secondaryColor);
            Font normalFont = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL, BaseColor.BLACK);
            Font tablaHeaderFont = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);

            // Logo
            try {
                Image logo = Image.getInstance(new URL("https://res.cloudinary.com/ddtz2boqw/image/upload/v1745529309/dbjxdgsikqwgftwivc96.png"));
                logo.scaleToFit(120, 60);
                logo.setAlignment(Element.ALIGN_LEFT);
                document.add(logo);
            } catch (Exception e) {
                // Si no se carga el logo, no pasa nada
            }

            // Título
            Paragraph titulo = new Paragraph("Comprobante de Pago", tituloFont);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(20);
            document.add(titulo);

            // Datos de la tienda
            Paragraph tiendaInfo = new Paragraph(
                    "Yoshi Pets - Petshop Comas\n" +
                            "Dirección: Arica 427, Comas 15313, Lima\n" +
                            "Teléfono:  955 536 219\n" +
                            "Email: yoshipets@gmail.com\n",
                    normalFont
            );
            tiendaInfo.setAlignment(Element.ALIGN_CENTER);
            tiendaInfo.setSpacingAfter(20);
            document.add(tiendaInfo);

            // Datos del pedido
            PdfPTable infoPedido = new PdfPTable(2);
            infoPedido.setWidthPercentage(100);
            infoPedido.setSpacingAfter(20);
            infoPedido.setWidths(new float[]{1, 2});

            infoPedido.addCell(crearCelda("Fecha:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
            infoPedido.addCell(crearCelda(pedido.getFechaRegistro().toString(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));

            infoPedido.addCell(crearCelda("Cliente:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
            infoPedido.addCell(crearCelda(pedido.getUsuario().getNombre(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));

            infoPedido.addCell(crearCelda("Total:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
            infoPedido.addCell(crearCelda("S/ " + pedido.getMontoTotal(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));

            // Modo de entrega
            infoPedido.addCell(crearCelda("Modo de Entrega:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
            infoPedido.addCell(crearCelda(pedido.getModoEntrega().toString(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));

// Si el modo es ENVIO, mostrar dirección
            if (pedido.getModoEntrega() == ModoEntrega.ENVIO && pedido.getDireccionEnvio() != null) {
                infoPedido.addCell(crearCelda("Dirección de Envío:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
                infoPedido.addCell(crearCelda(pedido.getDireccionEnvio(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));
            }

// Estado del pedido
            infoPedido.addCell(crearCelda("Estado del Pedido:", subTituloFont, BaseColor.WHITE, secondaryColor, Element.ALIGN_LEFT));
            infoPedido.addCell(crearCelda(pedido.getEstadoPedido().toString(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));


            document.add(infoPedido);

            // Tabla detalles
            PdfPTable tabla = new PdfPTable(4);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{5, 1, 2, 2});

            tabla.addCell(crearCelda("Producto", tablaHeaderFont, BaseColor.WHITE, primaryColor, Element.ALIGN_CENTER));
            tabla.addCell(crearCelda("Cant.", tablaHeaderFont, BaseColor.WHITE, primaryColor, Element.ALIGN_CENTER));
            tabla.addCell(crearCelda("Precio Unit.", tablaHeaderFont, BaseColor.WHITE, primaryColor, Element.ALIGN_CENTER));
            tabla.addCell(crearCelda("Subtotal", tablaHeaderFont, BaseColor.WHITE, primaryColor, Element.ALIGN_CENTER));

            for (DetallePedido detalle : detalles) {
                // Armar descripción producto con atributos opcionales
                StringBuilder descripcion = new StringBuilder(detalle.getProducto().getNombre());
                if (detalle.getVariante() != null) {
                    if (detalle.getVariante().getColor() != null) descripcion.append(" - ").append(detalle.getVariante().getColor().getValor());
                    if (detalle.getVariante().getPeso() != null) descripcion.append(" ").append(detalle.getVariante().getPeso().getValor());
                    if (detalle.getVariante().getTalla() != null) descripcion.append(" ").append(detalle.getVariante().getTalla().getValor());
                }

                tabla.addCell(crearCelda(descripcion.toString(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_LEFT));
                tabla.addCell(crearCelda(String.valueOf(detalle.getCantidad()), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_CENTER));
                tabla.addCell(crearCelda("S/ " + detalle.getPrecioUnitario(), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_RIGHT));
                double subtotal = detalle.getCantidad() * detalle.getPrecioUnitario();
                tabla.addCell(crearCelda(String.format("S/ %.2f", subtotal), normalFont, BaseColor.BLACK, BaseColor.WHITE, Element.ALIGN_RIGHT));
            }
            document.add(tabla);

            // Pie de página o notas
            Paragraph nota = new Paragraph("Gracias por su compra en Yoshi Pets. ¡Esperamos verlo pronto!", normalFont);
            nota.setSpacingBefore(30);
            nota.setAlignment(Element.ALIGN_CENTER);
            document.add(nota);

            document.close();
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generando el PDF", e);
        }
    }

    // Método auxiliar para crear celdas con estilo
    private PdfPCell crearCelda(String texto, Font fuente, BaseColor colorTexto, BaseColor colorFondo, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(alineacion);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setBackgroundColor(colorFondo);
        celda.setPadding(5);
        celda.setBorderColor(BaseColor.LIGHT_GRAY);
        celda.setBorderWidth(1);
        celda.setPhrase(new Phrase(texto, fuente));
        celda.getPhrase().getFont().setColor(colorTexto);
        return celda;
    }
}

