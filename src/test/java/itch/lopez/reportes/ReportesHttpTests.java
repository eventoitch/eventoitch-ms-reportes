package itch.lopez.reportes;
import static org.junit.jupiter.api.Assertions.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import itch.lopez.reportes.repository.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ReportesHttpTests {
    @Autowired Environment environment;
    @Autowired ReporteRepository reportes;
    @Autowired TipoReporteRepository tipos;
    final HttpClient cliente=HttpClient.newHttpClient();
    final JsonMapper json=JsonMapper.builder().build();
    @BeforeEach void limpiar() {reportes.deleteAll();tipos.deleteAll();}
    JsonNode request(String metodo,String ruta,String body,int esperado) throws Exception {
        var builder=HttpRequest.newBuilder(URI.create("http://localhost:"+environment.getProperty("local.server.port")+ruta))
            .header("Content-Type","application/json");
        var r=cliente.send(builder.method(metodo,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(esperado,r.statusCode(),r.body());return json.readTree(r.body());
    }
    long tipo() throws Exception {return request("POST","/api/tipos-reporte","{\"nombre\":\"Mi reporte libre\"}",201).get("id").asLong();}
    String datos(long tipo) throws Exception {return Files.readString(Path.of("ejemplos/generar-reporte.json")).replace("\"idTipo\": 1","\"idTipo\": "+tipo);}
    @Test void generacionCalculosHistorialYBaja() throws Exception {
        long t=tipo();var r=request("POST","/api/reportes/generar",datos(t),201);long id=r.get("id").asLong();var d=r.get("datosResumen");
        assertEquals(2,d.get("totalEventos").asInt());assertEquals(5,d.get("totalInscripciones").asInt());assertEquals(4,d.get("usuariosUnicosInscritos").asInt());
        assertEquals(3,d.get("totalAsistencias").asInt());assertEquals(1,d.get("sinRegistroAsistencia").asInt());assertEquals(1,d.get("ausenciasConfirmadas").asInt());assertEquals(60,d.get("porcentajeAsistencia").asDouble());
        assertEquals(33.33,d.get("porEvento").get(0).get("porcentajeAsistencia").asDouble());
        String fecha=r.get("fechaGeneracion").asText();
        var segundo=request("POST","/api/reportes/generar",datos(t),201);assertNotEquals(id,segundo.get("id").asLong());
        String hoy=fecha.substring(0,10);
        assertEquals(2,request("GET","/api/reportes?idTipo="+t+"&fechaDesde="+hoy+"&fechaHasta="+hoy,null,200).size());
        request("DELETE","/api/tipos-reporte/"+t,null,409);
        request("DELETE","/api/reportes/"+id,null,200);request("GET","/api/reportes/"+id,null,404);
        assertEquals(1,request("GET","/api/reportes?estatus=0",null,200).size());
        var activo=request("PATCH","/api/reportes/"+id+"/reactivar",null,200);assertEquals(fecha,activo.get("fechaGeneracion").asText());assertEquals(d,activo.get("datosResumen"));
        request("PATCH","/api/reportes/"+id+"/reactivar",null,409);
    }
    @Test void filtrosEventosInactivosYPorcentajeSinInscritos() throws Exception {
        long t=tipo();String raw=datos(t);
        var r=request("POST","/api/reportes/generar",raw.replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"idEvento\":1}"),201);
        assertEquals(3,r.get("datosResumen").get("totalInscripciones").asInt());
        r=request("POST","/api/reportes/generar",raw.replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"fechaDesde\":\"2026-11-12\",\"fechaHasta\":\"2026-11-12\"}"),201);
        assertEquals(2,r.get("datosResumen").get("totalInscripciones").asInt());assertEquals(100,r.get("datosResumen").get("porcentajeAsistencia").asDouble());
        r=request("POST","/api/reportes/generar","{\"idTipo\":"+t+",\"parametrosFiltro\":{},\"eventos\":[{\"id\":1,\"nombre\":\"Sin inscritos\",\"fecha\":\"2026-11-11\",\"estatus\":1}],\"participacionConsultada\":true,\"inscripciones\":[],\"asistencias\":[]}",201);
        assertEquals(1,r.get("datosResumen").get("totalEventos").asInt());assertEquals(0,r.get("datosResumen").get("porcentajeAsistencia").asDouble());
        var tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("eventos").get(0)).put("estatus",0);
        r=request("POST","/api/reportes/generar",tree.toString(),201);assertEquals(2,r.get("datosResumen").get("totalInscripciones").asInt());
        tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("inscripciones").get(0)).put("estatus",0);
        r=request("POST","/api/reportes/generar",tree.toString(),201);assertEquals(4,r.get("datosResumen").get("totalInscripciones").asInt());assertEquals(2,r.get("datosResumen").get("totalAsistencias").asInt());
    }
    @Test void validacionDatosYReferenciasNoGuardaReporteErroneo() throws Exception {
        long t=tipo();String raw=datos(t);
        request("POST","/api/reportes/generar","{}",400);
        request("POST","/api/reportes/generar",raw.replace("\"idTipo\": "+t,"\"idTipo\": 99999999"),404);
        request("POST","/api/reportes/generar",raw.replace("\"asistencias\": [","\"asistencias\": [{\"idInscripcion\":1,\"asistio\":true},"),400);
        var tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("inscripciones").get(0)).put("idEvento",999);
        request("POST","/api/reportes/generar",tree.toString(),400);
        tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("inscripciones").get(1)).put("idUsuario",1);
        request("POST","/api/reportes/generar",tree.toString(),400);
        tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("eventos").get(1)).put("id",1);
        request("POST","/api/reportes/generar",tree.toString(),400);
        tree=json.readTree(raw);((tools.jackson.databind.node.ObjectNode)tree.get("asistencias").get(0)).put("idInscripcion",999);
        request("POST","/api/reportes/generar",tree.toString(),400);
        request("POST","/api/reportes/generar",raw.replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"idEvento\":999}"),404);
        request("POST","/api/reportes/generar",raw.replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"fechaDesde\":\"2026-12-31\",\"fechaHasta\":\"2026-01-01\"}"),400);
        request("POST","/api/reportes/generar",raw.replace("\"eventos\": [","\"eventos\": [null,"),400);
        request("GET","/api/reportes?estatus=2",null,400);request("GET","/api/reportes?idTipo=0",null,400);
        request("GET","/api/reportes?fechaDesde=abc",null,400);request("GET","/api/reportes/0",null,400);
        request("GET","/api/reportes?fechaDesde=2026-12-31&fechaHasta=2026-01-01",null,400);
        assertEquals(0,reportes.count());
    }
    @Test void catalogoNombresLibresDuplicadosYReactivacion() throws Exception {
        long t=tipo();
        request("POST","/api/tipos-reporte","{\"nombre\":\"  mi reporte libre  \"}",409);
        request("PUT","/api/tipos-reporte/"+t,"{\"nombre\":\"Otro nombre\",\"descripcion\":\"Editado\"}",200);
        request("DELETE","/api/tipos-reporte/"+t,null,200);request("GET","/api/tipos-reporte/"+t,null,404);
        assertEquals(1,request("GET","/api/tipos-reporte?estatus=0",null,200).size());
        var r=request("POST","/api/tipos-reporte","{\"nombre\":\"Otro nombre\"}",201);assertEquals(t,r.get("id").asLong());
        request("POST","/api/tipos-reporte","{\"nombre\":\" \"}",400);
        request("GET","/api/tipos-reporte?estatus=5",null,400);
    }
    @Test void noReactivaReporteConTipoInactivo() throws Exception {
        long t=tipo();long id=request("POST","/api/reportes/generar",datos(t),201).get("id").asLong();
        request("DELETE","/api/reportes/"+id,null,200);request("DELETE","/api/tipos-reporte/"+t,null,200);
        request("PATCH","/api/reportes/"+id+"/reactivar",null,409);
        request("POST","/api/reportes/generar",datos(t),404);
    }

    HttpResponse<byte[]> archivo(String ruta,int status) throws Exception {
        var response=cliente.send(HttpRequest.newBuilder(URI.create("http://localhost:"+environment.getProperty("local.server.port")+ruta)).GET().build(),HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(status,response.statusCode(),new String(response.body(),java.nio.charset.StandardCharsets.ISO_8859_1));return response;
    }
    @Test void pdfYGraficasRangoYDetalleDeFaltas() throws Exception {
        long t=tipo();String raw=datos(t).replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"fechaDesde\":\"2026-11-11\",\"fechaHasta\":\"2026-11-12\",\"asistio\":false}");
        var r=request("POST","/api/reportes/generar",raw,201);long id=r.get("id").asLong();var resumen=r.get("datosResumen");
        assertEquals(5,resumen.get("totalInscripciones").asInt());assertEquals(1,resumen.get("totalResultados").asInt());
        assertEquals(2,resumen.get("detalleParticipantes").get(0).get("idUsuario").asInt());
        var pdf=archivo("/api/reportes/"+id+"/pdf",200);
        assertTrue(pdf.headers().firstValue("Content-Type").orElse("").contains("application/pdf"));
        assertTrue(pdf.headers().firstValue("Content-Disposition").orElse("").startsWith("inline"));
        try(var reader=new com.lowagie.text.pdf.PdfReader(pdf.body())) {
            assertEquals(3,reader.getNumberOfPages());
            String texto="";var extractor=new com.lowagie.text.pdf.parser.PdfTextExtractor(reader);
            for(int i=1;i<=reader.getNumberOfPages();i++) texto+=extractor.getTextFromPage(i);
            assertTrue(texto.contains("Solo faltas confirmadas"));assertTrue(texto.contains("60.00"));assertTrue(texto.contains("Sin registro"));
            var recursos=reader.getPageN(1).getAsDict(com.lowagie.text.pdf.PdfName.RESOURCES);
            assertFalse(recursos.getAsDict(com.lowagie.text.pdf.PdfName.XOBJECT).getKeys().isEmpty());
        }
        Path carpeta=Path.of("target/pdf-preview");Files.createDirectories(carpeta);Files.write(carpeta.resolve("reporte-faltas.pdf"),pdf.body());
        var descarga=archivo("/api/reportes/"+id+"/pdf?descargar=true",200);
        assertTrue(descarga.headers().firstValue("Content-Disposition").orElse("").startsWith("attachment"));
        var img=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(archivo("/api/reportes/"+id+"/grafica",200).body()));assertEquals(1100,img.getWidth());
        archivo("/api/reportes/"+id+"/grafica-eventos?pagina=2",400);
        request("DELETE","/api/reportes/"+id,null,200);archivo("/api/reportes/"+id+"/pdf",404);archivo("/api/reportes/"+id+"/grafica",404);
    }
    @Test void filtroAsistenciaYRangoIncluyente() throws Exception {
        long t=tipo();String raw=datos(t).replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"idEvento\":1,\"fechaDesde\":\"2026-11-11\",\"fechaHasta\":\"2026-11-11\",\"asistio\":true}");
        var r=request("POST","/api/reportes/generar",raw,201);var d=r.get("datosResumen");
        assertEquals(1,d.get("totalEventos").asInt());assertEquals(3,d.get("totalInscripciones").asInt());assertEquals(1,d.get("totalResultados").asInt());
        assertTrue(d.get("detalleParticipantes").get(0).get("asistio").asBoolean());
        assertEquals(1,d.get("sinRegistroAsistencia").asInt());
        request("POST","/api/reportes/generar",raw.replace("true}","\"incorrecto\"}"),400);
        String vacio=datos(t).replace("\"parametrosFiltro\": {}","\"parametrosFiltro\": {\"fechaDesde\":\"2030-01-01\"}");
        var cero=request("POST","/api/reportes/generar",vacio,201);assertEquals(0,cero.get("datosResumen").get("totalEventos").asInt());
        var pdf=archivo("/api/reportes/"+cero.get("id").asLong()+"/pdf",200);
        Files.write(Path.of("target/reporte-vacio.pdf"),pdf.body());
        archivo("/api/reportes/"+cero.get("id").asLong()+"/grafica-eventos",200);
    }
    @Test void pdfDirectoYCompatibilidadConReportesAnteriores() throws Exception {
        long t=tipo();String raw=datos(t);
        var respuesta=cliente.send(HttpRequest.newBuilder(URI.create("http://localhost:"+environment.getProperty("local.server.port")+"/api/reportes/generar/pdf?descargar=true"))
            .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(raw)).build(),HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(201,respuesta.statusCode());assertEquals(1,reportes.count());long id=Long.parseLong(respuesta.headers().firstValue("X-Reporte-Id").orElseThrow());
        assertTrue(respuesta.headers().firstValue("Location").orElseThrow().endsWith("/"+id));
        var antiguo=reportes.findById(id).orElseThrow();var mapa=json.readValue(antiguo.getDatosResumen(),java.util.Map.class);
        mapa.remove("detalleParticipantes");mapa.remove("totalResultados");antiguo.setDatosResumen(json.writeValueAsString(mapa));reportes.save(antiguo);
        var pdf=archivo("/api/reportes/"+id+"/pdf",200);try(var reader=new com.lowagie.text.pdf.PdfReader(pdf.body())) {
            assertTrue(new com.lowagie.text.pdf.parser.PdfTextExtractor(reader).getTextFromPage(reader.getNumberOfPages()).contains("versión anterior"));
        }
    }
    @Test void paginacionEventosYParticipantesSinRecortar() throws Exception {
        long t=tipo();var root=json.createObjectNode();root.put("idTipo",t);root.putObject("parametrosFiltro");
        var eventos=root.putArray("eventos");var inscripciones=root.putArray("inscripciones");var asistencias=root.putArray("asistencias");
        for(int i=1;i<=18;i++) {var e=eventos.addObject();e.put("id",i);e.put("nombre","Evento "+i+" - Conferencia académica con nombre extenso para comprobar el ajuste de texto en las tablas del PDF");e.put("fecha","2026-11-17");e.put("estatus",1);}
        for(int i=1;i<=95;i++) {var n=inscripciones.addObject();n.put("id",i);n.put("idEvento",(i-1)%18+1);n.put("idUsuario",i);n.put("estatus",1);
            var a=asistencias.addObject();a.put("idInscripcion",i);a.put("asistio",i%3!=0);}
        var r=request("POST","/api/reportes/generar",root.toString(),201);long id=r.get("id").asLong();
        archivo("/api/reportes/"+id+"/grafica-eventos?pagina=3",200);archivo("/api/reportes/"+id+"/grafica-eventos?pagina=4",400);
        var pdf=archivo("/api/reportes/"+id+"/pdf",200);Files.write(Path.of("target/reporte-extenso.pdf"),pdf.body());
        try(var reader=new com.lowagie.text.pdf.PdfReader(pdf.body())) {assertTrue(reader.getNumberOfPages()>5);String texto="";
            var extractor=new com.lowagie.text.pdf.parser.PdfTextExtractor(reader);for(int i=1;i<=reader.getNumberOfPages();i++)texto+=extractor.getTextFromPage(i);
            assertTrue(texto.contains("Evento 18"));assertTrue(texto.contains("95"));}
    }
}
