package co.sena.cafearoma.spring.erp;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountDirectory implements UserDetailsService, ApplicationRunner {
    private final JdbcTemplate db;
    private final PasswordEncoder passwords;
    private final Environment environment;

    public AccountDirectory(JdbcTemplate db, PasswordEncoder passwords, Environment environment) {
        this.db = db;
        this.passwords = passwords;
        this.environment = environment;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return db.query("""
                SELECT u.correo, u.clave_hash, u.estado, r.nombre, r.estado
                FROM usuario u JOIN rol r ON r.id_rol = u.id_rol
                WHERE LOWER(u.correo) = ? AND UPPER(r.nombre) IN ('ADMINISTRADOR', 'EMPLEADO')
                """, (row, number) -> User.withUsername(row.getString(1)).password(row.getString(2))
                        .roles(Role.valueOf(row.getString(4).toUpperCase(Locale.ROOT)).authority)
                        .disabled(!row.getBoolean(3) || !row.getBoolean(5)).build(),
                email.strip().toLowerCase(Locale.ROOT)).stream().findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no disponible."));
    }

    public long activeId(String email) {
        return db.query("""
                SELECT u.id_usuario FROM usuario u JOIN rol r ON r.id_rol = u.id_rol
                WHERE u.correo = ? AND u.estado = TRUE AND r.estado = TRUE
                """, (row, index) -> row.getLong(1), email).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("La cuenta activa no está disponible."));
    }

    public List<AccountRow> list() {
        return db.query("""
                SELECT u.id_usuario, u.nombres, u.apellidos, u.correo, r.nombre, u.estado
                FROM usuario u JOIN rol r ON r.id_rol = u.id_rol ORDER BY u.nombres, u.apellidos
                """, (row, index) -> new AccountRow(row.getLong(1), row.getString(2), row.getString(3),
                        row.getString(4), row.getString(5), row.getBoolean(6)));
    }

    public void register(NewAccount account) {
        if (account.role() == null || account.birthDate() == null || account.birthDate().isAfter(LocalDate.now())
                || account.birthDate().getYear() < 1900) {
            throw new IllegalArgumentException("Seleccione el rol e indique una fecha de nacimiento válida.");
        }
        ErpRules.password(account.password());
        String first = ErpRules.text(account.firstName(), "los nombres", 80, true);
        String last = ErpRules.text(account.lastName(), "los apellidos", 80, true);
        String document = ErpRules.identifier(account.document(), "el documento", 25);
        String email = ErpRules.email(account.email(), true);
        int created = db.update("""
                INSERT INTO usuario (id_rol, nombres, apellidos, numero_documento, fecha_nacimiento, correo, clave_hash)
                SELECT id_rol, ?, ?, ?, ?, ?, ? FROM rol WHERE UPPER(nombre) = ? AND estado = TRUE
                """, first, last, document, account.birthDate(), email, passwords.encode(account.password()),
                account.role().name());
        if (created != 1) {
            throw new IllegalArgumentException("El rol seleccionado no está habilitado.");
        }
    }

    @Override
    public void run(ApplicationArguments arguments) {
        boolean hasAdmin = Boolean.TRUE.equals(db.queryForObject("""
                SELECT COUNT(*) > 0 FROM usuario u JOIN rol r ON r.id_rol = u.id_rol
                WHERE UPPER(r.nombre) = 'ADMINISTRADOR' AND u.estado = TRUE AND r.estado = TRUE
                """, Boolean.class));
        if (!hasAdmin) {
            String password = environment.getProperty("APP_PASSWORD");
            ErpRules.password(password);
            register(new NewAccount("Administración", "Café Aroma", "CA-ADMIN",
                    LocalDate.of(1990, 1, 1), "admin@cafearoma.co", password, Role.ADMINISTRADOR));
        }
    }

    public enum Role {
        ADMINISTRADOR("ADMIN"), EMPLEADO("EMPLOYEE");

        private final String authority;

        Role(String authority) {
            this.authority = authority;
        }
    }

    public record NewAccount(String firstName, String lastName, String document, LocalDate birthDate,
                             String email, String password, Role role) {}
    public record AccountRow(long id, String firstName, String lastName, String email, String role, boolean active) {}
}
