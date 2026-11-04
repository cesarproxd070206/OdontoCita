package com.odontocita.security;

import java.io.Serializable;

public record AuthenticatedUser(int id, String username, Role role) implements Serializable {
}
