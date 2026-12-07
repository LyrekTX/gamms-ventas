package com.gamms.demo.controller;

import com.gamms.demo.model.Cliente;
import com.gamms.demo.service.ClienteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model, HttpSession session) {
        model.addAttribute("clientes", clienteService.buscar(q));
        model.addAttribute("q", q);
        model.addAttribute("seccion", "clientes");
        String rol = String.valueOf(session.getAttribute("rol"));
        model.addAttribute("puedeEditar", rol.equals("PROPIETARIO") || rol.equals("ADMINISTRADOR") || rol.equals("GERENTE"));
        model.addAttribute("puedeEliminar", rol.equals("PROPIETARIO"));
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Cliente());
        model.addAttribute("seccion", "clientes");
        return "clientes/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        Cliente c = clienteService.obtener(id)
                .orElseThrow(() -> new IllegalArgumentException("Cliente no encontrado"));
        model.addAttribute("cliente", c);
        model.addAttribute("seccion", "clientes");
        return "clientes/form";
    }

    @PostMapping("/guardar")
    public String guardar(@ModelAttribute Cliente cliente) {
        clienteService.guardar(cliente);
        return "redirect:/clientes";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Integer id) {
        clienteService.eliminar(id);
        return "redirect:/clientes";
    }
}
