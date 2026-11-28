package com.sigevet.controller.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sigevet.dto.ClienteDTO;
import com.sigevet.entity.Cliente;
import com.sigevet.entity.Mascota;
import com.sigevet.repository.ClienteRepository;
import com.sigevet.repository.MascotaRepository;
import com.sigevet.util.AuditoriaUtil;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/clientes")
public class ClienteRestController {

    private final ClienteRepository clienteRepository;
    private final MascotaRepository mascotaRepository;

    private static final String REGEX_DNI = "^\\d{8}$";
    private static final String REGEX_CORREO = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";

    public ClienteRestController(ClienteRepository clienteRepository, MascotaRepository mascotaRepository) {
        this.clienteRepository = clienteRepository;
        this.mascotaRepository = mascotaRepository;
    }

    /**
     * Listar todos los clientes o buscar con filtro en tiempo real
     */
    @GetMapping
    public ResponseEntity<List<ClienteDTO>> listarClientes(@RequestParam(required = false) String buscar) {
        List<Cliente> clientes;
        if (buscar != null && !buscar.trim().isEmpty()) {
            clientes = clienteRepository.buscarPorFiltro(buscar.trim());
        } else {
            clientes = clienteRepository.findAll();
        }

        List<ClienteDTO> dtos = clientes.stream()
                .sorted(Comparator.comparing(Cliente::getFechaCreacion, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Cliente::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> {
            long totalMascotas = mascotaRepository.countByClienteId(c.getId());
            return new ClienteDTO(
                    c.getId(),
                    c.getDni(),
                    c.getNombre(),
                    c.getApellido(),
                    c.getTelefono(),
                    c.getCorreo(),
                    c.getDireccion(),
                    totalMascotas
            );
        }).collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    /**
     * Obtener un cliente por su ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Integer id) {
        return clienteRepository.findById(id)
                .map(c -> {
                    long totalMascotas = mascotaRepository.countByClienteId(c.getId());
                    ClienteDTO dto = new ClienteDTO(
                            c.getId(),
                            c.getDni(),
                            c.getNombre(),
                            c.getApellido(),
                            c.getTelefono(),
                            c.getCorreo(),
                            c.getDireccion(),
                            totalMascotas
                    );
                    return ResponseEntity.ok(dto);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Registrar un nuevo cliente
     */
    @PostMapping
    public ResponseEntity<?> crearCliente(@RequestBody Cliente cliente) {
        // Validaciones de negocio
        if (cliente.getNombre() == null || cliente.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El nombre es obligatorio"));
        }
        if (cliente.getApellido() == null || cliente.getApellido().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El apellido es obligatorio"));
        }
        if (cliente.getDni() == null || cliente.getDni().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El DNI es obligatorio"));
        }

        String dniLimpio = cliente.getDni().trim();
        if (!dniLimpio.matches(REGEX_DNI)) {
            return ResponseEntity.badRequest().body(Map.of("error", "El DNI debe contener exactamente 8 dígitos numéricos (sin letras ni caracteres especiales)"));
        }

        if (clienteRepository.existsByDni(dniLimpio)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Ya existe un cliente registrado con el DNI: " + dniLimpio));
        }

        String correoLimpio = cliente.getCorreo() != null ? cliente.getCorreo().trim() : "";
        if (!correoLimpio.isEmpty() && !correoLimpio.matches(REGEX_CORREO)) {
            return ResponseEntity.badRequest().body(Map.of("error", "El formato del correo electrónico es inválido (ejemplo: usuario@correo.com)"));
        }

        cliente.setDni(dniLimpio);
        cliente.setNombre(cliente.getNombre().trim());
        cliente.setApellido(cliente.getApellido().trim());
        if (cliente.getTelefono() != null) cliente.setTelefono(cliente.getTelefono().trim());
        cliente.setCorreo(correoLimpio.isEmpty() ? null : correoLimpio);
        if (cliente.getDireccion() != null) cliente.setDireccion(cliente.getDireccion().trim());

        Cliente guardado = clienteRepository.save(cliente);

        ClienteDTO dto = new ClienteDTO(
                guardado.getId(),
                guardado.getDni(),
                guardado.getNombre(),
                guardado.getApellido(),
                guardado.getTelefono(),
                guardado.getCorreo(),
                guardado.getDireccion(),
                0
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    /**
     * Actualizar datos de un cliente
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarCliente(@PathVariable Integer id, @RequestBody Cliente datos) {
        return clienteRepository.findById(id).map(clienteExistente -> {
            if (datos.getNombre() == null || datos.getNombre().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "El nombre no puede estar vacío"));
            }
            if (datos.getApellido() == null || datos.getApellido().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "El apellido no puede estar vacío"));
            }
            if (datos.getDni() == null || datos.getDni().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "El DNI no puede estar vacío"));
            }

            String dniLimpio = datos.getDni().trim();
            if (!dniLimpio.matches(REGEX_DNI)) {
                return ResponseEntity.badRequest().body(Map.of("error", "El DNI debe contener exactamente 8 dígitos numéricos (sin letras ni caracteres especiales)"));
            }

            if (clienteRepository.existsByDniAndIdNot(dniLimpio, id)) {
                return ResponseEntity.badRequest().body(Map.of("error", "El DNI " + dniLimpio + " ya está asignado a otro cliente"));
            }

            String correoLimpio = datos.getCorreo() != null ? datos.getCorreo().trim() : "";
            if (!correoLimpio.isEmpty() && !correoLimpio.matches(REGEX_CORREO)) {
                return ResponseEntity.badRequest().body(Map.of("error", "El formato del correo electrónico es inválido (ejemplo: usuario@correo.com)"));
            }

            clienteExistente.setDni(dniLimpio);
            clienteExistente.setNombre(datos.getNombre().trim());
            clienteExistente.setApellido(datos.getApellido().trim());
            clienteExistente.setTelefono(datos.getTelefono() != null ? datos.getTelefono().trim() : null);
            clienteExistente.setCorreo(correoLimpio.isEmpty() ? null : correoLimpio);
            clienteExistente.setDireccion(datos.getDireccion() != null ? datos.getDireccion().trim() : null);

            Cliente actualizado = clienteRepository.save(clienteExistente);
            long totalMascotas = mascotaRepository.countByClienteId(actualizado.getId());

            ClienteDTO dto = new ClienteDTO(
                    actualizado.getId(),
                    actualizado.getDni(),
                    actualizado.getNombre(),
                    actualizado.getApellido(),
                    actualizado.getTelefono(),
                    actualizado.getCorreo(),
                    actualizado.getDireccion(),
                    totalMascotas
            );

            return ResponseEntity.ok(dto);
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * Eliminar un cliente comprobando integridad referencial
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarCliente(@PathVariable Integer id) {
        return clienteRepository.findById(id).map(cliente -> {
            long cantidadMascotas = mascotaRepository.countByClienteId(id);
            if (cantidadMascotas > 0) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "No se puede eliminar al cliente " + cliente.getNombre() + " " + cliente.getApellido() +
                                 " porque tiene " + cantidadMascotas + " mascota(s) vinculada(s). Reasigne o elimine las mascotas antes."
                ));
            }

            cliente.setActivo(false);
            cliente.setFechaEliminacion(LocalDateTime.now());
            cliente.setUsuarioEliminacion(AuditoriaUtil.getUsuarioActual());
            clienteRepository.save(cliente);
            return ResponseEntity.ok(Map.of("mensaje", "Cliente eliminado con éxito (eliminación lógica)", "id", id));
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * Obtener estadísticas de clientes para las tarjetas métricas (KPIs)
     */
    @GetMapping("/estadisticas")
    public ResponseEntity<Map<String, Object>> obtenerEstadisticas() {
        List<Cliente> clientes = clienteRepository.findAll();
        long totalClientes = clientes.size();

        long conMascotas = clientes.stream()
                .filter(c -> mascotaRepository.countByClienteId(c.getId()) > 0)
                .count();

        long sinMascotas = totalClientes - conMascotas;
        long totalMascotas = mascotaRepository.count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalClientes", totalClientes);
        stats.put("conMascotas", conMascotas);
        stats.put("sinMascotas", sinMascotas);
        stats.put("totalMascotas", totalMascotas);

        return ResponseEntity.ok(stats);
    }

    /**
     * Obtener las mascotas de un cliente específico
     */
    @GetMapping("/{id}/mascotas")
    public ResponseEntity<?> obtenerMascotasDeCliente(@PathVariable Integer id) {
        if (!clienteRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        List<Mascota> mascotas = mascotaRepository.findByClienteId(id);
        return ResponseEntity.ok(mascotas);
    }

    /**
     * Consultar datos de una persona por DNI usando API pública (apis.net.pe)
     */
    @GetMapping("/consultar-dni/{dni}")
    public ResponseEntity<?> consultarDni(@PathVariable String dni) {
        String dniLimpio = dni != null ? dni.trim() : "";
        if (!dniLimpio.matches(REGEX_DNI)) {
            return ResponseEntity.badRequest().body(Map.of("error", "El DNI debe contener exactamente 8 dígitos numéricos."));
        }

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(8))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.apis.net.pe/v1/dni?numero=" + dniLimpio))
                    .timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/json")
                    .header("User-Agent", "SIGEVET/1.0")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontraron datos para el DNI " + dniLimpio + "."));
            }

            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response.body());

            String nombresRaw = json.path("nombres").asText("").trim();
            String apPaternoRaw = json.path("apellidoPaterno").asText("").trim();
            String apMaternoRaw = json.path("apellidoMaterno").asText("").trim();

            if (nombresRaw.isEmpty() && apPaternoRaw.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "No se encontraron datos válidos para el DNI " + dniLimpio + "."));
            }

            String nombres = formatearNombrePropio(nombresRaw);
            String apellidos = formatearNombrePropio((apPaternoRaw + " " + apMaternoRaw).trim());
            String direccion = json.path("direccion").asText("").trim();

            Map<String, Object> resultado = new HashMap<>();
            resultado.put("dni", dniLimpio);
            resultado.put("nombres", nombres);
            resultado.put("apellidos", apellidos);
            resultado.put("direccion", direccion);
            resultado.put("yaRegistrado", clienteRepository.existsByDni(dniLimpio));

            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "No se pudo consultar el servicio externo de DNI. Puede ingresar los datos manualmente."));
        }
    }

    private String formatearNombrePropio(String texto) {
        if (texto == null || texto.isEmpty()) return "";
        String[] palabras = texto.toLowerCase().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : palabras) {
            if (!p.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
            }
        }
        return sb.toString();
    }
}
