package com.example.demo.controller;

import com.example.demo.model.RolUsuario;

public record CrearUsuarioRequest(String username, String password, RolUsuario rol) {
}
