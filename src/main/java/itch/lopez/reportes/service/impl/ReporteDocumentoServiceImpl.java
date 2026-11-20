package itch.lopez.reportes.service.impl;

import java.awt.Color;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import itch.lopez.reportes.dto.ReporteDto;
import itch.lopez.reportes.service.ReporteDocumentoService;

@Service
public class ReporteDocumentoServiceImpl implements ReporteDocumentoService {
    private static final Color AZUL=new Color(26,65,124), VERDE=new Color(24,139,113),
        ROJO=new Color(192,65,75), GRIS=new Color(126,139,156), SUAVE=new Color(239,244,250);
    private static final int EVENTOS_POR_PAGINA=6;
    private final BaseFont regular=cargarFuente("DejaVuSans.ttf");
    private final BaseFont negrita=cargarFuente("DejaVuSans-Bold.ttf");
    private BaseFont cargarFuente(String archivo) {
        try(var in=getClass().getResourceAsStream("/fonts/"+archivo)) {
            if(in==null) throw new IllegalStateException("No se encontró la fuente del PDF");
            return BaseFont.createFont(archivo,BaseFont.IDENTITY_H,BaseFont.EMBEDDED,true,in.readAllBytes(),null);
        } catch(java.io.IOException | DocumentException ex) {
            throw new IllegalStateException("No se pudo cargar la fuente del PDF",ex);
        }
    }
    private Font fuente(float size,boolean bold) {
        return new Font(bold?negrita:regular,size,Font.NORMAL,AZUL);
    }
    private long numero(Map<String,Object> m,String key) {
        Object v=m.get(key);return v instanceof Number n?n.longValue():0;
    }
    @SuppressWarnings("unchecked")
    private List<Map<String,Object>> lista(Map<String,Object> m,String key) {
        return m.get(key) instanceof List<?> l?(List<Map<String,Object>>)(List<?>)l:List.of();
    }
    private String texto(Object v) {return v==null?"Sin límite":String.valueOf(v);}
    private String porcentaje(Object v) {
        return String.format(Locale.ROOT,"%.2f %%",v instanceof Number n?n.doubleValue():0);
    }
    @Override
    public byte[] generarPdf(ReporteDto reporte) {
        try {
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            Document doc=new Document(PageSize.A4,42,42,38,42);
            PdfWriter writer=PdfWriter.getInstance(doc,out);
            writer.setPageEvent(new PdfPageEventHelper(){
                @Override public void onEndPage(PdfWriter w,Document d) {
                    ColumnText.showTextAligned(w.getDirectContent(),Element.ALIGN_LEFT,
                        new Phrase("EventoITCH | Reporte "+reporte.getId(),fuente(8,false)),42,24,0);
                    ColumnText.showTextAligned(w.getDirectContent(),Element.ALIGN_RIGHT,
                        new Phrase("Página "+w.getPageNumber(),fuente(8,false)),d.right(),24,0);
                }
            });
            doc.addTitle("EventoITCH - Reporte "+reporte.getId());doc.addAuthor("EventoITCH");doc.open();
            titulo(doc,"EventoITCH","Reporte de participación y asistencia");
            doc.add(new Paragraph(reporte.getTipoReporte(),fuente(14,true)));
            doc.add(new Paragraph("Reporte #"+reporte.getId()+" | Generado: "+reporte.getFechaGeneracion().toString().replace('T',' '),fuente(9,false)));
            Map<String,Object> filtros=reporte.getParametrosFiltro(),resumen=reporte.getDatosResumen();
            doc.add(new Paragraph("Fecha del evento: "+texto(filtros.get("fechaDesde"))+" a "+texto(filtros.get("fechaHasta"))+
                " | Evento: "+(filtros.get("idEvento")==null?"Todos":filtros.get("idEvento")),fuente(10,false)));
            String criterio=filtros.get("asistio")==null?"Todos los inscritos":(Boolean.TRUE.equals(filtros.get("asistio"))?"Solo asistencias confirmadas":"Solo faltas confirmadas");
            doc.add(new Paragraph("Detalle solicitado: "+criterio,fuente(10,true)));
            doc.add(new Paragraph(texto(resumen.get("origenDatos")),fuente(8,false)));
            subtitulo(doc,"Resumen de los eventos seleccionados");
            PdfPTable metricas=tabla(new float[]{3,1,3,1});
            encabezados(metricas,"Indicador","Total","Indicador","Total");
            fila(metricas,"Eventos",numero(resumen,"totalEventos"),"Inscripciones",numero(resumen,"totalInscripciones"));
            fila(metricas,"Asistencias",numero(resumen,"totalAsistencias"),"Faltas confirmadas",numero(resumen,"ausenciasConfirmadas"));
            fila(metricas,"Sin registro",numero(resumen,"sinRegistroAsistencia"),"Asistencia (%)",porcentaje(resumen.get("porcentajeAsistencia")));
            fila(metricas,"Usuarios inscritos",numero(resumen,"usuariosUnicosInscritos"),"Usuarios asistentes",numero(resumen,"usuariosUnicosAsistentes"));
            doc.add(metricas);
            subtitulo(doc,"Distribución de asistencia");
            Image grafica=Image.getInstance(generarGrafica(reporte));grafica.scaleToFit(500,235);grafica.setAlignment(Element.ALIGN_CENTER);doc.add(grafica);
            doc.add(new Paragraph("Porcentaje = asistencias confirmadas / inscripciones activas × 100. Las cifras y gráficas resumen todos los inscritos de los eventos del rango; el filtro de asistencia se aplica al listado de participantes.",fuente(9,false)));
            doc.add(new Paragraph("Una falta es una ausencia confirmada. Sin registro significa que aún no se capturó la asistencia; no se convierte automáticamente en falta.",fuente(9,false)));
            List<Map<String,Object>> eventos=lista(resumen,"porEvento");
            for(int desde=0;desde<eventos.size();desde+=EVENTOS_POR_PAGINA) {
                doc.newPage();titulo(doc,"Comparación por evento","Asistencias, faltas confirmadas y registros pendientes");
                Image barras=Image.getInstance(generarGraficaEventos(reporte,desde/EVENTOS_POR_PAGINA+1));
                barras.scaleToFit(505,285);barras.setAlignment(Element.ALIGN_CENTER);doc.add(barras);
                PdfPTable t=tabla(new float[]{3.6f,1.8f,1.2f,1.2f,1.2f,1.2f,1.3f});
                encabezados(t,"Evento / ID","Fecha","Inscritos","Asistió","Falta","Sin registro","% asist.");
                for(var e:eventos.subList(desde,Math.min(desde+EVENTOS_POR_PAGINA,eventos.size())))
                    fila(t,e.get("nombreEvento")+" / "+e.get("idEvento"),e.get("fechaEvento"),e.get("inscripcionesActivas"),e.get("asistenciasConfirmadas"),e.get("ausenciasConfirmadas"),e.get("sinRegistroAsistencia"),porcentaje(e.get("porcentajeAsistencia")));
                doc.add(t);
            }
            doc.newPage();titulo(doc,"Detalle de participantes",criterio);
            if(!resumen.containsKey("detalleParticipantes")) {
                doc.add(new Paragraph("Este reporte fue generado con la versión anterior y no conserva el detalle individual. Sus totales y gráficas sí están disponibles. Genera un reporte nuevo para incluir el listado de participantes.",fuente(11,false)));
            } else {
                var personas=lista(resumen,"detalleParticipantes");
                doc.add(new Paragraph("Resultados del filtro: "+personas.size(),fuente(11,true)));
                if(personas.isEmpty()) doc.add(new Paragraph("No hay participantes que coincidan con el filtro solicitado.",fuente(11,false)));
                else {
                    PdfPTable t=tabla(new float[]{3,1.7f,1.1f,1.1f,2.1f});
                    encabezados(t,"Evento / ID","Fecha","ID inscr.","Usuario","Resultado");
                    for(var persona:personas) fila(t,persona.get("nombreEvento")+" / "+persona.get("idEvento"),persona.get("fechaEvento"),persona.get("idInscripcion"),persona.get("idUsuario"),persona.get("resultado"));
                    doc.add(t);
                }
            }
            doc.close();return out.toByteArray();
        } catch(java.io.IOException | DocumentException ex) {
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR,"No se pudo generar el PDF del reporte",ex);
        }
    }
    private void titulo(Document d,String titulo,String sub) throws DocumentException {
        Paragraph t=new Paragraph(titulo,fuente(23,true));t.setSpacingAfter(5);d.add(t);
        Paragraph s=new Paragraph(sub,fuente(11,false));s.setSpacingAfter(14);d.add(s);
    }
    private void subtitulo(Document d,String texto) throws DocumentException {
        Paragraph t=new Paragraph(texto,fuente(12,true));t.setSpacingBefore(15);t.setSpacingAfter(8);d.add(t);
    }
    private PdfPTable tabla(float[] anchos) throws DocumentException {
        PdfPTable t=new PdfPTable(anchos);t.setWidthPercentage(100);t.setSpacingBefore(9);t.setSpacingAfter(10);
        t.setSplitRows(false);t.setSplitLate(true);return t;
    }
    private void encabezados(PdfPTable t,String... valores) {
        for(String v:valores) {
            Font f=fuente(8,true);f.setColor(Color.WHITE);PdfPCell c=new PdfPCell(new Phrase(v,f));
            c.setBackgroundColor(AZUL);c.setPadding(7);c.setBorderColor(Color.WHITE);t.addCell(c);
        }t.setHeaderRows(1);
    }
    private void fila(PdfPTable t,Object... valores) {
        for(Object v:valores) {PdfPCell c=new PdfPCell(new Phrase(v==null?"-":String.valueOf(v),fuente(8,false)));
            c.setPadding(6);c.setBackgroundColor(SUAVE);c.setBorderColor(Color.WHITE);t.addCell(c);}
    }
    private Graphics2D preparar(BufferedImage img) {
        Graphics2D g=img.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,img.getWidth(),img.getHeight());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new java.awt.Font("SansSerif",java.awt.Font.PLAIN,22));return g;
    }
    private byte[] png(BufferedImage img) {
        try {var out=new ByteArrayOutputStream();ImageIO.write(img,"png",out);return out.toByteArray();}
        catch(java.io.IOException ex){throw new ResponseStatusException(INTERNAL_SERVER_ERROR,"No se pudo generar la gráfica",ex);}
    }
    @Override
    public byte[] generarGrafica(ReporteDto r) {
        BufferedImage img=new BufferedImage(1100,460,BufferedImage.TYPE_INT_RGB);Graphics2D g=preparar(img);
        try {
            var m=r.getDatosResumen();long[] valores={numero(m,"totalAsistencias"),numero(m,"ausenciasConfirmadas"),numero(m,"sinRegistroAsistencia")};
            Color[] colores={VERDE,ROJO,GRIS};String[] etiquetas={"Asistencias confirmadas","Faltas confirmadas","Sin registro"};
            long total=valores[0]+valores[1]+valores[2];double inicio=90;
            if(total==0){g.setColor(SUAVE);g.fillOval(45,35,360,360);}
            else for(int i=0;i<3;i++) {double arco=360.0*valores[i]/total;g.setColor(colores[i]);
                g.fill(new java.awt.geom.Arc2D.Double(45,35,360,360,inicio,-arco,java.awt.geom.Arc2D.PIE));inicio-=arco;}
            g.setColor(Color.WHITE);g.fillOval(120,110,210,210);g.setColor(AZUL);
            g.setFont(new java.awt.Font("SansSerif",java.awt.Font.BOLD,40));String v=String.valueOf(total);
            g.drawString(v,225-g.getFontMetrics().stringWidth(v)/2,214);
            g.setFont(new java.awt.Font("SansSerif",java.awt.Font.PLAIN,20));g.drawString("inscripciones",160,249);
            for(int i=0;i<3;i++) {
                g.setColor(colores[i]);g.fillRoundRect(470,95+i*88,22,22,4,4);g.setColor(AZUL);
                g.setFont(new java.awt.Font("SansSerif",java.awt.Font.PLAIN,23));
                g.drawString(etiquetas[i]+": "+valores[i],510,115+i*88);
            }
            g.setColor(AZUL);g.setFont(new java.awt.Font("SansSerif",java.awt.Font.BOLD,22));
            g.drawString(total==0?"Sin inscripciones en el rango":"Asistencia: "+porcentaje(m.get("porcentajeAsistencia")),470,385);
        } finally {g.dispose();}return png(img);
    }
    @Override
    public byte[] generarGraficaEventos(ReporteDto r,int pagina) {
        var eventos=lista(r.getDatosResumen(),"porEvento");int paginas=Math.max(1,(eventos.size()+EVENTOS_POR_PAGINA-1)/EVENTOS_POR_PAGINA);
        if(pagina<1 || pagina>paginas) throw new ResponseStatusException(BAD_REQUEST,"La página de gráfica debe estar entre 1 y "+paginas);
        int desde=(pagina-1)*EVENTOS_POR_PAGINA;var seleccion=eventos.subList(Math.min(desde,eventos.size()),Math.min(desde+EVENTOS_POR_PAGINA,eventos.size()));
        BufferedImage img=new BufferedImage(1200,160+seleccion.size()*70,BufferedImage.TYPE_INT_RGB);Graphics2D g=preparar(img);
        try {
            Color[] colores={VERDE,ROJO,GRIS};String[] keys={"asistenciasConfirmadas","ausenciasConfirmadas","sinRegistroAsistencia"};
            g.setColor(AZUL);g.drawString("Conteos por evento | Página "+pagina+" de "+paginas,30,35);
            g.setFont(new java.awt.Font("SansSerif",java.awt.Font.PLAIN,18));
            String[] leyenda={"Asistencias","Faltas","Sin registro"};for(int i=0;i<3;i++){g.setColor(colores[i]);g.fillRect(330+i*235,55,15,15);g.setColor(AZUL);g.drawString(leyenda[i],352+i*235,69);}
            long max=1;for(var e:seleccion) max=Math.max(max,numero(e,"inscripcionesActivas"));
            int y=105;
            for(var e:seleccion) {
                g.setColor(AZUL);String label="#"+e.get("idEvento")+" "+e.get("nombreEvento");
                while(g.getFontMetrics().stringWidth(label)>290 && label.length()>3) label=label.substring(0,label.length()-4)+"...";
                g.drawString(label,20,y+22);int x=330;
                for(int i=0;i<3;i++) {long n=numero(e,keys[i]);int ancho=(int)(510.0*n/max);g.setColor(colores[i]);g.fillRect(x,y,ancho,30);x+=ancho;}
                g.setColor(AZUL);g.drawString("A: "+numero(e,keys[0])+" | F: "+numero(e,keys[1])+" | S/R: "+numero(e,keys[2]),x+12,y+22);y+=70;
            }
            if(seleccion.isEmpty()){g.setColor(AZUL);g.drawString("Sin eventos que coincidan con los filtros",30,125);}
        } finally {g.dispose();}return png(img);
    }
}
