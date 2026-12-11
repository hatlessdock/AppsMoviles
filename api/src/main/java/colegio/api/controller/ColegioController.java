private LocalDate extraerFecha(String texto) {
    if (texto == null || texto.isBlank()) return null;
    try {
        if (texto.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return LocalDate.parse(texto);
        }
        Matcher m = Pattern.compile("(\\d{2})/(\\d{2})/(\\d{4})").matcher(texto);
        if (m.find()) {
            return LocalDate.parse(m.group(0), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }
    } catch (Exception ignored) {}
    return null;
}

private void actualizarReservasVencidas() {
    LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
    List<SolicitudEntity> todas = solicitudRepo.findAll();

    for (SolicitudEntity s : todas) {
        LocalDate fecha = extraerFecha(s.getFechaReserva());
        if (fecha != null && fecha.isBefore(hoy)) {
            if ("APROBADA".equals(s.getEstado())) {
                s.setEstado("FINALIZADA");
                solicitudRepo.save(s);
            } else if ("PENDIENTE".equals(s.getEstado())) {
                s.setEstado("RECHAZADA");
                solicitudRepo.save(s);
            }
        }
    }
}

@DeleteMapping("/solicitudes/{id}")
public ResponseEntity<Void> eliminarSolicitud(@PathVariable Integer id) {
    if (!solicitudRepo.existsById(id)) {
        return ResponseEntity.notFound().build();
    }
    solicitudRepo.deleteById(id);
    return ResponseEntity.noContent().build();
}